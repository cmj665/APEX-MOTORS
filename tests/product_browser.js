const fs = require("node:fs");
const { spawn } = require("node:child_process");
const assert = require("node:assert/strict");
const [base, directory] = process.argv.slice(2);
const profile = directory + "/browser";
const edge = spawn(process.env.EDGE_BINARY || "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe", [
  "--headless=new", "--disable-gpu", "--no-first-run", "--remote-debugging-port=0",
  "--user-data-dir=" + profile, "about:blank"
], { stdio: "ignore", windowsHide: true });
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));

async function check() {
  const portFile = profile + "/DevToolsActivePort";
  for (let i = 0; i < 100 && !fs.existsSync(portFile); i++) await sleep(100);
  const port = fs.readFileSync(portFile, "utf8").split("\n")[0];
  const pages = await fetch("http://127.0.0.1:" + port + "/json/list", {
    signal: AbortSignal.timeout(10000)
  }).then(r => r.json());
  const socket = new WebSocket(pages.find(p => p.type === "page").webSocketDebuggerUrl);
  await new Promise(resolve => socket.onopen = resolve);
  let id = 0;
  function call(method, params = {}) {
    return new Promise((resolve, reject) => {
      socket.onmessage = event => {
        const response = JSON.parse(event.data);
        if (response.id !== id) return;
        if (response.error || response.result.exceptionDetails) reject(response);
        else resolve(response.result);
      };
      socket.send(JSON.stringify({ id: ++id, method, params }));
    });
  }
  const evaluate = async expression => (await call("Runtime.evaluate", {expression, returnByValue: true})).result.value;
  await call("Emulation.setDeviceMetricsOverride", {width: 1440, height: 1050, deviceScaleFactor: 1, mobile: false});
  fs.mkdirSync("docs/screenshots", {recursive: true});
  for (const [path, name] of [["/cars", "catalog"], ["/cars/1", "detail"], ["/cars/21", "missing"]]) {
    await call("Page.navigate", {url: base + path});
    for (let i = 0; i < 80; i++) {
      await sleep(100);
      if (await evaluate("location.pathname === '" + path + "' && document.readyState === 'complete'")) break;
    }
    assert.equal(await evaluate("location.pathname"), path);
    if (name === "missing") {
      assert.equal(await evaluate("mainPhoto.alt"), "图片暂不可用");
    } else {
      assert.deepEqual(await evaluate("Array.from(document.images).filter(i => !i.naturalWidth).map(i => i.src)"), []);
    }
    const screenshot = await call("Page.captureScreenshot", {captureBeyondViewport: true});
    fs.writeFileSync("docs/screenshots/" + name + ".png", Buffer.from(screenshot.data, "base64"));
    if (name === "detail") {
      assert.ok(await evaluate("document.querySelectorAll('.thumbs button')[1].click(); mainPhoto.src === document.querySelectorAll('.thumbs img')[1].src"));
    }
  }
  console.log("PASS: Edge gallery, missing image, 3 screenshots");
  socket.close();
}

check().catch(error => {
  console.error(error);
  process.exitCode = 1;
}).finally(() => {
  edge.kill();
  process.exit(process.exitCode || 0);
});
