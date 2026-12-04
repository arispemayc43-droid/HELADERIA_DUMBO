package com.dumbo.service;

import com.dumbo.model.*;
import com.dumbo.patrones.decorator.Copa;
import com.dumbo.patrones.observer.Aviso;
import com.dumbo.patrones.observer.CentralAvisos;
import com.dumbo.patrones.observer.TipoAviso;
import com.dumbo.patrones.state.NombreEstado;
import com.dumbo.patrones.strategy.CalculadoraTotal;
import com.dumbo.patrones.strategy.EstrategiaEnvio;
import com.dumbo.repo.*;
import com.dumbo.service.Vistas.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Pedidos: usa Strategy (envío), Decorator (copa armada), State (estados) y Observer (avisos).
 */
@Service
public class PedidoServicio {

    private static final Set<String> TIPOS = Set.of("MESA", "DELIVERY", "RECOJO");
    private static final Set<String> PAGOS = Set.of("EFECTIVO", "QR", "TARJETA");
    private static final String PRODUCTO_COPA = "Copa Dumbo";

    public record CopaReq(String tamano, List<String> sabores, List<String> toppings) {}
    public record ItemReq(Integer idProducto, Integer cantidad, CopaReq copa) {}
    public record PedidoReq(String tipo, List<ItemReq> items, String nota, String nombreContacto,
                            String telefono, String direccion, String metodoPago) {}
    public record Cotizacion(BigDecimal subtotal, BigDecimal envio, BigDecimal total) {}

    private record Linea(Producto producto, int cantidad, BigDecimal subtotal, String copa) {}

    private final PedidoRepo pedidos;
    private final ProductoRepo productos;
    private final MesaRepo mesas;
    private final ClienteRepo clientes;
    private final MeseroRepo meseros;
    private final CentralAvisos central;
    private final CopaServicio copas;
    private final LlamadoServicio llamados;

    public PedidoServicio(PedidoRepo pedidos, ProductoRepo productos, MesaRepo mesas, ClienteRepo clientes,
                          MeseroRepo meseros, CentralAvisos central, CopaServicio copas, LlamadoServicio llamados) {
        this.pedidos = pedidos;
        this.productos = productos;
        this.mesas = mesas;
        this.clientes = clientes;
        this.meseros = meseros;
        this.central = central;
        this.copas = copas;
        this.llamados = llamados;
    }

    // ---------------------------------------------------------------- cliente

    @Transactional(readOnly = true)
    public Cotizacion cotizar(String tipo, List<ItemReq> items) {
        String t = tipoValido(tipo);
        BigDecimal subtotal = suma(lineas(items, false));
        BigDecimal total = new CalculadoraTotal(EstrategiaEnvio.para(t)).total(subtotal);
        return new Cotizacion(subtotal, total.subtract(subtotal), total);
    }

