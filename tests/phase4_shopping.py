"""Run from the project root with MySQL 8, Java 21, Maven, Node and Edge."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import re
import subprocess
import tempfile
from urllib.error import HTTPError
from urllib.parse import urlencode

from phase1_smoke import verify
from phase2_products import products
from phase3_accounts import seed


def concurrent_add(browser, base, env):
    login = browser.open(base + "/login").read().decode()
    token = re.search(r'name="csrf" value="([^"]+)"', login)[1]
    data = urlencode(dict(username="driver", password=env["APEX_ACCOUNT_PASSWORD"], csrf=token))
    browser.open(base + "/login", data.encode()).read()
    page = browser.open(base + "/cart").read().decode()
    token = re.search(r'name="csrf" value="([^"]+)"', page)[1]

    def add(car_id):
        try:
            with browser.open(base + f"/cart/add/{car_id}", urlencode(dict(csrf=token)).encode()) as response:
                return response.status
        except HTTPError as error:
            return error.code

    with ThreadPoolExecutor(max_workers=6) as pool:
        statuses = list(pool.map(add, range(1, 7)))
    assert sorted(statuses) == [200] * 5 + [409], statuses
    print("PASS: six concurrent requests, five accepted, one rejected", flush=True)


def check(browser, base, client, env, directory):
    for script in ("account_browser.js", "shopping_browser.js"):
        subprocess.run(["node", "tests/" + script, base, str(directory / script)],
                       env=env, check=True, timeout=90)
    result = subprocess.run(client + ["apex_motors_test", "-e",
        "SELECT (SELECT COUNT(*) FROM garage_item), (SELECT stock FROM car WHERE id=1)"],
        env=env, check=True, capture_output=True)
    assert result.stdout.split() == [b"0", b"3"]
    print("PASS: cart removed, stock unchanged", flush=True)
    concurrent_add(browser, base, env)
    result = subprocess.run(client + ["apex_motors_test", "-e", "SELECT COUNT(*) FROM garage_item"],
                            env=env, check=True, capture_output=True)
    assert result.stdout.strip() == b"5"
    products(browser, base, client, env, directory)


if __name__ == "__main__":
    Path("target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir="target") as temp:
        verify(Path(temp).resolve(), seed, check)
