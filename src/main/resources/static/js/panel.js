'use strict';
/* Paneles del personal: administrador (/admin) y mesero (/mesero), con avisos en vivo (SSE). */

const ROL = location.pathname.includes('/mesero/') ? 'MESERO' : 'ADMIN';
const PAGINA = location.pathname.split('/').pop() || 'index.html';
const ETIQ = { RECIBIDO: 'Recibido', EN_COCINA: 'En cocina', LISTO: 'Listo', ENTREGADO: 'Entregado', CANCELADO: 'Cancelado' };
const SIGUIENTE = { RECIBIDO: ['EN_COCINA', 'A cocina'], EN_COCINA: ['LISTO', 'Marcar listo'], LISTO: ['ENTREGADO', 'Entregar'] };
const CLASE_ESTADO = { RECIBIDO: 'am', EN_COCINA: 'am', LISTO: 've', ENTREGADO: 'gr', CANCELADO: 'ro' };

let recargar = null;           // cada pantalla indica cómo volver a leer sus datos
let reintento = null;

/** api() que además regresa al login si la sesión venció. */
async function sapi(url, opts) {
  try { return await api(url, opts); }
  catch (e) { if (e.status === 401 || e.status === 403) location.href = 'login.html'; throw e; }
}

function loginPage() {
  const form = $('form');
  form.addEventListener('submit', async e => {
    e.preventDefault();
    try {
      await api('/api/staff/login', { body: { usuario: $('#u').value, password: $('#pw').value, rol: ROL } });
      location.href = 'index.html';
    } catch (err) { errorEn(form, err.message); }
  });
}

async function actualizarCampana() {
  const i = $('.bell i');
  if (!i) return;
  try { i.textContent = (await sapi('/api/admin/resumen')).llamadasPendientes; } catch (e) { /* se reintenta en el próximo aviso */ }
}

function conectarEnVivo() {
  if (!window.EventSource) return;
  const es = new EventSource('/api/avisos/stream');
  es.addEventListener('aviso', ev => {
    try { toast(JSON.parse(ev.data).mensaje); } catch (e) { /* mensaje ilegible */ }
    sonar();
    if (recargar) recargar();
    if (ROL === 'ADMIN') actualizarCampana();
  });
  es.addEventListener('refrescar', () => { if (recargar) recargar(); });
  es.onerror = () => { /* el navegador reintenta solo */ };
}

const fecha = s => esc(s);
const etiquetaEstado = e => `<span class="tag ${CLASE_ESTADO[e] || ''}">${ETIQ[e] || e}</span>`;

