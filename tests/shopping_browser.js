const fs = require("node:fs");
const assert = require("node:assert/strict");
require("./edge")(async ({base, call, evaluate, sleep}) => {
  async function wait(path, text) {
    for (let i = 0; i < 100; i++) {
      await sleep(100);
      if (await evaluate("document.readyState === 'complete' && location.pathname === " +
          JSON.stringify(path) + " && document.body.innerText.includes(" + JSON.stringify(text) + ")")) return;
    }
    throw Error("Expected " + path + " " + text);
  }
  async function click(selector, path, text) {
    assert.ok(await evaluate("Boolean(document.querySelector(" + JSON.stringify(selector) + "))"), selector);
    await evaluate("document.querySelector(" + JSON.stringify(selector) + ").click()");
    await wait(path, text);
  }
  async function capture(name) {
    assert.ok(await evaluate("Array.from(document.images).every(i => i.naturalWidth > 0)"));
    const image = await call("Page.captureScreenshot", {captureBeyondViewport: true});
    fs.writeFileSync("docs/screenshots/phase4-" + name + ".png", Buffer.from(image.data, "base64"));
  }
  async function login() {
    await evaluate("document.querySelector('[name=username]').value='driver';" +
      "document.querySelector('[name=password]').value=" + JSON.stringify(process.env.APEX_ACCOUNT_PASSWORD));
    await click("main button", "/garage", "我的车库");
  }

  async function catalog() {
    await call("Page.navigate", {url: base + "/cars?size=24"});
    await wait("/cars", "探索车型");
  }

  await call("Page.navigate", {url: base + "/cart"});
  await wait("/login", "用户登录");
  await login();
  for (const id of [1, 2, 5]) {
    await catalog();
    await click("form[action='/compare/add/" + id + "'] button", "/compare", "已选择");
  }
  await wait("/compare", "已选择 3 / 3");
  await capture("compare");
  await catalog();
  await evaluate("document.querySelector('form[action=\"/compare/add/3\"] button').click()");
  await wait("/cars", "最多对比 3 款车型");
  await capture("limit");
  await call("Page.navigate", {url: base + "/compare"});
  await wait("/compare", "已选择 3 / 3");
  await click("main a[href='/cars/1']", "/cars/1", "移出对比");
  await click("form[action='/cart/add/1'] button", "/cart", "4,988,000.00");
  await click("main a[href='/cars/1']", "/cars/1", "加入购车清单");
  await click("form[action='/cart/add/1'] button", "/cart", "9,976,000.00");
  await catalog();
  await click("form[action='/cart/add/2'] button", "/cart", "12,964,000.00");
  await evaluate("document.querySelector('[name=quantity]').value='3'");
  await click("form[action$='/quantity'] button", "/cart", "18,940,000.00");
  await capture("cart");
  await click("header button", "/", "登录");
  await click("header a[href='/cart']", "/login", "用户登录");
  await login();
  await click("header a[href='/compare']", "/compare", "已选择 3 / 3");
  await click("header a[href='/cart']", "/cart", "18,940,000.00");
  await click("form[action$='/remove'] button", "/cart", "9,976,000.00");
  await click("form[action$='/remove'] button", "/cart", "清单为空");
  await capture("empty");
  console.log("PASS: Edge comparison, cart merge, amount, quantity, logout, persistence, removal");
});
