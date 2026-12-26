"""Run from the project root after mvn package. Requires MySQL 8 binaries on PATH."""
import http.cookiejar
import os
from pathlib import Path
import re
import secrets
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request


def free_port():
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        return listener.getsockname()[1]


def verify(directory, seed_test=None, product_test=None, restart_test=None):
    password = secrets.token_hex(32)
    db_port = free_port()
    data = directory / "database"
    subprocess.run(["mysqld", "--no-defaults", "--initialize-insecure",
                    f"--datadir={data}"], check=True)
    init = directory / "first-start.sql"
    init.write_text(f"ALTER USER 'root'@'localhost' IDENTIFIED BY '{password}';\n")
    with (directory / "mysql.log").open("wb") as log:
        db = subprocess.Popen(["mysqld", "--no-defaults", f"--datadir={data}",
                               f"--port={db_port}", "--bind-address=127.0.0.1",
                               "--mysqlx=OFF", f"--init-file={init}"], stdout=log, stderr=log)
        try:
            client = ["mysql", "--no-defaults", "--protocol=TCP", "-h127.0.0.1",
                      f"--port={db_port}", "-uroot", "--default-character-set=utf8mb4", "-Ns"]
            env = dict(os.environ, MYSQL_PWD=password)
            for _ in range(100):
                result = subprocess.run(client + ["-e", "select version()"], env=env, capture_output=True)
                if result.returncode == 0:
                    break
                if db.poll() is not None:
                    raise RuntimeError("Isolated mysql startup failed")
                time.sleep(.3)
            assert result.returncode == 0 and result.stdout.startswith(b"8.")
            print("MySQL", result.stdout.decode().strip(), flush=True)
            if seed_test:
                seed_test(client, env)
                verify_app(directory, db_port, password, product_test, client, env)
                if restart_test:
                    verify_app(directory, db_port, password, restart_test, client, env)
                return
            for name in ["01_create_database", "02_create_tables", "04_seed_categories", "phase1_home"]:
                sql = Path("sql", name + ".sql").read_bytes().replace(b"apex_motors", b"apex_motors_test")
                subprocess.run(client + ["apex_motors_test"] if name == "phase1_home" else client,
                               input=sql, env=env, check=True)
            verify_app(directory, db_port, password)
        finally:
            subprocess.run(client + ["-e", "SHUTDOWN"], env=env, capture_output=True)
            db.wait(timeout=30)


def verify_app(directory, db_port, password, product_test=None, client=None, db_env=None):
    port = free_port()
    # Spring 环境变量优先于本地 application-dev.yaml，确保只连接临时库。
    env = dict(os.environ, SPRING_DATASOURCE_USERNAME="root", SPRING_DATASOURCE_PASSWORD=password,
               SPRING_DATASOURCE_URL=f"jdbc:mysql://127.0.0.1:{db_port}/apex_motors_test?sslMode=DISABLED&allowPublicKeyRetrieval=true")
    base = f"http://127.0.0.1:{port}"
    jar = Path(os.environ.get("APEX_TEST_JAR", "target/apex-motors-0.1.0.jar"))
    with (directory / "spring.log").open("wb") as log:
        app = subprocess.Popen(["java", "-jar", str(jar), "--server.address=127.0.0.1",
                                f"--server.port={port}"], env=env, stdout=log, stderr=log)
        try:
            browser = urllib.request.build_opener(urllib.request.ProxyHandler({}),
                urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
            for _ in range(100):
                try:
                    first = browser.open(base, timeout=5).read().decode()
                    break
                except urllib.error.HTTPError:
                    raise
                except OSError:
                    if app.poll() is not None:
                        raise RuntimeError("Spring startup failed")
                    time.sleep(.4)
            else:
                raise RuntimeError("Spring startup timed out")
            assert "上新车辆" in first
            cards = lambda html: re.findall(r'<h3><a [^>]+>([^<]+)</a></h3>', html.split("上新车辆")[0])
            print("first",cards(first),flush=True)
            assert cards(first) == ["SF90 Stradale","Revuelto","MC20","750S"]
            second = browser.open(base + "/?page=2").read().decode()
            assert len(cards(second)) == 4 and not set(cards(first)).intersection(cards(second))
            assert len(cards(browser.open(base + "/?page=4").read().decode())) == 4
            for src in re.findall(r'<img[^>]+src="([^"]+)"', first):
                assert browser.open(base + src).read() == (Path("src/main/resources/static") / src.lstrip("/")).read_bytes()
            login = browser.open(base + "/admin")
            print("protected redirect", login.url,flush=True)
            assert login.url.endswith("/admin/login") and b'csrf' in login.read()
            for path, body, status in [("/?page=0",None,400),("/?page=x",None,400),("/login",b"",403)]:
                try:
                    browser.open(base + path, data=body)
                except urllib.error.HTTPError as error:
                    assert error.code == status
                else:
                    raise AssertionError(path)
            print("PASS: SSR, four featured cars per page, recent arrivals, original image responses, login redirect, validation and CSRF")
            if product_test:
                product_test(browser, base, client, db_env, directory)
        except Exception:
            print((directory / "spring.log").read_text(errors="replace")[-7500:])
            raise
        finally:
            app.terminate()
            app.wait(timeout=30)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(dir=".") as temp:
        verify(Path(temp).resolve())