/* ===================================================== ADMINISTRADOR */
const ADMIN = {

  async 'index.html'() {
    const main = $('main');
    main.innerHTML = `<h2 class="t">Pedidos y llamadas</h2><div class="kpis" id="kpis"></div>
      <div class="box"><h3>🔔 Llamadas de mesas</h3><div id="llamadas"></div></div>
      <div class="box"><h3>🧾 Pedidos entrantes</h3><div class="sc"><table><thead><tr><th>#</th><th>Origen</th><th>Cliente</th><th>Detalle</th><th>Total</th><th>Estado</th><th></th></tr></thead><tbody id="pedidos"></tbody></table></div></div>
      <div class="box"><h3>🪑 Mesas</h3><div class="mesas" id="mesas"></div><p class="sub">Amarillo = ocupada. Toca una mesa ocupada para liberarla.</p></div>`;
    let meseros = [];

    async function cargar() {
      const [res, lls, peds, mesas, ms] = await Promise.all([sapi('/api/admin/resumen'), sapi('/api/admin/llamados'), sapi('/api/admin/pedidos'), sapi('/api/mesas'), sapi('/api/admin/meseros')]);
      meseros = ms;
      $('#kpis').innerHTML = `<div class="kpi">Pedidos hoy<b>${res.pedidosHoy}</b></div><div class="kpi">Ventas hoy<b>${bs(res.ventasHoy)}</b></div><div class="kpi">Llamadas por derivar<b>${res.llamadasPendientes}</b></div><div class="kpi">Mesas ocupadas<b>${res.mesasOcupadas}</b></div>`;
      const campana = $('.bell i'); if (campana) campana.textContent = res.llamadasPendientes;

      $('#llamadas').innerHTML = lls.length ? lls.map(l => {
        const opciones = '<option value="">Elegir mesero…</option>' + meseros.map(m => `<option value="${m.id}"${l.idMesero === m.id ? ' selected' : ''}>${esc(m.nombre)}</option>`).join('');
        return `<div class="alert"><span><b>Mesa ${l.mesa}</b> · ${esc(l.motivo)}${l.descripcion ? ' — ' + esc(l.descripcion) : ''} <small>${fecha(l.fecha)}</small> ` +
          (l.estado === 'DERIVADO' ? `<span class="tag ve">Derivada a ${esc(l.mesero)}</span>` : '<span class="tag">Por derivar</span>') + '</span>' +
          `<span class="acc"><select data-sel="${l.id}" aria-label="Mesero">${opciones}</select><button class="btn sm ve" data-acc="derivar" data-id="${l.id}">${l.estado === 'DERIVADO' ? 'Reasignar' : 'Derivar al mesero'}</button></span></div>`;
      }).join('') : '<p class="sub">Sin llamadas por ahora.</p>';

      $('#pedidos').innerHTML = peds.length ? peds.map(p => {
        const sig = SIGUIENTE[p.estado];
        const acciones = [];
        if (sig) acciones.push(`<button class="btn sm" data-acc="estado" data-id="${p.id}" data-est="${sig[0]}">${sig[1]}</button>`);
        if (!p.pagado && p.estado !== 'CANCELADO') acciones.push(`<button class="btn sm ve" data-acc="cobrar" data-id="${p.id}">Cobrar</button>`);
        if (p.estado === 'RECIBIDO' || p.estado === 'EN_COCINA') acciones.push(`<button class="btn sm cl" data-acc="estado" data-id="${p.id}" data-est="CANCELADO">Cancelar</button>`);
        return `<tr><td>${p.id}<br><small>${fecha(p.fecha)}</small></td><td>${esc(p.origen)}</td><td>${esc(p.cliente)}${p.telefono ? '<br><small>' + esc(p.telefono) + '</small>' : ''}</td>` +
          `<td>${p.items.map(i => i.cantidad + '× ' + esc(i.nombre)).join(', ')}${p.nota ? '<br><small>📝 ' + esc(p.nota) + '</small>' : ''}${p.direccion ? '<br><small>📍 ' + esc(p.direccion) + '</small>' : ''}</td>` +
          `<td>${bs(p.total)}<br>${p.pagado ? '<span class="tag ve">Pagado</span>' : '<span class="tag gr">Por cobrar</span>'}${p.metodoPago ? '<br><small>' + esc(p.metodoPago) + '</small>' : ''}</td>` +
          `<td>${etiquetaEstado(p.estado)}</td><td class="acc">${acciones.join(' ')}</td></tr>`;
      }).join('') : '<tr><td colspan="7">Aún no hay pedidos.</td></tr>';

      $('#mesas').innerHTML = mesas.map(m => `<div class="mesa${m.estado === 'OCUPADA' ? ' oc' : ''}"${m.estado === 'OCUPADA' ? ` data-mesa="${m.id}"` : ''}>${m.numero}<small>${m.estado === 'OCUPADA' ? 'Ocupada' : 'Libre'}</small></div>`).join('');
    }

    main.addEventListener('click', async e => {
      const m = e.target.closest('[data-mesa]');
      if (m) {
        if (!confirm('¿Liberar esta mesa?')) return;
        try { await sapi('/api/admin/mesas/' + m.dataset.mesa + '/liberar', { method: 'PUT', body: {} }); await cargar(); } catch (err) { toast(err.message, 'err'); }
        return;
      }
      const b = e.target.closest('button[data-acc]');
      if (!b) return;
      const id = b.dataset.id;
      try {
        if (b.dataset.acc === 'derivar') {
          const sel = $(`select[data-sel="${id}"]`);
          if (!sel.value) { toast('Elige a qué mesero derivarla', 'err'); return; }
          await sapi(`/api/admin/llamados/${id}/derivar`, { method: 'PUT', body: { idMesero: Number(sel.value) } });
          toast('Llamada derivada al mesero');
        } else if (b.dataset.acc === 'estado') {
          if (b.dataset.est === 'CANCELADO' && !confirm('¿Cancelar este pedido?')) return;
          await sapi(`/api/admin/pedidos/${id}/estado`, { method: 'PUT', body: { estado: b.dataset.est } });
        } else if (b.dataset.acc === 'cobrar') {
          await sapi(`/api/admin/pedidos/${id}/cobrar`, { method: 'PUT', body: {} });
          toast('Pedido cobrado');
        }
        await cargar();
      } catch (err) { toast(err.message, 'err'); }
    });
    recargar = () => cargar().catch(() => {});
    await cargar();
  },

  async 'menu.html'() {
    const main = $('main');
    main.innerHTML = `<h2 class="t">Menú y stock</h2>
      <form class="f box" id="fp"><h3 id="tituloForm">Nuevo producto</h3>
        <div class="two"><label for="n">Nombre</label><input id="n" type="text" maxlength="100"><label for="c">Categoría</label><select id="c"><option>Helados</option><option>Pasteles</option><option>Comidas</option></select></div>
        <div class="two"><label for="p">Precio (Bs)</label><input id="p" type="number" min="0" step="0.5"><label for="s">Stock</label><input id="s" type="number" min="0" step="1"></div>
        <label for="d">Descripción</label><input id="d" type="text" maxlength="300">
        <p class="acc" style="margin-top:12px"><button class="btn ve" type="submit" id="guardar">Guardar</button><button class="btn cl" type="button" id="cancelar" hidden>Cancelar edición</button></p></form>
      <div class="box sc"><table><thead><tr><th>Producto</th><th>Cat.</th><th>Precio</th><th>Stock</th><th>Visible</th><th></th></tr></thead><tbody id="filas"></tbody></table></div>`;
    const EMO = { h1: '🍫', h2: '🍨', h3: '🥤', h4: '🍓', p1: '🎂', p2: '🍰', p3: '🧁', p4: '🥐', c1: '🍳', c2: '🍟', c3: '🍲', c4: '🍔', c5: '🍟', c6: '🍕' };
    let lista = [], editando = null;
    const form = $('#fp');

    function limpiar() { editando = null; form.reset(); $('#tituloForm').textContent = 'Nuevo producto'; $('#guardar').textContent = 'Guardar'; $('#cancelar').hidden = true; }
    async function cargar() {
      lista = await sapi('/api/admin/productos');
      $('#filas').innerHTML = lista.map(p => `<tr><td>${EMO[p.imagen] || '🍽️'} <b>${esc(p.nombre)}</b></td><td>${esc(p.categoria)}</td><td>${bs(p.precio)}</td>` +
        `<td>${p.stock <= 5 ? `<span class="tag ro">${p.stock}</span>` : p.stock}</td><td><span class="tag ${p.activo ? 've' : 'gr'}">${p.activo ? 'Sí' : 'No'}</span></td>` +
        `<td class="acc"><button class="btn sm cl" data-acc="editar" data-id="${p.id}">Editar</button><button class="btn sm" data-acc="visible" data-id="${p.id}">${p.activo ? 'Ocultar' : 'Mostrar'}</button></td></tr>`).join('');
    }
    form.addEventListener('submit', async e => {
      e.preventDefault();
      const cuerpo = { nombre: $('#n').value, categoria: $('#c').value, precio: $('#p').value === '' ? null : Number($('#p').value), stock: $('#s').value === '' ? null : Number($('#s').value), descripcion: $('#d').value };
      try {
        if (editando) await sapi('/api/admin/productos/' + editando, { method: 'PUT', body: cuerpo });
        else await sapi('/api/admin/productos', { body: cuerpo });
        toast(editando ? 'Producto actualizado' : 'Producto creado');
        limpiar(); await cargar();
      } catch (err) { errorEn(form, err.message); }
    });
    $('#cancelar').addEventListener('click', limpiar);
    $('#filas').addEventListener('click', async e => {
      const b = e.target.closest('button[data-acc]'); if (!b) return;
      const p = lista.find(x => String(x.id) === b.dataset.id);
      if (b.dataset.acc === 'editar') {
        editando = p.id; $('#n').value = p.nombre; $('#c').value = p.categoria[0].toUpperCase() + p.categoria.slice(1);
        $('#p').value = p.precio; $('#s').value = p.stock; $('#d').value = p.descripcion || '';
        $('#tituloForm').textContent = 'Editar: ' + p.nombre; $('#guardar').textContent = 'Actualizar'; $('#cancelar').hidden = false;
        form.scrollIntoView({ behavior: 'smooth' });
      } else {
        try { await sapi(`/api/admin/productos/${p.id}/visible`, { method: 'PUT', body: { activo: !p.activo } }); await cargar(); } catch (err) { toast(err.message, 'err'); }
      }
    });
    await cargar();
  },

  async 'usuarios.html'() {
    const main = $('main');
    main.innerHTML = `<h2 class="t">Usuarios del personal</h2>
      <form class="f box" id="fu"><h3>Nuevo usuario</h3>
        <div class="two"><label for="u">Usuario</label><input id="u" type="text" maxlength="50" autocomplete="off"><label for="p">Contraseña</label><input id="p" type="password" autocomplete="new-password"></div>
        <div class="two"><label for="n">Nombre completo</label><input id="n" type="text" maxlength="150"><label for="c">Cargo</label><select id="c"><option>Mesero</option><option>Administrador</option></select></div>
        <button class="btn ve" style="margin-top:12px" type="submit">Crear usuario</button></form>
      <div class="box"><div class="sc"><table><thead><tr><th>Usuario</th><th>Nombre</th><th>Cargo</th></tr></thead><tbody id="filas"></tbody></table></div></div>`;
    async function cargar() {
      const us = await sapi('/api/admin/usuarios');
      $('#filas').innerHTML = us.length ? us.map(u => `<tr><td>${esc(u.usuario)}</td><td>${esc(u.nombre)}</td><td>${esc(u.cargo)}</td></tr>`).join('') : '<tr><td colspan="3">Aún no hay usuarios.</td></tr>';
    }
    $('#fu').addEventListener('submit', async e => {
      e.preventDefault();
      try {
        await sapi('/api/admin/usuarios', { body: { usuario: $('#u').value, password: $('#p').value, nombre: $('#n').value, cargo: $('#c').value } });
        toast('Usuario creado'); e.target.reset(); await cargar();
      } catch (err) { errorEn(e.target, err.message); }
    });
    await cargar();
  },

  async 'reportes.html'() {
    const main = $('main');
    const r = await sapi('/api/admin/reportes');
    const max = Math.max(1, ...r.porDia.map(d => Number(d.ventas)));
    const ticket = r.pedidosSemana ? Number(r.ventasSemana) / r.pedidosSemana : 0;
    main.innerHTML = `<h2 class="t">Reportes</h2>
      <div class="kpis"><div class="kpi">Ventas de la semana<b>${bs(r.ventasSemana)}</b></div><div class="kpi">Pedidos de la semana<b>${r.pedidosSemana}</b></div><div class="kpi">Ticket promedio<b>${bs(ticket)}</b></div></div>
      <div class="box"><h3>Ventas por día (últimos 7 días)</h3><div class="bars">${r.porDia.map(d => `<div style="height:${Math.max(3, Math.round(Number(d.ventas) / max * 100))}%" title="${bs(d.ventas)}">${esc(d.etiqueta)}</div>`).join('')}</div></div>
      <div class="cols"><div class="box"><h3>Más vendidos</h3>${r.masVendidos.length ? r.masVendidos.map(p => `<div class="ln"><span>${esc(p.nombre)}</span><b>${p.unidades} u. · ${bs(p.ventas)}</b></div>`).join('') : '<p class="sub">Sin datos todavía.</p>'}</div>
      <div class="box"><h3>Ventas por tipo</h3>${r.porTipo.length ? r.porTipo.map(t => `<div class="ln"><span>${esc(t.tipo)} (${t.pedidos})</span><b>${bs(t.ventas)}</b></div>`).join('') : '<p class="sub">Sin datos todavía.</p>'}</div></div>`;
  }
};

