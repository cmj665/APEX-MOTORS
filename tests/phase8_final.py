"""Run Maven and the complete regression suite on an isolated MySQL 8 server."""
from pathlib import Path
import subprocess
import tempfile

from phase1_smoke import verify
from phase2_seed import seed_test
from phase3_accounts import seed
from phase6_orders import query, checkout, post
from concurrent.futures import ThreadPoolExecutor
from urllib.error import HTTPError
import re
from phase7_admin import check as regression


def initialize(client, env):
    seed_test(client, env)
    sql = Path("sql/apex_motors_full.sql").read_bytes().replace(b"apex_motors", b"apex_motors_test")
    tables = ("brand", "category", "car", "car_spec", "car_image")
    def snapshot():
        return [query(client, env, f"SELECT * FROM {table} ORDER BY id") for table in tables]
    before = snapshot()
    migration = Path("sql/10_shopping_upgrade.sql").read_bytes().replace(b"apex_motors", b"apex_motors_test")
    for _ in range(2):
        subprocess.run(client, input=migration, env=env, check=True)
    # Simulate the old catalog with an administrator-created vehicle occupying ID 22.
    upgrade = Path("sql/08_catalog_upgrade.sql").read_bytes().replace(b"apex_motors", b"apex_motors_upgrade_catalog")
    old = sql.replace(b"apex_motors_test", b"apex_motors_upgrade_catalog")
    subprocess.run(client, input=old, env=env, check=True)
    migration = client + ["apex_motors_upgrade_catalog"]
    subprocess.run(migration, input=b"""
        DELETE FROM car_spec WHERE car_id>21 OR (spec_key='BODY_TYPE' AND car_id NOT IN (7,17));
        DELETE FROM car_image WHERE car_id>21;
        DELETE FROM car WHERE id>22;
        UPDATE car SET sku='ADMIN-22',name='Existing',stock=1 WHERE id=22;
        """, env=env, check=True)
    for _ in range(2):
        subprocess.run(migration, input=upgrade, env=env, check=True)
    result = subprocess.run(migration, input=b"""
        SELECT (SELECT COUNT(*) FROM car), (SELECT COUNT(*) FROM car_image),
            (SELECT COUNT(*) FROM car_spec), (SELECT stock FROM car WHERE sku='ADMIN-22'),
            (SELECT COUNT(*) FROM car c JOIN car_image i ON c.id=i.car_id AND c.cover_image=i.image_path
                WHERE c.sku IN ('APEX-022','APEX-023','APEX-024'));
        """, env=env, check=True, capture_output=True)
    assert result.stdout.split() == [b"25", b"80", b"63", b"1", b"3"]
    reference = Path("sql/09_catalog_reference.sql").read_bytes().replace(b"apex_motors", b"apex_motors_upgrade_catalog")
    for _ in range(2):
        subprocess.run(migration, input=reference, env=env, check=True)
    result = subprocess.run(migration, input=b"""
        SELECT COUNT(*) FROM car c JOIN car_spec s ON c.id=s.car_id AND s.spec_key='BODY_TYPE'
        WHERE c.sku LIKE 'APEX-%' AND c.seats IS NOT NULL;
        """, env=env, check=True, capture_output=True)
    assert result.stdout.strip() == b"24"
    print("PASS: catalog upgrade twice, existing ID 22 preserved", flush=True)
    for _ in range(2):
        subprocess.run(client, input=sql, env=env, check=True)
        assert snapshot() == before
    print("PASS: full SQL twice, identical catalog", flush=True)
    columns = query(client, env, "SELECT table_name,column_name FROM information_schema.columns WHERE table_schema=DATABASE() ORDER BY table_name,ordinal_position")
    indexes = query(client, env, "SELECT table_name,index_name,non_unique,GROUP_CONCAT(column_name ORDER BY seq_in_index) FROM information_schema.statistics WHERE table_schema=DATABASE() GROUP BY table_name,index_name,non_unique ORDER BY table_name,index_name")
    assert len({row.split("\t")[0] for row in columns}) == 14
    Path("target/columns.tsv").write_text("\n".join(columns), encoding="utf8")
    Path("target/indexes.tsv").write_text("\n".join(indexes), encoding="utf8")
    print("PASS: schema metadata", len(columns), "columns", len(indexes), "indexes", flush=True)
    seed(client, env)
    subprocess.run(["mvn.cmd", "test"], env=env, check=True)


