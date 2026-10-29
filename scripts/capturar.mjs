// Capturas de pantalla de Traza con Edge headless por CDP (sin puppeteer).
//
//   node capturar.mjs <usuario> <clave> <salida> <ancho> ruta#nombre ...
//
// Inicia sesion por la API, mete el token en el localStorage del origen y
// captura la pagina completa de cada ruta en el ancho pedido.
//
// El puerto de depuracion se sortea en cada ejecucion: con uno fijo, Edge
// reutiliza una instancia ajena que ya lo tenga abierto y la navegacion falla.
import { writeFileSync, mkdirSync, rmSync } from 'node:fs';
import { spawn, execFileSync } from 'node:child_process';
import { basename, join } from 'node:path';
import { tmpdir } from 'node:os';

const [usuario, clave, salida, anchoTxt, ...rutas] = process.argv.slice(2);
const ancho = Number(anchoTxt);
const API = 'http://localhost:8080/api/v1';
const APP = 'http://localhost:5173';
const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe';

const espera = (ms) => new Promise((r) => setTimeout(r, ms));

const login = await fetch(`${API}/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username: usuario, password: clave }),
});
if (!login.ok) throw new Error(`login ${login.status}: ${await login.text()}`);
const { token } = await login.json();
if (!token) throw new Error('el login no devolvio token');

const puerto = 9500 + Math.floor(Math.random() * 400);
const perfil = join(tmpdir(), `traza-captura-${puerto}`);
mkdirSync(perfil, { recursive: true });
const edge = spawn(
  EDGE,
  [
    '--headless=new',
    `--remote-debugging-port=${puerto}`,
    `--user-data-dir=${perfil}`,
    '--no-first-run',
    '--hide-scrollbars',
    'about:blank',
  ],
  { stdio: 'ignore' },
);

/**
 * Cerrar Edge y borrar su perfil. Se llama siempre, tambien si algo revienta.
 *
 * `edge.kill()` no basta en Windows: Edge se relanza en otro proceso que ya no
 * es hijo de node, asi que matar el pid que devolvio spawn deja vivo el
 * navegador con sus ~9 procesos y su perfil de ~900 MB en TEMP. Una vez
 * quedaron 31 navegadores huerfanos y 23 GB de basura. Por eso se buscan los
 * procesos por el nombre de ESTE perfil, que es unico por ejecucion.
 */
let limpiado = false;
function limpiar() {
  if (limpiado) return;
  limpiado = true;
  try {
    edge.kill();
  } catch {
    /* ya habia muerto */
  }
  try {
    execFileSync(
      'powershell',
      [
        '-NoProfile',
        '-Command',
        `Get-CimInstance Win32_Process -Filter "Name='msedge.exe'" | ` +
          `Where-Object { $_.CommandLine -like '*${basename(perfil)}*' } | ` +
          'ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }',
      ],
      { stdio: 'ignore', timeout: 20000 },
    );
  } catch {
    /* si powershell no esta, al menos queda el kill de arriba */
  }
  try {
    rmSync(perfil, { recursive: true, force: true, maxRetries: 5 });
  } catch {
    /* lo borrara el sistema; no vale fallar la captura por esto */
  }
}

process.on('exit', limpiar);
for (const senal of ['SIGINT', 'SIGTERM', 'SIGHUP']) process.on(senal, () => process.exit(130));

let objetivo = null;
for (let i = 0; i < 40 && !objetivo; i++) {
  await espera(250);
  try {
    const lista = await (await fetch(`http://127.0.0.1:${puerto}/json/list`)).json();
    // Tiene que ser la pestana en blanco: si se cuela la pagina de una
    // extension, Edge contesta "Cannot navigate to invalid URL".
    objetivo = lista.find(
      (t) => t.type === 'page' && t.webSocketDebuggerUrl && /^(about:blank|http)/.test(t.url),
    );
  } catch {
    /* todavia no abrio el puerto */
  }
}
if (!objetivo) throw new Error('Edge no expuso el puerto de depuracion');

const ws = new WebSocket(objetivo.webSocketDebuggerUrl);
await new Promise((ok, mal) => {
  ws.onopen = ok;
  ws.onerror = mal;
});

let id = 0;
const pendientes = new Map();
const eventos = new Map();
ws.onmessage = (m) => {
  const msg = JSON.parse(m.data);
  if (msg.id && pendientes.has(msg.id)) {
    const { ok, mal } = pendientes.get(msg.id);
    pendientes.delete(msg.id);
    if (msg.error) mal(new Error(`${msg.method ?? ''} ${JSON.stringify(msg.error)}`));
    else ok(msg.result);
  } else if (msg.method && eventos.has(msg.method)) {
    eventos.get(msg.method)();
    eventos.delete(msg.method);
  }
};
const cdp = (method, params = {}) =>
  new Promise((ok, mal) => {
    const n = ++id;
    pendientes.set(n, { ok, mal: (e) => mal(new Error(`${method}: ${e.message}`)) });
    ws.send(JSON.stringify({ id: n, method, params }));
  });
const evento = (method) => new Promise((ok) => eventos.set(method, ok));

const medidas = (alto) =>
  cdp('Emulation.setDeviceMetricsOverride', {
    width: ancho,
    height: alto,
    deviceScaleFactor: 2,
    mobile: ancho < 768,
  });

await cdp('Page.enable');
await espera(500); // recien arrancado, el target rechaza la primera navegacion

// El token vive en el localStorage del origen, asi que primero hay que estar en el.
const primera = evento('Page.loadEventFired');
await cdp('Page.navigate', { url: `${APP}/login` });
await primera;
await cdp('Runtime.evaluate', {
  expression: `localStorage.setItem('token', ${JSON.stringify(token)})`,
});

mkdirSync(salida, { recursive: true });
for (const entrada of rutas) {
  const [cruda, nombre] = entrada.split('#');
  // Sin la barra inicial a proposito: Git Bash convierte /stock en una
  // ruta de Windows (C:/Program Files/Git/stock) antes de que node la vea.
  const ruta = cruda.startsWith('/') ? cruda : `/${cruda}`;
  await medidas(900);
  const cargada = evento('Page.loadEventFired');
  await cdp('Page.navigate', { url: `${APP}${ruta}` });
  await cargada;
  await espera(2500); // los datos llegan despues del load

  const { result } = await cdp('Runtime.evaluate', {
    expression: 'Math.ceil(document.documentElement.scrollHeight)',
  });
  await medidas(Math.min(result.value + 4, 4000));
  await espera(400);

  const { data } = await cdp('Page.captureScreenshot', { format: 'jpeg', quality: 82 });
  const archivo = join(salida, `${nombre}-${ancho}.jpg`);
  writeFileSync(archivo, Buffer.from(data, 'base64'));
  console.log(`${archivo}  (${ancho}x${result.value})`);
}

// Browser.close apaga el navegador por el propio protocolo, que es lo unico
// que funciona igual aunque el pid de spawn ya no sea el del navegador.
try {
  await cdp('Browser.close');
} catch {
  /* si no contesta, de limpiar se encarga limpiar() */
}
ws.close();
limpiar();
process.exit(0);
