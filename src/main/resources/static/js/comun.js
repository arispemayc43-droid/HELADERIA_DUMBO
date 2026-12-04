'use strict';
/* Utilidades compartidas por todas las pantallas (cliente, administrador y mesero). */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const bs = n => { n = Number(n || 0); return 'Bs ' + (Number.isInteger(n) ? n : n.toFixed(2)); };

/** fetch contra la API: devuelve JSON o lanza Error con el mensaje del servidor. */
async function api(url, opts = {}) {
  const o = { method: opts.method || (opts.body !== undefined ? 'POST' : 'GET'), headers: {}, credentials: 'same-origin' };
  if (opts.body !== undefined) { o.headers['Content-Type'] = 'application/json'; o.body = JSON.stringify(opts.body); }
  let r;
  try { r = await fetch(url, o); } catch (e) { throw new Error('No hay conexión con el servidor'); }
  let d = null;
  try { d = await r.json(); } catch (e) { /* respuesta sin cuerpo */ }
  if (!r.ok) { const err = new Error((d && d.error) || ('Error ' + r.status)); err.status = r.status; throw err; }
  return d;
}

function toast(msg, tipo) {
  const t = document.createElement('div');
  t.className = 'toast' + (tipo ? ' ' + tipo : '');
  t.textContent = msg;
  document.body.appendChild(t);
  requestAnimationFrame(() => t.classList.add('on'));
  setTimeout(() => { t.classList.remove('on'); setTimeout(() => t.remove(), 300); }, 3800);
}

function errorEn(form, msg) {
  let p = $('.err-msg', form);
  if (!p) { p = document.createElement('p'); p.className = 'err-msg'; form.appendChild(p); }
  p.textContent = msg || '';
}

function sonar() {
  try {
    const c = new (window.AudioContext || window.webkitAudioContext)();
    const o = c.createOscillator(), g = c.createGain();
    o.connect(g); g.connect(c.destination); o.frequency.value = 880; g.gain.value = 0.08;
    o.start(); setTimeout(() => { o.stop(); c.close(); }, 200);
  } catch (e) { /* el navegador puede bloquear el sonido hasta que el usuario toque la pantalla */ }
}