def audit(client, env):
    checks = {
        "car": "stock<0 OR status NOT IN ('DRAFT','ON_SALE','OFF_SALE')",
        "appointment": "status NOT IN ('PENDING_REVIEW','CONFIRMED','REJECTED','CANCELLED') OR (status IN ('CONFIRMED','REJECTED')) <> (processed_at IS NOT NULL)",
        "sales_order": "status NOT IN ('PAID','PROCESSING','COMPLETED','CANCELLED','PENDING_PAYMENT') OR total_amount <> COALESCE((SELECT SUM(line_amount) FROM sales_order_item WHERE order_id=sales_order.id),-1) OR (status IN ('PAID','PROCESSING','COMPLETED')) <> EXISTS(SELECT 1 FROM payment WHERE order_id=sales_order.id)",
        "sales_order_item": "line_amount <> quantity*unit_price OR quantity < 1",
        "payment": "status <> 'SUCCESS' OR amount <> (SELECT total_amount FROM sales_order WHERE id=payment.order_id)",
        "stock_log": "stock_before+change_qty <> stock_after OR stock_after<0 OR stock_before<0",
    }
    for table, condition in checks.items():
        assert query(client, env, f"SELECT COUNT(*) FROM {table} WHERE {condition}") == ["0"], table
    for child, column, parent in [
        ("car","brand_id","brand"), ("car","category_id","category"),
        ("car_spec","car_id","car"), ("car_image","car_id","car"),
        ("favorite","user_id","user"), ("favorite","car_id","car"),
        ("garage_item","user_id","user"), ("garage_item","car_id","car"),
        ("appointment","user_id","user"), ("appointment","car_id","car"),
        ("sales_order","user_id","user"), ("sales_order_item","car_id","car"),
        ("sales_order_item","order_id","sales_order"), ("payment","order_id","sales_order"),
        ("stock_log","car_id","car"), ("stock_log","operator_id","user")]:
        assert query(client, env, f"SELECT COUNT(*) FROM {child} c LEFT JOIN `{parent}` p ON p.id=c.{column} WHERE p.id IS NULL") == ["0"], child
    assert query(client, env, """SELECT COUNT(*) FROM (
        SELECT stock_before, LAG(stock_after) OVER (PARTITION BY car_id ORDER BY id) AS previous
        FROM stock_log) s WHERE s.previous <> s.stock_before""") == ["0"]
    assert query(client, env, """SELECT COUNT(*) FROM car c WHERE c.stock <>
        (SELECT stock_after FROM stock_log WHERE car_id=c.id ORDER BY id DESC LIMIT 1)""") == ["0"]
    assert query(client, env, """SELECT COUNT(*) FROM sales_order_item i JOIN sales_order o ON o.id=i.order_id
        WHERE (SELECT COALESCE(SUM(change_qty),0) FROM stock_log l
               WHERE l.car_id=i.car_id AND l.ref_order_no=o.order_no)
             <> IF(o.status='CANCELLED',0,-i.quantity)""") == ["0"]
    print("PASS: transaction amounts, status, ledger chain, 16 logical relationships", flush=True)


