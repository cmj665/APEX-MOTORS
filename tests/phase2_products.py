"""Run against the disposable Phase 2 MySQL instance and packaged SSR application."""
from html import unescape
from pathlib import Path
import re
import subprocess
import tempfile
from urllib.error import HTTPError
from urllib.parse import quote

from phase1_smoke import verify
from phase2_seed import seed_test


def products(browser, base, client, env, directory):
    def sql(statement):
        result = subprocess.run(client + ["apex_motors_test"], input=statement.encode(),
                                env=env, stdout=subprocess.PIPE, check=True)
        return [line.split("\t") for line in result.stdout.decode().splitlines()]

    def get(path):
        return unescape(browser.open(base + quote(path, safe="/?&=%")).read().decode())

    def ids(page):
        return re.findall(r'class="card" href="/cars/(\d+)"', page)

    for order, field in [("default", "sort_order"), ("priceAsc", "price"),
                         ("priceDesc", "price DESC"), ("power", "max_power_ps DESC"),
                         ("speed", "top_speed_kmh DESC")]:
        expected = [row[0] for row in sql(f"SELECT id FROM car ORDER BY {field},id")]
        actual = []
        for page in range(1, 5):
            actual.extend(ids(get(f"/cars?sort={order}&page={page}")))
        assert expected == actual and len(actual) == 21, (order, actual)
    print("PASS: 5 sorts, 21 cars across 4 pages", flush=True)
    path = "/cars?q=法拉利&brandId=1&parentId=1&categoryId=9&powerType=HYBRID&minPrice=3100000&maxPrice=5200000&sort=priceAsc&size=1"
    first = get(path)
    assert ids(first) == ["2"]
    second = re.search(r'href="([^"]+)">下一页', first)[1]
    assert ids(get(second)) == ["1"]
    assert not ids(get("/cars?q=%25"))
    assert ids(get("/cars?q=APEX-008")) == ["8"]
    for path, code in [("/cars/999", 404), ("/cars?parentId=2&categoryId=9", 400),
                       ("/cars?minPrice=5&maxPrice=1", 400), ("/cars?page=0", 400),
                       ("/cars?sort=invalid", 400)]:
        try:
            get(path)
        except HTTPError as error:
            assert error.code == code, (path, error.code)
        else:
            raise AssertionError(path)
    print("PASS: combined filters, pagination, search, invalid inputs", flush=True)
    count = 0
    for car, name, price, stock, cover, summary in sql("SELECT id,name,price,stock,cover_image,summary FROM car"):
        html = get("/cars/" + car)
        assert f"<h1>{name}</h1>" in html and summary in html
        assert f"{float(price):,.2f}" in html and f"库存 {stock} 辆" in html
        assert f'id="mainPhoto" class="art" src="/{cover}"' in html
        gallery = html.split('class="thumbs">')[1].split("</div>")[0]
        photos = re.findall(r'src="/([^"]+)"', gallery)
        assert photos == [row[0] for row in sql(f"SELECT image_path FROM car_image WHERE car_id={car} ORDER BY sort_order,id")]
        for photo in photos:
            assert browser.open(base + "/" + photo).read() == (Path("src/main/resources/static") / photo).read_bytes()
        count += len(photos)
        for label, value in sql(f"SELECT spec_label,spec_value FROM car_spec WHERE car_id={car}"):
            assert f"<dt>{label}</dt>" in html and f"<span>{value} " in html
        assert car not in ids(html)
    assert count == 77
    mc20 = get("/cars/8")
    assert "暂无数据" in mc20 and "<2.9" in mc20 and ">325" in mc20
    print("PASS: 21 details, 77 image responses, 54 specs, NULL and bounds", flush=True)
    sql("UPDATE car SET stock=0,cover_image='images/cars/missing.jpg' WHERE id=21")
    assert "售罄" in get("/cars/21")
    assert "missing.jpg" in get("/cars/21")
    if (Path("tests") / "product_browser.js").exists():
        subprocess.run(["node", "tests/product_browser.js", base, str(directory)], check=True, timeout=60)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(dir=".") as temp:
        verify(Path(temp).resolve(), seed_test, products)
