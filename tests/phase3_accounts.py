"""Run from the project root with Java 21, Maven, MySQL 8, Node and Edge."""
import secrets
import subprocess
import tempfile
from pathlib import Path

from phase1_smoke import verify


def seed(client, env):
    sql = Path("sql/apex_motors_full.sql").read_bytes().replace(b"apex_motors", b"apex_motors_test")
    subprocess.run(client, input=sql, env=env, check=True)
    port = next(s[7:] for s in client if s.startswith("--port="))
    env.update(SPRING_DATASOURCE_USERNAME="root", SPRING_DATASOURCE_PASSWORD=env["MYSQL_PWD"],
               SPRING_DATASOURCE_URL=f"jdbc:mysql://127.0.0.1:{port}/apex_motors_test?sslMode=DISABLED&allowPublicKeyRetrieval=true")
    subprocess.run(["mvn.cmd", "package", "dependency:build-classpath",
                    "-Dmdep.outputFile=target/classpath.txt"], env=env, check=True)
    env["APEX_ACCOUNT_PASSWORD"] = secrets.token_hex(16)
    subprocess.run(["java", "-cp", Path("target/classpath.txt").read_text().strip(),
                    "scripts/CreateAccount.java", "manager", "ADMIN", "ENABLED"], env=env, check=True)


def check(browser, base, client, env, directory):
    subprocess.run(["node", "tests/account_browser.js", base, str(directory)], env=env, check=True, timeout=90)


if __name__ == "__main__":
    Path("target").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir="target") as temp:
        verify(Path(temp).resolve(), seed, check)
