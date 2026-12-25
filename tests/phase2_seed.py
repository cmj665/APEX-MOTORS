"""Run after mvn package. Only uses the disposable server from phase1_smoke."""
from pathlib import Path
import re
import subprocess
import tempfile
from phase1_smoke import verify

SCRIPTS = ("01_create_database", "02_create_tables", "03_seed_brands",
           "04_seed_categories", "05_seed_cars", "06_seed_car_images")


def seed_test(client, env):
    def query(sql, database="apex_motors_test"):
        if "CREATE DATABASE" not in sql:
            sql = "USE " + database + ";\n" + sql
        result = subprocess.run(client, input=sql.encode(),
                                env=env, stdout=subprocess.PIPE, check=True)
        return result.stdout.decode().splitlines()

    def execute(names):
        for name in names:
            sql = Path("sql", name + ".sql").read_text("utf8")
            query(sql.replace("apex_motors", "apex_motors_test"))

    execute(SCRIPTS)
    counts = query("""SELECT
        (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()),
        (SELECT COUNT(*) FROM brand),
        (SELECT COUNT(*) FROM category WHERE level=1 AND parent_id=0),
        (SELECT COUNT(*) FROM category WHERE level=2),
        (SELECT COUNT(*) FROM car), (SELECT COUNT(*) FROM car_spec),
        (SELECT COUNT(*) FROM car_image);""")
    print("tables brands parents children cars specs photos", counts, flush=True)
    assert counts == ["13\t6\t6\t24\t21\t54\t77"]
    # Verify the empty business tables as well as the populated catalog.
    expected_counts = {
        "user": 0, "brand": 6, "category": 30, "car": 21, "car_spec": 54,
        "car_image": 77, "favorite": 0, "garage_item": 0, "appointment": 0,
        "sales_order": 0, "sales_order_item": 0, "payment": 0, "stock_log": 0,
    }
    tables = query("SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE()")
    assert set(tables) == set(expected_counts)
    actual_counts = {name: int(query(f"SELECT COUNT(*) FROM `{name}`")[0]) for name in tables}
    assert actual_counts == expected_counts
    print("All table counts:", actual_counts, flush=True)
    assert query("""SELECT COUNT(*) FROM category c LEFT JOIN category p ON p.id=c.parent_id
        WHERE c.level=2 AND (p.id IS NULL OR p.level<>1);""") == ["0"]
    assert query("""SELECT COUNT(*) FROM car c LEFT JOIN brand b ON b.id=c.brand_id
        LEFT JOIN category k ON k.id=c.category_id LEFT JOIN car_image i
        ON i.car_id=c.id AND i.image_path=c.cover_image AND i.sort_order=0
        WHERE b.id IS NULL OR k.id IS NULL OR k.level<>2 OR i.id IS NULL;""") == ["0"]
    assert query("SELECT COUNT(*) FROM car_spec s LEFT JOIN car c ON s.car_id=c.id WHERE c.id IS NULL") == ["0"]
    assert query("SELECT COUNT(*) FROM car WHERE id IN (11,12,18) AND acceleration_0_100 IS NULL") == ["3"]
    assert query("SELECT COUNT(*) FROM car WHERE id=15 AND production_status IS NULL") == ["1"]
    assert query("SELECT COUNT(*) FROM car WHERE id=8 AND acceleration_0_100 IS NULL AND top_speed_kmh IS NULL") == ["1"]
    assert query("SELECT COUNT(*) FROM car_image WHERE source_url NOT LIKE 'https://%' OR source_url IS NULL OR license IS NULL OR (source_type='WIKIMEDIA' AND author IS NULL)") == ["0"]
    assert query("SELECT COUNT(*) FROM car_image WHERE license LIKE '%未获商用授权%'") == ["52"]
    assert query("SELECT COUNT(*) FROM car_image WHERE source_type='WIKIMEDIA'") == ["25"]
    records = query("SELECT car_id,image_path FROM car_image ORDER BY car_id,sort_order")
    expected = []
    data = Path("apex-prototype/js/data.js").read_text("utf8")
    for car_id, folder, block in re.findall(r"(?ms)^  (\d+): \{.*?folder: '([^']+)'.*?photos: \[(.*?)\]", data):
        for filename in re.findall(r"file: '([^']+)'", block):
            path = folder + filename
            assert (Path("src/main/resources/static") / path).is_file()
            expected.append(car_id + "\t" + path)
    assert records == expected
    # Compare exact spelling, including case, even on a case-insensitive filesystem.
    static = Path("src/main/resources/static")
    disk_paths = {file.relative_to(static).as_posix() for file in (static / "images/cars").rglob("*")
                  if file.is_file() and file.suffix.lower() == ".jpg"}
    db_paths = [record.split("\t", 1)[1] for record in records]
    assert len(set(db_paths)) == len(db_paths) == 77
    assert set(db_paths) == disk_paths
    sources = Path("docs/vehicle-research/IMAGE_SOURCES.md")
    if sources.is_file():
        source_paths = re.findall(r"(?m)^\| (images/cars/[^ ]+) ", sources.read_text("utf8"))
        assert sorted(source_paths) == sorted(db_paths)
        print("PASS: 77 paths match the source register", flush=True)
    print("PASS: 77 distinct paths match disk and model IDs", flush=True)
    assert query("SELECT COUNT(*) FROM car_image i LEFT JOIN car c ON c.id=i.car_id WHERE c.id IS NULL") == ["0"]
    assert query("SELECT COUNT(*) FROM car WHERE status='ON_SALE' AND stock=3") == ["21"]
    assert query("SELECT COUNT(*) FROM car WHERE verified_at IS NULL OR source_url IS NULL") == ["0"]
    assert query("SELECT COUNT(*) FROM car_spec WHERE spec_key='POWERTRAIN'") == ["21"]
    assert query("SELECT COUNT(*) FROM car_spec WHERE car_id=8 AND spec_value IN ('<2.9','>325')") == ["2"]
    assert query("SELECT id FROM car ORDER BY id") == list(map(str, range(1, 22)))

    def snapshot():
        return [query("SELECT * FROM " + table + " ORDER BY id")
                for table in ("brand", "category", "car", "car_spec", "car_image")]

    before = snapshot()
    execute(SCRIPTS)
    assert snapshot() == before
    print("PASS: relationships, paths, licenses, NULL, full rerun", flush=True)
    query("CREATE DATABASE apex_legacy CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;")
    for name in ("02_create_tables", "04_seed_categories", "phase1_home"):
        sql = Path("sql", name + ".sql").read_text("utf8").replace("USE apex_motors;", "USE apex_legacy;")
        if name == "02_create_tables":
            sql = sql.split("-- 兼容 Phase 1")[0].replace("production_status  VARCHAR(20)     DEFAULT NULL",
                "production_status  VARCHAR(20) NOT NULL DEFAULT 'IN_PRODUCTION'").replace(
                "UNIQUE KEY uk_car_image_path (car_id,image_path)", "KEY idx_car_id (car_id)")
        query(sql, "apex_legacy")
    query("UPDATE apex_legacy.car SET stock=1, price=1234567.00, version=3 WHERE id=1")
    for name in SCRIPTS[1:]:
        query(Path("sql", name + ".sql").read_text("utf8").replace("USE apex_motors;", "USE apex_legacy;"))
    assert query("SELECT stock,price,version,max_torque_nm FROM apex_legacy.car WHERE id=1") == ["1\t1234567.00\t3\t800"]
    assert query("SELECT COUNT(*) FROM apex_legacy.car_image") == ["77"]
    print("PASS: Phase 1 upgrade, stock, price and version preserved", flush=True)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(dir=".") as temp:
        verify(Path(temp).resolve(), seed_test)