/* ===================================================== MESERO */
const MESERO = {

  async 'index.html'() {
    const main = $('main');
    main.innerHTML = `<h2 class="t">Avisos del administrador</h2>
      <div class="box"><h3>🔔 Mesas que te llaman</h3><div id="llamados"></div></div>
      <div class="box"><h3>🍽️ Pedidos listos para entregar</h3><div id="listos"></div></div>`;
    let vistos = null;

    async function cargar() {
      const d = await sapi('/api/mesero/panel');
      $('#llamados').innerHTML = d.llamados.length ? d.llamados.map(l =>
        `<div class="alert"><span><b>Mesa ${l.mesa}</b> · ${esc(l.motivo)}${l.descripcion ? ' — ' + esc(l.descripcion) : ''} <small>${fecha(l.fecha)}</small></span>` +
        `<button class="btn sm ve" data-acc="atender" data-id="${l.id}">Ya la atendí</button></div>`).join('') : '<p class="sub">Sin llamadas por ahora.</p>';
      $('#listos').innerHTML = d.listos.length ? d.listos.map(p =>
        `<div class="alert"><span><b>Pedido #${p.id}</b> · ${esc(p.origen)} — ${p.items.map(i => i.cantidad + '× ' + esc(i.nombre)).join(', ')}</span>` +
        `<button class="btn sm ve" data-acc="entregar" data-id="${p.id}">Entregado</button></div>`).join('') : '<p class="sub">Ningún pedido listo.</p>';
      const ids = new Set(d.listos.map(p => p.id));
      if (vistos) { d.listos.filter(p => !vistos.has(p.id)).forEach(p => { toast('Pedido #' + p.id + ' listo para entregar (' + p.origen + ')'); sonar(); }); }
      vistos = ids;
    }
    main.addEventListener('click', async e => {
      const b = e.target.closest('button[data-acc]'); if (!b) return;
      try {
        if (b.dataset.acc === 'atender') await sapi(`/api/mesero/llamados/${b.dataset.id}/atender`, { method: 'PUT', body: {} });
        else await sapi(`/api/mesero/pedidos/${b.dataset.id}/entregar`, { method: 'PUT', body: {} });
        await cargar();
      } catch (err) { toast(err.message, 'err'); await cargar().catch(() => {}); }
    });
    recargar = () => cargar().catch(() => {});
    await cargar();
  },

  async 'mesas.html'() {
    async function cargar() {
      const mesas = await sapi('/api/mesas');
      $('.mesas').innerHTML = mesas.map(m => `<div class="mesa${m.estado === 'OCUPADA' ? ' oc' : ''}">${m.numero}<small>${m.estado === 'OCUPADA' ? 'Ocupada' : 'Libre'}</small></div>`).join('');
    }
    recargar = () => cargar().catch(() => {});
    await cargar();
  }
};

/* ===================================================== arranque */
(async function () {
  if (PAGINA === 'login.html') { loginPage(); return; }
  let yo;
  try { yo = await api('/api/staff/yo'); } catch (e) { yo = { logueado: false }; }
  if (!yo.logueado || yo.rol !== ROL) { location.href = 'login.html'; return; }

  $$('a[href="login.html"]').forEach(a => a.addEventListener('click', async e => {
    e.preventDefault();
    try { await api('/api/staff/salir', { body: {} }); } catch (err) { /* de todos modos salimos */ }
    location.href = 'login.html';
  }));

  const f = (ROL === 'ADMIN' ? ADMIN : MESERO)[PAGINA];
  if (f) { try { await f(); } catch (e) { toast(e.message, 'err'); } }
  if (ROL === 'ADMIN') actualizarCampana();
  conectarEnVivo();
})();
