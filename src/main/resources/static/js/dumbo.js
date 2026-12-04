'use strict';
/* Pantallas del cliente: menú, carrito, pedido, delivery, cuenta, llamado al mesero, pago y copa. */

const PAGINA = location.pathname.split('/').pop() || 'index.html';
const EMO = { h1: '🍫', h2: '🍨', h3: '🥤', h4: '🍓', p1: '🎂', p2: '🍰', p3: '🧁', p4: '🥐', c1: '🍳', c2: '🍟', c3: '🍲', c4: '🍔', c5: '🍟', c6: '🍕' };
const FOTOS = { h1: '1563805042-7684c019e1cb', h2: '1497034825429-c343d7c6a68f', h3: '1572490122747-3968b75cc699', h4: '1488900128323-21503983a07e',
  p1: '1578985545062-69928b1d9587', p2: '1565958011703-44f9829ba187', p3: '1564355808539-22fda35bed7e', p4: '1509365390695-33aee754301f',
  c4: '1568901346375-23c9450c58cd', c5: '1573080496219-bb080dd4f877', c6: '1513104890138-7c749659a591' };
const ESTADOS = ['RECIBIDO', 'EN_COCINA', 'LISTO', 'ENTREGADO'];
const ETIQ_ESTADO = { RECIBIDO: 'Recibido', EN_COCINA: 'En cocina', LISTO: 'Listo', ENTREGADO: 'Entregado', CANCELADO: 'Cancelado' };

/* ---------------------------------------------------------------- carrito (en el navegador) */
const Cart = {
  k: 'dumbo_carrito',
  get() { try { return JSON.parse(localStorage.getItem(this.k)) || []; } catch (e) { return []; } },
  set(c) { try { localStorage.setItem(this.k, JSON.stringify(c)); } catch (e) { /* almacenamiento no disponible */ } },
  add(it) {
    const c = this.get();
    if (!it.copa) {
      const f = c.find(x => !x.copa && x.idProducto === it.idProducto);
      if (f) { f.cantidad += it.cantidad; this.set(c); return; }
    }
    c.push(it); this.set(c);
  },
  cambiar(i, d) { const c = this.get(); if (!c[i]) return; c[i].cantidad += d; if (c[i].cantidad <= 0) c.splice(i, 1); this.set(c); },
  vaciar() { try { localStorage.removeItem(this.k); } catch (e) { /* nada */ } },
  cantidad() { return this.get().reduce((a, x) => a + x.cantidad, 0); },
  total() { return this.get().reduce((a, x) => a + x.cantidad * x.precio, 0); },
  items() { return this.get().map(x => ({ idProducto: x.idProducto || null, cantidad: x.cantidad, copa: x.copa || null })); }
};

function volverA() {
  const v = new URLSearchParams(location.search).get('volver');
  return v && /^[a-z-]+\.html$/.test(v) ? v : null;
}

/* ---------------------------------------------------------------- tarjetas de producto */
let PRODUCTOS = [];

function tarjeta(p) {
  const emo = EMO[p.imagen] || ({ helados: '🍨', pasteles: '🍰', comidas: '🍽️' }[p.categoria]) || '🍽️';
  const boton = p.stock <= 0
    ? '<button class="btn sm cl" disabled>Agotado</button>'
    : `<button class="btn sm" data-add="${p.id}">Agregar</button>`;
  return `<article class="p"><div class="im">${p.etiqueta ? `<span class="etq">${esc(p.etiqueta)}</span>` : ''}${emo}` +
    `${p.imagen ? `<img src="img/${esc(p.imagen)}.jpg" data-c="${esc(p.imagen)}" alt="${esc(p.nombre)}" loading="lazy">` : ''}</div>` +
    `<div class="in"><h3>${esc(p.nombre)}</h3><small>${esc(p.descripcion || '')}</small><div class="pie"><span class="pr">${bs(p.precio)}</span>${boton}</div></div></article>`;
}

function fotosConRespaldo(raiz) {
  $$('img[data-c]', raiz).forEach(img => {
    const c = img.dataset.c;
    const fallar = () => {
      img.onerror = () => img.remove();
      if (FOTOS[c]) img.src = 'https://images.unsplash.com/photo-' + FOTOS[c] + '?auto=format&fit=crop&w=800&q=75';
      else img.remove();
    };
    img.onerror = fallar;
    if (img.complete && img.naturalWidth === 0) fallar();
  });
}

