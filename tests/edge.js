const fs = require("node:fs");
const { spawn } = require("node:child_process");

const [base, directory] = process.argv.slice(2);
const profile = directory + "/browser";
const edge = spawn(process.env.EDGE_BINARY || "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe", [
  "--headless=new", "--disable-gpu", "--no-first-run", "--remote-debugging-port=0",
  "--user-data-dir=" + profile, "about:blank"
], { stdio: "ignore", windowsHide: true });
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));

async function check(scenario) {
  const portFile = profile + "/DevToolsActivePort";
  for (let i = 0; i < 100 && !fs.existsSync(portFile); i++) await sleep(100);
  const port = fs.readFileSync(portFile, "utf8").split("\n")[0];
  const pages = await fetch("http://127.0.0.1:" + port + "/json/list", {
    signal: AbortSignal.timeout(10000)
  }).then(r => r.json());
  const socket = new WebSocket(pages.find(p => p.type === "page").webSocketDebuggerUrl);
  await new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error("Edge WebSocket connection timed out")), 10000);
    socket.onopen = () => {
      clearTimeout(timer);
      resolve();
    };
    socket.onerror = event => reject(new Error(event.message || "Edge WebSocket failed"));
  });
  let id = 0;
  function call(method, params = {}) {
    return new Promise((resolve, reject) => {
      const timer = setTimeout(() => reject(new Error("Edge command timed out: " + method)), 10000);
      socket.onmessage = event => {
        const response = JSON.parse(event.data);
        if (response.id !== id) return;
        clearTimeout(timer);
        if (response.error || response.result.exceptionDetails) reject(response);
        else resolve(response.result);
      };
      socket.send(JSON.stringify({ id: ++id, method, params }));
    });
  }
  const evaluate = async expression => (await call("Runtime.evaluate", {expression, returnByValue: true})).result.value;
  await call("Emulation.setDeviceMetricsOverride", {width: 1440, height: 1050, deviceScaleFactor: 1, mobile: false});
  fs.mkdirSync("docs/screenshots", {recursive: true});
  const acceptConfirmations = async () => {
    await call("Page.enable");
    socket.addEventListener("message", event => {
      const message = JSON.parse(event.data);
      if (message.method === "Page.javascriptDialogOpening" && message.params.type === "confirm") {
        socket.send(JSON.stringify({id: 1000000, method: "Page.handleJavaScriptDialog", params: {accept: true}}));
      }
    });
  };
  const errors = [];
  socket.addEventListener("message", event => {
    const {method, params} = JSON.parse(event.data);
    if (method === "Runtime.exceptionThrown") errors.push(params.exceptionDetails.text);
    if (method === "Runtime.consoleAPICalled" && params.type === "error") errors.push("console.error");
    if (method === "Network.responseReceived" && params.response.status >= 400)
      errors.push(params.response.status + " " + params.response.url);
  });
  await scenario({base, call, evaluate, sleep, acceptConfirmations, errors});
  socket.close();
}

module.exports = scenario => check(scenario).catch(error => {
  console.error(error);
  process.exitCode = 1;
}).finally(() => {
  edge.kill();
  process.exit(process.exitCode || 0);
});
