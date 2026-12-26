"""Run from the project root with Java 21, Maven, MySQL 8, Node and Edge."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import urlencode
import http.cookiejar
import re
import subprocess
import tempfile
import urllib.request

from phase1_smoke import verify
from phase3_accounts import seed
from phase5_appointments import check as previous


def query(client, env, sql):
    result = subprocess.run(client + ["apex_motors_test", "-e", sql], env=env, check=True, capture_output=True)
    return result.stdout.decode().splitlines()


def post(browser, url, data):
    try:
        with browser.open(url, urlencode(data).encode(), timeout=20) as response:
            return response.status
    except HTTPError as error:
        return error.code


def checkout(base, env, name, car_id):
    browser = urllib.request.build_opener(urllib.request.ProxyHandler({}),
        urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    password = env["APEX_ACCOUNT_PASSWORD"]
    def field(page, key):
        return re.search('name="' + key + '" value="([^"]+)"', page)[1]

    page = browser.open(base + "/register").read().decode()
    assert post(browser, base + "/register", dict(csrf=field(page, "csrf"), username=name,
        password=password, confirmation=password)) == 200
    page = browser.open(base + "/login").read().decode()
    assert post(browser, base + "/login", dict(csrf=field(page, "csrf"), username=name, password=password)) == 200
    page = browser.open(base + "/garage").read().decode()
    csrf = field(page, "csrf")
    assert post(browser, base + f"/cart/add/{car_id}", dict(csrf=csrf)) == 200
    page = browser.open(base + "/checkout").read().decode()
    data = dict(csrf=csrf, token=field(page, "token"), contactName="李明", contactPhone="13800000000")
    return browser, data


def race(requests):
    with ThreadPoolExecutor(max_workers=2) as pool:
        tasks = [pool.submit(post, *request) for request in requests]
        result = [task.result() for task in tasks]
    assert sorted(result) == [200, 409], result
    return result.index(200)


def concurrent_orders(base, client, env):
    query(client, env, "UPDATE car SET stock=1 WHERE id=3")
    buyers = [checkout(base, env, name, 3) for name in ("first", "second")]
    winner = race([(session, base + "/checkout", data) for session, data in buyers])
    assert query(client, env, "SELECT stock FROM car WHERE id=3") == ["0"]
    assert query(client, env, "SELECT COUNT(*) FROM sales_order_item WHERE car_id=3") == ["1"]
    assert query(client, env, "SELECT COUNT(*) FROM garage_item WHERE car_id=3 AND user_id IN "
                 "(SELECT id FROM `user` WHERE username IN ('first','second'))") == ["1"]
    print("PASS: last car sold once, losing cart retained", flush=True)
    browser, data = buyers[winner]
    number = data["token"]
    payment = base + "/payment/" + number + "/success"
    cancel = base + "/account/orders/" + number + "/cancel"
    outcome = race([(browser, payment, data), (browser, cancel, data)])
    expected = "PAID\t1\t0" if outcome == 0 else "CANCELLED\t0\t1"
    assert query(client, env, "SELECT status,(SELECT COUNT(*) FROM payment WHERE order_id=o.id),"
                 "(SELECT stock FROM car WHERE id=3) FROM sales_order o WHERE order_no='" + number + "'") == [expected]
    print("PASS: concurrent payment and cancellation, only one transition", flush=True)
    browser, data = checkout(base, env, "retry", 4)
    race([(browser, base + "/checkout", data)] * 2)
    race([(browser, base + "/payment/" + data["token"] + "/success", data)] * 2)
    assert query(client, env, "SELECT COUNT(*) FROM payment p JOIN sales_order o ON o.id=p.order_id "
                 "WHERE o.order_no='" + data["token"] + "'") == ["1"]
    assert query(client, env, "SELECT stock FROM car WHERE id=4") == ["2"]
    print("PASS: concurrent duplicate checkout and payment", flush=True)


def rollback_checks(base, client, env):
    browser, data = checkout(base, env, "rollback", 5)
    number = data["token"]
    assert re.fullmatch("SO[0-9a-f]{32}", number)
    submit = base + "/checkout"
    payment = base + "/payment/" + number + "/success"
    cancel = base + "/account/orders/" + number + "/cancel"

    def fail_write(table, url):
        # The disposable MySQL instance is destroyed at the end of the suite.
        query(client, env, f"CREATE TRIGGER fail_write BEFORE INSERT ON {table} FOR EACH ROW "
              "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='phase6 rollback test'")
        try:
            assert post(browser, url, data) == 503
        finally:
            query(client, env, "DROP TRIGGER fail_write")

    def state():
        return query(client, env, f"""
            SELECT (SELECT stock FROM car WHERE id=5),
                   (SELECT COUNT(*) FROM garage_item WHERE car_id=5 AND user_id=
                       (SELECT id FROM `user` WHERE username='rollback')),
                   (SELECT COUNT(*) FROM sales_order_item WHERE car_id=5),
                   (SELECT COUNT(*) FROM stock_log WHERE ref_order_no='{number}'),
                   (SELECT COUNT(*) FROM payment p JOIN sales_order o ON p.order_id=o.id WHERE o.order_no='{number}'),
                   COALESCE((SELECT status FROM sales_order WHERE order_no='{number}'),'NONE')
        """)

    fail_write("stock_log", submit)
    assert state() == ["3\t1\t0\t0\t0\tNONE"]
    assert post(browser, submit, data) == 200
    pending = ["2\t0\t1\t1\t0\tPENDING_PAYMENT"]
    fail_write("payment", payment)
    assert state() == pending
    fail_write("stock_log", cancel)
    assert state() == pending
    assert post(browser, cancel, data) == 200
    assert state() == ["3\t0\t1\t2\t0\tCANCELLED"]
    print("PASS: MySQL write failures rolled back checkout, payment and cancellation", flush=True)


def check(browser, base, client, env, directory):
    previous(browser, base, client, env, directory)
    subprocess.run(["node", "tests/order_browser.js", base, str(directory / "order")],
                   env=env, check=True, timeout=90)
    assert query(client, env, "SELECT status,total_amount FROM sales_order ORDER BY id") == [
        "PAID\t4988000.00", "CANCELLED\t2988000.00"]
    assert query(client, env, "SELECT car_id,change_qty,change_type FROM stock_log ORDER BY id") == [
        "1\t-1\tORDER_DEDUCT", "2\t-1\tORDER_DEDUCT", "2\t1\tORDER_CANCEL_RESTORE"]
    assert query(client, env, "SELECT payment_type,amount FROM payment") == ["MOCK\t4988000.00"]
    print("PASS: full amount, order states, inventory ledger", flush=True)
    concurrent_orders(base, client, env)
    rollback_checks(base, client, env)


if __name__ == "__main__":
    Path("target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir="target") as temp:
        verify(Path(temp).resolve(), seed, check)