def check(browser, base, client, env, directory):
    env["APEX_FINAL"] = "1"
    regression(browser, base, client, env, directory)
    def sql(statement):
        return query(client, env, statement)

    assert sql("""SELECT o.status,i.car_name_snapshot,i.unit_price,p.amount,c.stock
        FROM sales_order o JOIN sales_order_item i ON o.id=i.order_id
        JOIN car c ON c.id=i.car_id JOIN payment p ON p.order_id=o.id
        WHERE c.sku='TEST-007'""") == ["COMPLETED\t演示车型\t200000.00\t200000.00\t1"]

    def csrf(page):
        return re.search('name="csrf" value="([^"]+)"', page)[1]

    def get(session, path):
        return session.open(base + path).read().decode()

    def error(session, path, status, label):
        session.addheaders = [("Accept", "text/html")]
        try:
            get(session, path)
        except HTTPError as exc:
            page = exc.read().decode()
            assert exc.code == status and label in page, (path, exc.code, page[:160])
        else:
            raise AssertionError(path)

    buyer, data = checkout(base, env, "multibuyer", 22)
    error(buyer, "/admin", 403, "访问受限")
    error(buyer, "/path-missing", 404, "页面不存在")
    error(buyer, "/demo/index.html", 404, "页面不存在")
    error(buyer, "/cars/9876543", 404, "车型不存在")
    assert "当前页暂无车型" in get(buyer, "/cars?q=unknown-vehicle")
    assert post(buyer, base + "/cart/add/23", data) == 200
    data["token"] = re.search('name="token" value="([^"]+)"', get(buyer, "/checkout"))[1]
    admin = browser
    login = get(admin, "/admin/login")
    assert post(admin, base + "/admin/login", dict(csrf=csrf(login), username="manager",
        password=env["APEX_ACCOUNT_PASSWORD"])) == 200

    def sale(status):
        page = get(admin, "/admin/cars/23")
        version = re.search('name="version" value="([0-9]+)"', page)[1]
        assert post(admin, base + "/admin/cars/23/sale", dict(csrf=csrf(page), version=version,
            status=status)) == 200
        assert sql("SELECT status FROM car WHERE id=23") == [status]

    # A changed price invalidates an otherwise valid quote.
    sql("UPDATE car SET price=price+1 WHERE id=22")
    assert post(buyer, base + "/checkout", data) == 409
    sql("UPDATE car SET price=price-1 WHERE id=22")
    data["token"] = re.search('name="token" value="([^"]+)"', get(buyer, "/checkout"))[1]
    sale("OFF_SALE")
    assert "已下架" in get(buyer, "/cart")
    assert post(buyer, base + "/checkout", data) == 409
    assert sql("SELECT stock FROM car WHERE id IN (22,23) ORDER BY id") == ["3","3"]
    assert sql("SELECT COUNT(*) FROM garage_item g JOIN user u ON u.id=g.user_id WHERE u.username='multibuyer'") == ["2"]
    sale("ON_SALE")
    data["token"] = re.search('name="token" value="([^"]+)"', get(buyer, "/checkout"))[1]
    assert post(buyer, base + "/checkout", data) == 200
    assert sql("SELECT stock FROM car WHERE id IN (22,23) ORDER BY id") == ["2","2"]
    assert sql(f"""SELECT o.total_amount, COUNT(i.id), SUM(i.line_amount)
        FROM sales_order o JOIN sales_order_item i ON i.order_id=o.id
        WHERE o.order_no='{data["token"]}' GROUP BY o.id""") == ["9479391.50\t2\t9479391.50"]
    cancel = base + "/account/orders/" + data["token"] + "/cancel"
    assert post(buyer, cancel, data) == 200
    assert post(buyer, cancel, data) == 409
    assert sql("SELECT stock FROM car WHERE id IN (22,23) ORDER BY id") == ["3","3"]
    print("PASS: 403/404, stale checkout, two-item order and exactly-once restore", flush=True)
    other, form = checkout(base, env, "stockbuyer", 24)
    error(other, "/account/orders/" + data["token"], 404, "订单")
    change = dict(csrf=csrf(get(admin, "/admin/inventory")), reason="并发验收", change=2)
    with ThreadPoolExecutor(max_workers=2) as pool:
        order = pool.submit(post, other, base + "/checkout", form)
        stock = pool.submit(post, admin, base + "/admin/inventory/24", change)
        assert stock.result() == 200
        if order.result() == 409:
            form["token"] = re.search('name="token" value="([^"]+)"', get(other, "/checkout"))[1]
            assert post(other, base + "/checkout", form) == 200
        else:
            assert order.result() == 200
    assert sql("SELECT stock FROM car WHERE id=24") == ["4"]
    print("PASS: concurrent checkout and admin restock, final stock 4", flush=True)
    subprocess.run(["node", "tests/final_browser.js", base, str(directory / "final")],
                   env=env, check=True, timeout=120)
    audit(client, env)
    assert post(other, base + "/cart/add/22", form) == 200
    assert post(other, base + "/compare/add/22", form) == 200
    assert post(other, base + "/logout", form) == 200


def restart_check(browser, base, client, env, directory):
    login = browser.open(base + "/login").read().decode()
    csrf = re.search('name="csrf" value="([^"]+)"', login)[1]
    assert post(browser, base + "/login", dict(csrf=csrf, username="stockbuyer",
        password=env["APEX_ACCOUNT_PASSWORD"])) == 200
    assert "Huracán Sterrato" in browser.open(base + "/cart").read().decode()
    assert "Huracán Sterrato" in browser.open(base + "/compare").read().decode()
    print("PASS: cart and comparison survive application restart and fresh login", flush=True)


if __name__ == "__main__":
    Path("target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir="target") as temp:
        verify(Path(temp).resolve(), initialize, check, restart_check)
