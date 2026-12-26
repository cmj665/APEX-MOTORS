"""Exercise the complete site against a disposable MySQL 8 database."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import re
import subprocess
import tempfile

from phase1_smoke import verify
from phase3_accounts import seed
from phase6_orders import check as previous, query, post


def inventory_transactions(base, browser, client, env):
    page = browser.open(base + "/admin/login").read().decode()
    token = re.search(r'name="csrf" value="([^"]+)"', page)[1]
    assert post(browser, base + "/admin/login", dict(csrf=token, username="manager",
                password=env["APEX_ACCOUNT_PASSWORD"])) == 200
    page = browser.open(base + "/admin/inventory").read().decode()
    token = re.search(r'name="csrf" value="([^"]+)"', page)[1]
    url = base + "/admin/inventory/6"
    data = dict(csrf=token, change=2, reason="concurrent")
    with ThreadPoolExecutor(max_workers=4) as pool:
        assert list(pool.map(lambda _: post(browser, url, data), range(4))) == [200] * 4
    assert query(client, env, "SELECT stock FROM car WHERE id=6") == ["11"]
    assert query(client, env, "SELECT stock_before,stock_after FROM stock_log WHERE car_id=6 ORDER BY id") == [
        "3\t5", "5\t7", "7\t9", "9\t11"]
    query(client, env, "CREATE TRIGGER fail_admin_log BEFORE INSERT ON stock_log FOR EACH ROW "
          "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='admin rollback test'")
    try:
        assert post(browser, url, data) == 503
    finally:
        query(client, env, "DROP TRIGGER fail_admin_log")
    assert query(client, env, "SELECT stock FROM car WHERE id=6") == ["11"]
    assert query(client, env, "SELECT COUNT(*) FROM stock_log WHERE car_id=6") == ["4"]
    print("PASS: concurrent inventory writes, ledger chain, rollback", flush=True)


def verify_migration(client, env):
    schema = Path("sql/02_create_tables.sql").read_text("utf8")
    schema = re.sub(r"(?m)^  (country|recommended|operator_id|stock_before|stock_after) .*,\n", "", schema)
    schema = schema.replace("  status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',\n", "")
    schema = schema.replace("apex_motors", "apex_motors_upgrade_test")
    subprocess.run(client, input=("CREATE DATABASE apex_motors_upgrade_test;\n" + schema).encode(), env=env, check=True)
    legacy = client + ["apex_motors_upgrade_test"]
    subprocess.run(legacy, input=b"INSERT INTO stock_log(car_id,change_qty,change_type) VALUES(1,1,'ADMIN_REPLENISH');",
                   env=env, check=True)
    for _ in range(2):
        script = Path("sql/07_admin_upgrade.sql").read_bytes()
        subprocess.run(legacy, input=script, env=env, check=True)
    result = subprocess.run(legacy, input=b"SELECT stock_before,stock_after,operator_id FROM stock_log;",
                            env=env, check=True, capture_output=True)
    assert result.stdout.split() == [b"NULL", b"NULL", b"NULL"]
    print("PASS: legacy schema upgraded twice, old ledger preserved", flush=True)


def check(browser, base, client, env, directory):
    previous(browser, base, client, env, directory)
    verify_migration(client, env)
    subprocess.run(["node", "tests/admin_browser.js", base, str(directory / "admin")],
                   env=env, check=True, timeout=120)
    assert query(client, env, "SELECT o.status FROM sales_order o JOIN `user` u ON u.id=o.user_id "
                 "WHERE u.username='buyer' ORDER BY o.id") == ["COMPLETED", "CANCELLED"]
    assert query(client, env, "SELECT status FROM appointment WHERE status='CONFIRMED'") == ["CONFIRMED"]
    assert query(client, env, "SELECT status FROM `user` WHERE username='buyer'") == ["ENABLED"]
    assert query(client, env, "SELECT stock_before,stock_after FROM stock_log WHERE car_id=1") == ["3\t2"]
    assert query(client, env, "SELECT COUNT(*) FROM stock_log WHERE operator_id IS NULL") == ["0"]
    assert "已确认" in browser.open(base + "/account/appointments").read().decode()
    inventory_transactions(base, browser, client, env)


if __name__ == "__main__":
    Path("target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir="target") as temp:
        verify(Path(temp).resolve(), seed, check)
