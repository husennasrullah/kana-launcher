// Pakai: node render.mjs [detik,detik,...]  -> tanpa argumen: kana-promo.mp4, dengan argumen: gambar uji ke $OUT
import { spawn, spawnSync } from 'node:child_process'
import { mkdtempSync, writeFileSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
const here = import.meta.dirname, FPS = 30, WORKERS = 4
const stills = process.argv[2]?.split(',').map(Number)
const tmp = mkdtempSync(join(process.env.OUT ?? tmpdir(), 'kana-'))
async function open(i) {
  const chrome = spawn('google-chrome', ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--allow-file-access-from-files', '--remote-debugging-port=0', `--user-data-dir=${tmp}/p${i}`, 'about:blank'])
  const port = await new Promise(r => { let s = ''; chrome.stderr.on('data', d => { s += d; const m = s.match(/127\.0\.0\.1:(\d+)/); if (m) r(m[1]) }) })
  const tab = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(t => t.type === 'page')
  const ws = new WebSocket(tab.webSocketDebuggerUrl); await new Promise(r => ws.onopen = r)
  let id = 0; const wait = new Map()
  ws.onmessage = e => { const m = JSON.parse(e.data); wait.get(m.id)?.(m); wait.delete(m.id) }
  const send = (method, params = {}) => new Promise((r, j) => { wait.set(++id, m => m.error ? j(new Error(m.error.message)) : r(m.result)); ws.send(JSON.stringify({ id, method, params })) })
  const js = async x => { const r = await send('Runtime.evaluate', { expression: x, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error(JSON.stringify(r.exceptionDetails)); return r.result.value }
  await send('Emulation.setDeviceMetricsOverride', { width: 1080, height: 1920, deviceScaleFactor: 1, mobile: false })
  await send('Page.navigate', { url: `file://${here}/video.html` })
  while (!await js("document.readyState==='complete' && !!window.seek")) await new Promise(r => setTimeout(r, 50))
  await js('Promise.all([document.fonts.ready,...[...document.images].map(i=>i.decode())]).then(()=>true)')
  return { js, chrome, shot: async (t, f) => { await js(`seek(${t})`); const r = await send('Page.captureScreenshot', { format: 'jpeg', quality: 95 }); writeFileSync(f, Buffer.from(r.data, 'base64')) } }
}
const tabs = await Promise.all(Array.from({ length: WORKERS }, (_, i) => open(i)))
const dur = await tabs[0].js('DUR'), times = stills ?? Array.from({ length: dur * FPS }, (_, i) => i / FPS)
let next = 0
await Promise.all(tabs.map(async t => { while (next < times.length) { const i = next++; await t.shot(times[i], `${tmp}/${String(i).padStart(5, '0')}.jpg`) } }))
await Promise.all(tabs.map(t => new Promise(r => { t.chrome.on('exit', r); t.chrome.kill() })))
if (stills) console.log(tmp)
else {
  const r = spawnSync('ffmpeg', ['-y', '-loglevel', 'error', '-framerate', FPS, '-i', `${tmp}/%05d.jpg`, '-i', `${here}/music.wav`, '-c:v', 'libx264', '-crf', '18', '-preset', 'medium', '-vf', 'scale=out_color_matrix=bt709:out_range=tv,format=yuv420p', '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709', '-c:a', 'aac', '-b:a', '192k', '-shortest', '-movflags', '+faststart', `${here}/kana-promo.mp4`].map(String), { stdio: 'inherit' })
  rmSync(tmp, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 }); process.exit(r.status)
}