    @Transactional
    public PedidoV crear(Integer idCliente, Integer idMesa, PedidoReq r) {
        String tipo = tipoValido(r.tipo());
        Cliente cliente = clientes.findById(idCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar"));

        Pedido p = new Pedido();
        p.setCliente(cliente);
        p.setTipo(tipo);
        p.setEstado(NombreEstado.RECIBIDO.name());
        p.setFecha(LocalDateTime.now());
        p.setPagado(false);

        if ("MESA".equals(tipo)) {
            if (idMesa == null) throw new IllegalArgumentException("Primero elige tu mesa");
            Mesa mesa = mesas.findById(idMesa).orElseThrow(() -> new IllegalArgumentException("La mesa no existe"));
            p.setMesa(mesa);
            mesa.setEstado("OCUPADA");
        } else {
            String metodo = r.metodoPago() == null ? "" : r.metodoPago().trim().toUpperCase();
            if (!PAGOS.contains(metodo)) throw new IllegalArgumentException("Elige cómo vas a pagar");
            p.setMetodoPago(metodo);
        }
        if ("DELIVERY".equals(tipo) && (r.direccion() == null || r.direccion().isBlank())) {
            throw new IllegalArgumentException("Escribe la dirección de entrega");
        }
        p.setDireccion(r.direccion() == null || r.direccion().isBlank() ? null : recortar(r.direccion().trim(), 200));
        p.setNombreContacto(recortar(vacio(r.nombreContacto())
                ? Vistas.nombre(cliente.getNombre(), cliente.getApellidos()) : r.nombreContacto().trim(), 100));
        p.setTelefono(vacio(r.telefono()) ? cliente.getTelefono() : recortar(r.telefono().trim(), 20));

        List<Linea> lineas = lineas(r.items(), true);
        BigDecimal subtotal = suma(lineas);
        p.setTotal(new CalculadoraTotal(EstrategiaEnvio.para(tipo)).total(subtotal).setScale(2, RoundingMode.HALF_UP));

        StringBuilder nota = new StringBuilder(vacio(r.nota()) ? "" : r.nota().trim());
        for (Linea l : lineas) {
            if (l.copa() != null) nota.append(nota.length() > 0 ? " · " : "").append(l.copa());
            DetallePedido d = new DetallePedido();
            d.setPedido(p);
            d.setProducto(l.producto());
            d.setCantidad(l.cantidad());
            d.setSubtotal(l.subtotal());
            p.getDetalles().add(d);
        }
        p.setNota(nota.length() == 0 ? null : recortar(nota.toString(), 200));

        pedidos.save(p);
        central.publicar(new Aviso(TipoAviso.PEDIDO,
                "Nuevo pedido #" + p.getIdPedido() + " (" + Vistas.pedido(p).origen() + ") · Bs " + p.getTotal()));
        return Vistas.pedido(p);
    }

    @Transactional(readOnly = true)
    public List<PedidoV> deCliente(Integer idCliente) {
        return pedidos.findByClienteIdClienteOrderByFechaDescIdPedidoDesc(idCliente).stream().map(Vistas::pedido).toList();
    }

    @Transactional(readOnly = true)
    public PedidoV delCliente(Integer idPedido, Integer idCliente) {
        Pedido p = pedidos.findById(idPedido).orElse(null);
        if (p == null || !p.getCliente().getIdCliente().equals(idCliente)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos ese pedido en tu cuenta");
        }
        return Vistas.pedido(p);
    }

    /** Consumo todavía sin pagar de la mesa del cliente (pantalla «Pagar»). */
    @Transactional(readOnly = true)
    public CuentaV cuenta(Integer idMesa) {
        Mesa mesa = mesaDe(idMesa);
        Map<String, ItemV> acum = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Pedido p : pedidos.findByMesaIdMesaAndPagadoFalseAndEstadoNot(idMesa, "CANCELADO")) {
            total = total.add(p.getTotal());
            for (DetallePedido d : p.getDetalles()) {
                acum.merge(d.getProducto().getNombre(), new ItemV(d.getProducto().getNombre(), d.getCantidad(), d.getSubtotal()),
                        (a, b) -> new ItemV(a.nombre(), a.cantidad() + b.cantidad(), a.subtotal().add(b.subtotal())));
            }
        }
        return new CuentaV(mesa.getNumero(), new ArrayList<>(acum.values()), total);
    }

    /** «Avisar a caja para pagar»: guarda el método y llama al administrador. */
    @Transactional
    public void pedirCuenta(Integer idMesa, Integer idCliente, String metodo, int dividir) {
        Mesa mesa = mesaDe(idMesa);
        String m = metodo == null ? "" : metodo.trim().toUpperCase();
        if (!PAGOS.contains(m)) throw new IllegalArgumentException("Elige cómo vas a pagar");
        List<Pedido> pendientes = pedidos.findByMesaIdMesaAndPagadoFalseAndEstadoNot(idMesa, "CANCELADO");
        if (pendientes.isEmpty()) throw new IllegalStateException("No hay consumo por pagar en esta mesa");
        BigDecimal total = BigDecimal.ZERO;
        for (Pedido p : pendientes) {
            p.setMetodoPago(m);
            total = total.add(p.getTotal());
        }
        String detalle = "Pago con " + m + " · Total Bs " + total.setScale(2, RoundingMode.HALF_UP)
                + (dividir > 1 ? " · dividir entre " + dividir : "");
        llamados.crear(mesa.getIdMesa(), idCliente, "Pedir la cuenta", detalle);
    }

    // ------------------------------------------------------- administrador / mesero

