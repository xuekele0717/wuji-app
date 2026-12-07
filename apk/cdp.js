// 通过 CDP 在设备 WebView 里执行 JS：node cdp.js "<expression>"
const http = require('http');

function getWs() {
  return new Promise((res, rej) => {
    http.get('http://127.0.0.1:9333/json', r => {
      let b = '';
      r.on('data', d => (b += d));
      r.on('end', () => {
        try {
          const page = JSON.parse(b).find(x => x.type === 'page');
          res(page.webSocketDebuggerUrl);
        } catch (e) { rej(e); }
      });
    }).on('error', rej);
  });
}

(async () => {
  const expr = process.argv[2] || '1+1';
  const wsUrl = await getWs();
  const ws = new WebSocket(wsUrl);
  const id = 1;
  ws.addEventListener('open', () => {
    ws.send(JSON.stringify({
      id,
      method: 'Runtime.evaluate',
      params: { expression: expr, returnByValue: true, awaitPromise: true }
    }));
  });
  ws.addEventListener('message', ev => {
    const msg = JSON.parse(ev.data);
    if (msg.id !== id) return;
    const r = msg.result && msg.result.result;
    if (msg.result && msg.result.exceptionDetails) {
      console.log('EXCEPTION: ' + JSON.stringify(msg.result.exceptionDetails.exception));
    } else {
      console.log(JSON.stringify(r && r.value !== undefined ? r.value : r, null, 2));
    }
    ws.close();
    process.exit(0);
  });
  ws.addEventListener('error', e => { console.error('WS ERR', e.message); process.exit(1); });
  setTimeout(() => { console.error('timeout'); process.exit(2); }, 15000);
})();
