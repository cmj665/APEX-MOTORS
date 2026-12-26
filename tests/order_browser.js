const fs = require("node:fs");
const assert = require("node:assert/strict");
require("./edge")(async ({base, call, evaluate, sleep}) => {
  async function wait(path, text) {
    for (let i = 0; i < 100; i++) {
      await sleep(100);
      if (await evaluate("document.readyState === 'complete' && location.pathname.startsWith(" +
          JSON.stringify(path) + ") && document.body.innerText.includes(" + JSON.stringify(text) + ")")) return;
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
    fs.writeFileSync("docs/screenshots/phase6-" + name + ".png", Buffer.from(image.data, "base64"));
  }
  async function place(id) {
    await call("Page.navigate", {url: base + "/cars/" + id});
    await wait("/cars/" + id, "加入购车清单");
    await click("form[action^='/cart/add/'] button", "/cart", "前往结算");
    await click("a[href='/checkout']", "/checkout", "确认订单");
    await evaluate(`document.querySelector('[name=contactName]').value='王明';
      document.querySelector('[name=purchaseNote]').value='到店提车'`);
    assert.ok(await evaluate("document.querySelector('#phoneHint').innerText.includes('至少 7 位数字')"));
    await evaluate(`document.querySelector('[name=contactPhone]').value='123456';
      document.querySelector('[name=contactPhone]').dispatchEvent(new Event('input'))`);
    assert.ok(await evaluate("document.querySelector('main button').disabled && !document.querySelector('main form').checkValidity()"));
    await evaluate(`document.querySelector('[name=contactPhone]').value='(021) 123-4567';
      document.querySelector('[name=contactPhone]').dispatchEvent(new Event('input'))`);
    assert.ok(await evaluate("!document.querySelector('main button').disabled"));
    if (id === 1) await capture("checkout");
    await click("main button", "/account/orders/SO", "待支付");
  }
  await call("Page.navigate", {url: base + "/register"});
  await wait("/register", "用户注册");
  const password = JSON.stringify(process.env.APEX_ACCOUNT_PASSWORD);
  await evaluate("document.querySelector('[name=username]').value='buyer';" +
    "document.querySelector('[name=password]').value=" + password +
    ";document.querySelector('[name=confirmation]').value=" + password);
  await click("main button", "/login", "注册成功");
  await evaluate("document.querySelector('[name=password]').value=" + password);
  await click("main button", "/garage", "我的车库");
  await place(1);
  await capture("pending");
  await click("main a[href^='/payment/']", "/payment/", "教学模拟支付");
  await capture("payment");
  await click("form[action$='/failure'] button", "/account/orders/SO", "模拟支付失败");
  await click("main a[href^='/payment/']", "/payment/", "教学模拟支付");
  await click("form[action$='/success'] button", "/account/orders/SO", "模拟支付凭证");
  await capture("paid");
  await place(2);
  await click("main a[href$='/cancel']", "/account/orders/SO", "确认取消");
  await capture("confirm-cancel");
  await click("main button", "/account/orders/SO", "已取消");
  await capture("cancelled");
  await click("main a[href='/account/orders']", "/account/orders", "已支付");
  await capture("orders");
  await click("a[href$='status=PAID']", "/account/orders", "已支付");
  assert.equal(await evaluate("document.querySelectorAll('tbody tr').length"), 1);
  await click("tbody a", "/account/orders/SO", "模拟支付凭证");
  console.log("PASS: Edge checkout, failure, payment, cancellation, history and filter");
});
