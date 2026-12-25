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
    await evaluate("document.querySelector(" + JSON.stringify(selector) + ").click()");
    await wait(path, text);
  }
  async function capture(name) {
    assert.ok(await evaluate("Array.from(document.images).every(i => i.naturalWidth > 0)"));
    const image = await call("Page.captureScreenshot", {captureBeyondViewport: true});
    fs.writeFileSync("docs/screenshots/phase3-" + name + ".png", Buffer.from(image.data, "base64"));
  }
  async function login(username, path, text) {
    await evaluate("document.querySelector('[name=username]').value=" + JSON.stringify(username) +
      ";document.querySelector('[name=password]').value=" + JSON.stringify(process.env.APEX_ACCOUNT_PASSWORD));
    await click("main button", path, text);
  }
  await call("Page.navigate", {url: base + "/cars/1"});
  await wait("/cars/1", "登录后收藏");
  await click("main a[href^='/login']", "/login", "用户登录");
  await capture("login");
  await click("main a[href^='/register']", "/register", "用户注册");
  await capture("register");
  await evaluate("document.querySelector('[name=username]').value='driver';" +
    "document.querySelector('[name=confirmation]').value=" + JSON.stringify(process.env.APEX_ACCOUNT_PASSWORD));
  await login("driver", "/login", "注册成功");
  assert.equal(await evaluate("document.querySelector('[name=username]').value"), "driver");
  await login("driver", "/cars/1", "收藏车型");
  await click("form[action='/garage/favorites/1'] button", "/cars/1", "取消收藏");
  await capture("detail");
  await click("header a[href='/garage']", "/garage", "收藏 · 1");
  await capture("garage");
  await click("header button", "/", "登录");
  await click("header a[href='/garage']", "/login", "用户登录");
  await login("driver", "/garage", "收藏 · 1");
  await click("main form button", "/garage", "尚未收藏");
  await capture("empty");
  await click("header button", "/", "登录");
  await click("header a[href='/login']", "/login", "用户登录");
  await click("main a[href='/admin/login']", "/admin/login", "管理登录");
  await login("manager", "/admin", "管理员已登录");
  await capture("admin");
  console.log("PASS: Edge registration, login, favorite, logout, persistence, removal, admin login, 6 screenshots");
});