function barraCarrito() {
  const n = $('#nItems'), t = $('#tBar');
  if (n) n.textContent = Cart.cantidad();
  if (t) t.textContent = bs(Cart.total());
}

document.addEventListener('click', e => {
  const b = e.target.closest('[data-add]');
  if (!b) return;
  const p = PRODUCTOS.find(x => String(x.id) === b.dataset.add);
  if (!p) return;
  Cart.add({ idProducto: p.id, nombre: p.nombre, precio: Number(p.precio), cantidad: 1 });
  toast(p.nombre + ' agregado a tu pedido');
  barraCarrito();
});

/* ---------------------------------------------------------------- páginas */
const PAGINAS = {

  async 'index.html'() {
    const cont = $('#destacados');
    if (!cont) return;
    PRODUCTOS = await api('/api/productos');
    const quiero = ['h2', 'p1', 'c1'];
    cont.innerHTML = quiero.map(c => PRODUCTOS.find(p => p.imagen === c)).filter(Boolean).map(tarjeta).join('')
      || PRODUCTOS.slice(0, 3).map(tarjeta).join('');
    fotosConRespaldo(cont);
  },

  async 'menu.html'() {
    PRODUCTOS = await api('/api/productos');
    const grupos = [['helados', '🍨 Helados'], ['pasteles', '🍰 Pasteles'], ['comidas', '🍽️ Comidas']];
    $('#lista').innerHTML = grupos.map(([cat, titulo]) => {
      const items = PRODUCTOS.filter(p => p.categoria === cat);
      return items.length ? `<h2 class="t" id="${cat}" style="margin-top:14px">${titulo}</h2><div class="grid">${items.map(tarjeta).join('')}</div>` : '';
    }).join('') || '<p class="sub">El menú no está disponible por ahora.</p>';
    fotosConRespaldo($('#lista'));
    barraCarrito();
  },

  async 'mesa.html'() {
    const mesas = await api('/api/mesas');
    const cont = $('#mesas');
    let elegida = null;
    cont.innerHTML = mesas.map(m => `<button type="button" class="mesa${m.estado === 'OCUPADA' ? ' oc' : ''}" data-n="${m.numero}">${m.numero}<small>${m.estado === 'OCUPADA' ? 'Ocupada' : 'Libre'} · ${m.capacidad}p</small></button>`).join('');
    cont.addEventListener('click', e => {
      const b = e.target.closest('[data-n]'); if (!b) return;
      $$('.mesa', cont).forEach(x => x.classList.remove('sel'));
      b.classList.add('sel'); elegida = Number(b.dataset.n);
      $('#eleg').textContent = 'Mesa elegida: ' + elegida;
    });
    $('#fm').addEventListener('submit', async e => {
      e.preventDefault();
      if (!elegida) { errorEn(e.target, 'Elige tu mesa primero.'); return; }
      try {
        await api('/api/mesa/elegir', { body: { numero: elegida, codigo: $('#cod').value } });
        location.href = 'menu.html';
      } catch (err) { errorEn(e.target, err.message); }
    });
  },

  async 'pedido.html'() {
    const cont = $('#lineas');
    const yo = await api('/api/auth/yo');
    $('#ctx').innerHTML = yo.mesa ? 'Pedido para la <b>mesa ' + yo.mesa + '</b>.' : 'Aún no elegiste tu mesa. <a href="mesa.html" style="color:var(--rojo);font-weight:800">Elegir mesa</a>';

    async function pintar() {
      const c = Cart.get();
      if (!c.length) {
        cont.innerHTML = '<p class="sub">Aún no agregaste productos.</p><a class="btn cl sm" href="menu.html">Ir al menú</a>';
        $('#total').textContent = bs(0);
        return;
      }
      cont.innerHTML = c.map((x, i) => `<div class="ln"><span><b>${esc(x.nombre)}</b>${x.desc ? '<br><small>' + esc(x.desc) + '</small>' : ''}</span>` +
        `<span><span class="q"><button type="button" data-m="${i}" aria-label="Quitar uno">−</button><b>${x.cantidad}</b><button type="button" data-p="${i}" aria-label="Agregar uno">+</button></span> <b>${bs(x.precio * x.cantidad)}</b></span></div>`).join('');
      try {
        const q = await api('/api/pedidos/cotizar', { body: { tipo: 'MESA', items: Cart.items() } });
        $('#total').textContent = bs(q.total);
      } catch (e) { $('#total').textContent = bs(Cart.total()); }
    }
    cont.addEventListener('click', e => {
      const m = e.target.closest('[data-m]'), p = e.target.closest('[data-p]');
      if (m) Cart.cambiar(Number(m.dataset.m), -1);
      else if (p) Cart.cambiar(Number(p.dataset.p), 1);
      else return;
      pintar();
    });
    $('#enviar').addEventListener('click', async () => {
      if (!Cart.cantidad()) { toast('Agrega productos primero', 'err'); return; }
      const y = await api('/api/auth/yo');
      if (!y.logueado) { location.href = 'ingresar.html?volver=pedido.html'; return; }
      if (!y.mesa) { toast('Primero elige tu mesa', 'err'); setTimeout(() => location.href = 'mesa.html', 900); return; }
      const btn = $('#enviar'); btn.disabled = true;
      try {
        const p = await api('/api/pedidos', { body: { tipo: 'MESA', items: Cart.items(), nota: $('#n').value } });
        Cart.vaciar();
        location.href = 'seguir-pedido.html?n=' + p.id;
      } catch (err) { toast(err.message, 'err'); btn.disabled = false; }
    });
    pintar();
  },

  async 'delivery.html'() {
    const form = $('#fd');
    const yo = await api('/api/auth/yo');
    if (yo.logueado) { $('#n').value = yo.nombre + ' ' + yo.apellidos; $('#t').value = yo.telefono || ''; }
    const tipo = () => $('input[name=tipo]:checked').value;
    const resumen = $('#resumen');
    resumen.innerHTML = Cart.cantidad()
      ? '<h3>Tu pedido</h3>' + Cart.get().map(x => `<div class="ln"><span>${x.cantidad}× ${esc(x.nombre)}</span><b>${bs(x.precio * x.cantidad)}</b></div>`).join('')
      : '<p class="sub">Aún no agregaste productos.</p><a class="btn cl sm" href="menu.html">Ir al menú</a>';

    async function total() {
      $('#datosEnvio').hidden = tipo() !== 'DELIVERY';
      if (!Cart.cantidad()) { $('#total').textContent = bs(0); return; }
      try { $('#total').textContent = bs((await api('/api/pedidos/cotizar', { body: { tipo: tipo(), items: Cart.items() } })).total); }
      catch (e) { $('#total').textContent = bs(Cart.total()); }
    }
    $$('input[name=tipo]').forEach(r => r.addEventListener('change', total));
    total();

    form.addEventListener('submit', async e => {
      e.preventDefault();
      if (!Cart.cantidad()) { errorEn(form, 'Agrega productos desde el menú primero.'); return; }
      const y = await api('/api/auth/yo');
      if (!y.logueado) { location.href = 'ingresar.html?volver=delivery.html'; return; }
      const ref = $('#r').value.trim();
      const dir = tipo() === 'DELIVERY' ? ($('#d').value.trim() + (ref ? ' (Ref: ' + ref + ')' : '')) : null;
      try {
        const p = await api('/api/pedidos', { body: { tipo: tipo(), items: Cart.items(), nombreContacto: $('#n').value, telefono: $('#t').value,
          direccion: dir, metodoPago: $('input[name=pg]:checked').value } });
        Cart.vaciar();
        location.href = 'seguir-pedido.html?n=' + p.id;
      } catch (err) { errorEn(form, err.message); }
    });
  },

  async 'ingresar.html'() {
    const v = volverA();
    if (v) $('#lnkReg').href = 'registro.html?volver=' + v;
    $('#fl').addEventListener('submit', async e => {
      e.preventDefault();
      try {
        await api('/api/auth/ingresar', { body: { email: $('#e').value, password: $('#p').value } });
        location.href = v || 'cuenta.html';
      } catch (err) { errorEn(e.target, err.message); }
    });
  },

  async 'registro.html'() {
    const v = volverA();
    if (v) $('#lnkIng').href = 'ingresar.html?volver=' + v;
    $('#fr').addEventListener('submit', async e => {
      e.preventDefault();
      try {
        await api('/api/auth/registro', { body: { nombre: $('#n').value, apellidos: $('#a').value, telefono: $('#t').value, email: $('#e').value, password: $('#p').value } });
        location.href = v || 'cuenta.html';
      } catch (err) { errorEn(e.target, err.message); }
    });
  },

  async 'cuenta.html'() {
    const yo = await api('/api/auth/yo');
    if (!yo.logueado) return;
    $('#ptsTxt').textContent = yo.puntos + ' de 10 · junta 10 puntos para un helado gratis';
    $('#ptsBar').style.width = Math.min(100, yo.puntos * 10) + '%';
    $('#datos').innerHTML = `<h3>Mis datos</h3><p class="sub">${esc(yo.nombre)} ${esc(yo.apellidos)}<br>${esc(yo.email)}${yo.telefono ? '<br>' + esc(yo.telefono) : ''}</p><button class="btn cl sm" id="salir">Cerrar sesión</button>`;
    $('#salir').addEventListener('click', async () => { await api('/api/auth/salir', { body: {} }); location.href = 'index.html'; });
    const peds = await api('/api/pedidos/mios');
    if (peds.length) {
      $('#pedidos').innerHTML = '<div class="sc"><table><tr><th>#</th><th>Fecha</th><th>Tipo</th><th>Total</th><th>Estado</th></tr>' +
        peds.map(p => `<tr><td><a href="seguir-pedido.html?n=${p.id}" style="color:var(--rojo);font-weight:800">${p.id}</a></td><td>${esc(p.fecha)}</td><td>${esc(p.origen)}</td><td>${bs(p.total)}</td><td><span class="tag ${p.estado === 'ENTREGADO' ? 've' : p.estado === 'CANCELADO' ? 'ro' : ''}">${ETIQ_ESTADO[p.estado]}</span></td></tr>`).join('') + '</table></div>';
    }
  },

  async 'seguir-pedido.html'() {
    const caja = $('#estado');
    let timer = null;
    async function buscar(n) {
      clearInterval(timer);
      try {
        const p = await api('/api/pedidos/' + encodeURIComponent(n));
        pintar(p);
        if (p.estado !== 'ENTREGADO' && p.estado !== 'CANCELADO') timer = setInterval(() => refrescar(n), 5000);
      } catch (err) {
        if (err.status === 401) caja.innerHTML = `<h3>Estado del pedido</h3><p class="sub">Inicia sesión para ver tus pedidos.</p><a class="btn sm" href="ingresar.html?volver=seguir-pedido.html">Ingresar</a>`;
        else caja.innerHTML = `<h3>Estado del pedido</h3><p class="err-msg">${esc(err.message)}</p>`;
      }
    }
    async function refrescar(n) {
      try { const p = await api('/api/pedidos/' + n); pintar(p); if (p.estado === 'ENTREGADO' || p.estado === 'CANCELADO') clearInterval(timer); } catch (e) { /* se reintenta */ }
    }
    function pintar(p) {
      const i = ESTADOS.indexOf(p.estado);
      const lineas = p.estado === 'CANCELADO'
        ? '<p class="err-msg">Este pedido fue cancelado.</p>'
        : '<ol class="tl">' + ESTADOS.map((e, k) => `<li class="${p.estado === 'ENTREGADO' || k < i ? 'ok' : k === i ? 'now' : ''}">${ETIQ_ESTADO[e]}</li>`).join('') + '</ol>';
      caja.innerHTML = `<h3>Pedido #${p.id} · ${esc(p.origen)}</h3>${lineas}<p class="sub">${p.items.map(x => x.cantidad + '× ' + esc(x.nombre)).join(', ')} · <b>${bs(p.total)}</b></p>`;
    }
    $('#fs').addEventListener('submit', e => { e.preventDefault(); if ($('#n').value) buscar($('#n').value); });
    const n = new URLSearchParams(location.search).get('n');
    if (n) { $('#n').value = n; buscar(n); }
  },

  async 'pagar.html'() {
    const yo = await api('/api/auth/yo');
    if (!yo.mesa) { $('#cuenta').innerHTML = '<p class="sub">Primero elige tu mesa.</p><a class="btn cl sm" href="mesa.html">Elegir mesa</a>'; $('#fp').hidden = true; return; }
    $('#ctx').textContent = 'Mesa ' + yo.mesa;
    let total = 0;
    try {
      const c = await api('/api/pedidos/cuenta');
      total = Number(c.total);
      $('#cuenta').innerHTML = c.items.length
        ? c.items.map(x => `<div class="ln"><span>${x.cantidad}× ${esc(x.nombre)}</span><b>${bs(x.subtotal)}</b></div>`).join('') + `<div class="tot"><span>Total</span><span>${bs(c.total)}</span></div>`
        : '<p class="sub">Aún no hay consumo por pagar en esta mesa.</p>';
      if (!c.items.length) $('#fp').hidden = true;
    } catch (e) { $('#cuenta').innerHTML = `<p class="err-msg">${esc(e.message)}</p>`; return; }
    const por = () => { const n = Number($('#div').value); $('#porPersona').textContent = n > 1 ? 'Son ' + bs(total / n) + ' por persona.' : ''; };
    $('#div').addEventListener('change', por);
    $('#fp').addEventListener('submit', async e => {
      e.preventDefault();
      try {
        await api('/api/pedidos/pagar', { body: { metodo: $('input[name=m]:checked').value, dividir: Number($('#div').value) } });
        $('#fp').hidden = true; $('#listo').hidden = false;
      } catch (err) { errorEn(e.target, err.message); }
    });
  },

  async 'llamar-mesero.html'() {
    const yo = await api('/api/auth/yo');
    $('#ctx').textContent = yo.mesa ? 'Llamando desde la mesa ' + yo.mesa + '.' : '';
    async function llamar(motivo) {
      if (!yo.mesa) { toast('Primero elige tu mesa', 'err'); setTimeout(() => location.href = 'mesa.html', 900); return; }
      try {
        await api('/api/llamados', { body: { motivo } });
        $('#enviado').hidden = false;
        $('#enviadoTxt').textContent = '«' + motivo + '». Un mesero irá a tu mesa en un momento.';
      } catch (err) { toast(err.message, 'err'); }
    }
    $$('[data-motivo]').forEach(b => b.addEventListener('click', () => llamar(b.dataset.motivo)));
    const otro = $('[data-otro]');
    if (otro) otro.addEventListener('click', () => { const m = prompt('¿Qué necesitas?'); if (m && m.trim()) llamar(m.trim()); });
  },

  async 'armar-copa.html'() {
    const op = await api('/api/copa/opciones');
    $('#optT').innerHTML = op.tamanos.map(t => `<label><input type="radio" name="t" value="${t.id}">${esc(t.nombre[0].toUpperCase() + t.nombre.slice(1))} · ${bs(t.precio)}</label>`).join('');
    $('#optS').innerHTML = op.sabores.map(s => `<label><input type="checkbox" name="s" value="${esc(s)}">${esc(s)}</label>`).join('');
    $('#optP').innerHTML = op.toppings.map(t => `<label><input type="checkbox" name="tp" value="${t.id}">${esc(t.nombre[0].toUpperCase() + t.nombre.slice(1))} · +${bs(t.precio)}</label>`).join('');
    const form = $('#fc');
    const sel = () => ({
      tamano: ($('input[name=t]:checked', form) || {}).value || null,
      sabores: $$('input[name=s]:checked', form).map(x => x.value),
      toppings: $$('input[name=tp]:checked', form).map(x => x.value)
    });
    let copaActual = null;
    async function actualizar() {
      const c = sel();
      $('#rT').textContent = c.tamano ? op.tamanos.find(t => t.id === c.tamano).nombre : '—';
      $('#rS').textContent = c.sabores.join(', ') || '—';
      $('#rP').textContent = c.toppings.map(id => op.toppings.find(t => t.id === id).nombre).join(', ') || '—';
      copaActual = null;
      if (!c.tamano || !c.sabores.length) { $('#rTot').textContent = bs(0); return; }
      try { const r = await api('/api/copa/cotizar', { body: c }); copaActual = { ...c, precio: Number(r.precio), desc: r.descripcion }; $('#rTot').textContent = bs(r.precio); }
      catch (e) { $('#rTot').textContent = bs(0); }
    }
    form.addEventListener('change', e => {
      if (e.target.name === 's' && $$('input[name=s]:checked', form).length > 3) { e.target.checked = false; toast('Máximo 3 sabores', 'err'); return; }
      actualizar();
    });
    $('#addCopa').addEventListener('click', () => {
      if (!copaActual) { toast('Elige un tamaño y al menos un sabor', 'err'); return; }
      Cart.add({ idProducto: null, nombre: 'Copa personalizada', desc: copaActual.desc, precio: copaActual.precio, cantidad: 1,
        copa: { tamano: copaActual.tamano, sabores: copaActual.sabores, toppings: copaActual.toppings } });
      location.href = 'pedido.html';
    });
  }
};

/* ---------------------------------------------------------------- arranque */
(async function () {
  try {
    const yo = await api('/api/auth/yo');
    const link = $('.nav a[href="cuenta.html"]');
    if (link && yo.logueado) link.textContent = '👤 ' + yo.nombre;
  } catch (e) { /* la navegación funciona igual sin sesión */ }
  const f = PAGINAS[PAGINA];
  if (f) { try { await f(); } catch (e) { toast(e.message, 'err'); } }
})();
