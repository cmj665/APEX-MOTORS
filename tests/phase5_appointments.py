"""Run from the project root with Java 21, Maven, MySQL 8, Node and Edge."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from urllib.error import HTTPError
from urllib.parse import urlencode
import re
import subprocess
import tempfile
from phase1_smoke import verify
from phase3_accounts import seed
from phase4_shopping import check as shopping


def concurrent_booking(browser, base, client, env):
    form = browser.open(base + "/test-drive?carId=1").read().decode()
    token = re.search(r'name="csrf" value="([^"]+)"', form)[1]
    data = urlencode(dict(csrf=token, carId=1, contactName="李明", contactPhone="13800000000",
                          appointmentTime="2035-06-20T14:30", storeName="上海旗舰展厅")).encode()

    def submit():
        try:
            with browser.open(base + "/test-drive", data) as response:
                return response.status
        except HTTPError as error:
            return error.code

    with ThreadPoolExecutor(max_workers=2) as pool:
        requests = [pool.submit(submit) for _ in range(2)]
        statuses = sorted(request.result() for request in requests)
    assert statuses == [200, 409], statuses
    result = subprocess.run(client + ["apex_motors_test", "-e",
        "SELECT COUNT(*) FROM appointment WHERE status='PENDING_REVIEW'"],
        env=env, check=True, capture_output=True)
    assert result.stdout.strip() == b"1"
    print("PASS: concurrent duplicate booking, one accepted and one rejected", flush=True)


def check(browser, base, client, env, directory):
    shopping(browser, base, client, env, directory)
    subprocess.run(["node", "tests/appointment_browser.js", base, str(directory / "appointment")],
                   env=env, check=True, timeout=90)
    query = """SELECT a.status, a.contact_name, a.store_name, c.stock
               FROM appointment a JOIN car c ON c.id=a.car_id
               JOIN `user` u ON u.id=a.user_id WHERE u.username='driver'"""
    result = subprocess.run(client + ["apex_motors_test", "-e", query],
                            env=env, check=True, capture_output=True)
    assert result.stdout.decode().split() == ["CANCELLED", "李明", "上海旗舰展厅", "3"]
    print("PASS: cancelled appointment retained, unchanged stock", flush=True)
    concurrent_booking(browser, base, client, env)


if __name__ == "__main__":
    Path("target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir="target") as temp:
        verify(Path(temp).resolve(), seed, check)