    @Transactional(readOnly = true)
    public List<PedidoV> delDia() {
        return pedidos.delDiaOActivos(LocalDate.now().atStartOfDay()).stream().map(Vistas::pedido).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoV> listosParaEntregar() {
        return pedidos.findByTipoAndEstadoOrderByFechaAsc("MESA", NombreEstado.LISTO.name()).stream()
                .map(Vistas::pedido).toList();
    }

    /** Aplica la transición con el patrón State; las inválidas lanzan IllegalStateException. */
    @Transactional
    public PedidoV cambiarEstado(Integer idPedido, String destino, Integer idMesero) {
        Pedido p = buscar(idPedido);
        NombreEstado nuevo;
        try {
            nuevo = NombreEstado.valueOf(destino == null ? "" : destino.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado no válido");
        }
        com.dumbo.patrones.state.Pedido maquina = com.dumbo.patrones.state.Pedido
                .restaurar(p.getIdPedido(), central, NombreEstado.valueOf(p.getEstado()));
        maquina.cambiarA(nuevo);
        p.setEstado(maquina.estado().name());

        if (nuevo == NombreEstado.CANCELADO) devolverStock(p);
        if (idMesero != null) p.setMesero(meseros.findById(idMesero).orElse(null));
        liberarMesaSiCorresponde(p.getMesa());
        return Vistas.pedido(p);
    }

    /** Caja cobra el pedido. Suma 1 punto de fidelidad al cliente. */
    @Transactional
    public PedidoV cobrar(Integer idPedido) {
        Pedido p = buscar(idPedido);
        if ("CANCELADO".equals(p.getEstado())) throw new IllegalStateException("Un pedido cancelado no se cobra");
        if (!p.isPagado()) {
            p.setPagado(true);
            if (p.getMetodoPago() == null) p.setMetodoPago("EFECTIVO");
            Cliente c = p.getCliente();
            c.setPuntos((c.getPuntos() == null ? 0 : c.getPuntos()) + 1);
            liberarMesaSiCorresponde(p.getMesa());
        }
        return Vistas.pedido(p);
    }

    @Transactional
    public void liberarMesa(Integer idMesa) {
        mesaDe(idMesa).setEstado("LIBRE");
    }

    // ---------------------------------------------------------------- internos

    private List<Linea> lineas(List<ItemReq> items, boolean descontarStock) {
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("Tu pedido está vacío");
        List<Linea> out = new ArrayList<>();
        for (ItemReq it : items) {
            int cant = it.cantidad() == null ? 1 : it.cantidad();
            if (cant < 1 || cant > 50) throw new IllegalArgumentException("Cantidad no válida");
            Producto prod;
            BigDecimal precio;
            String descCopa = null;
            if (it.copa() != null) {
                Copa copa = copas.armar(it.copa().tamano(), it.copa().sabores(), it.copa().toppings());
                prod = productos.findFirstByNombreAndActivoTrue(PRODUCTO_COPA)
                        .orElseThrow(() -> new IllegalStateException("La Copa Dumbo no está disponible"));
                precio = copa.precio();
                descCopa = copa.descripcion();
            } else {
                if (it.idProducto() == null) throw new IllegalArgumentException("Producto no válido");
                prod = descontarStock ? productos.bloquear(it.idProducto()).orElse(null) : productos.findById(it.idProducto()).orElse(null);
                if (prod == null) throw new IllegalArgumentException("Un producto del pedido ya no existe");
                if (!prod.isActivo()) throw new IllegalStateException(prod.getNombre() + " ya no está disponible");
                precio = prod.getPrecio();
            }
            if (descontarStock) {
                if (it.copa() != null) prod = productos.bloquear(prod.getIdProducto()).orElse(prod);
                if (prod.getStock() < cant) throw new IllegalStateException("No hay stock suficiente de " + prod.getNombre());
                prod.setStock(prod.getStock() - cant);
            }
            out.add(new Linea(prod, cant, precio.multiply(BigDecimal.valueOf(cant)).setScale(2, RoundingMode.HALF_UP), descCopa));
        }
        return out;
    }

    private static BigDecimal suma(List<Linea> lineas) {
        return lineas.stream().map(Linea::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void devolverStock(Pedido p) {
        for (DetallePedido d : p.getDetalles()) {
            Producto prod = d.getProducto();
            prod.setStock(prod.getStock() + d.getCantidad());
        }
    }

    private void liberarMesaSiCorresponde(Mesa mesa) {
        if (mesa != null && pedidos.abiertosEnMesa(mesa.getIdMesa()) == 0) mesa.setEstado("LIBRE");
    }

    private Pedido buscar(Integer id) {
        return pedidos.findById(id).orElseThrow(() -> new IllegalArgumentException("El pedido no existe"));
    }

    private Mesa mesaDe(Integer idMesa) {
        if (idMesa == null) throw new IllegalArgumentException("Primero elige tu mesa");
        return mesas.findById(idMesa).orElseThrow(() -> new IllegalArgumentException("La mesa no existe"));
    }

    private static String tipoValido(String tipo) {
        String t = tipo == null ? "" : tipo.trim().toUpperCase();
        if (!TIPOS.contains(t)) throw new IllegalArgumentException("Tipo de pedido no válido");
        return t;
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String recortar(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
