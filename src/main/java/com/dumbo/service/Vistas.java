package com.dumbo.service;

import com.dumbo.model.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Objetos livianos que viajan al navegador (nunca se envían entidades ni contraseñas). */
public final class Vistas {
    private Vistas() {}

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    public record ProductoV(Integer id, String nombre, String categoria, String descripcion, BigDecimal precio,
                            Integer stock, String imagen, String etiqueta, boolean activo) {}

    public record ItemV(String nombre, int cantidad, BigDecimal subtotal) {}

    public record PedidoV(Integer id, String fecha, String tipo, String origen, String estado, BigDecimal total,
                          boolean pagado, String metodoPago, String nota, Integer mesa, String cliente,
                          String telefono, String direccion, String mesero, List<ItemV> items) {}

    public record LlamadoV(Integer id, String fecha, String motivo, String descripcion, String estado,
                           Integer mesa, String cliente, String mesero, Integer idMesero) {}

    public record CuentaV(Integer mesa, List<ItemV> items, BigDecimal total) {}

    public static ProductoV producto(Producto p) {
        return new ProductoV(p.getIdProducto(), p.getNombre(), p.getCategoria(), p.getDescripcion(), p.getPrecio(),
                p.getStock(), p.getImagen(), p.getEtiqueta(), p.isActivo());
    }

    public static String nombre(String nombre, String apellidos) {
        return ((nombre == null ? "" : nombre) + " " + (apellidos == null ? "" : apellidos)).trim();
    }

    /** Debe llamarse dentro de una transacción (lee los detalles, que son perezosos). */
    public static PedidoV pedido(Pedido p) {
        List<ItemV> items = p.getDetalles().stream()
                .map(d -> new ItemV(d.getProducto().getNombre(), d.getCantidad(), d.getSubtotal())).toList();
        Integer numMesa = p.getMesa() == null ? null : p.getMesa().getNumero();
        String origen = switch (p.getTipo()) {
            case "MESA" -> "Mesa " + numMesa;
            case "DELIVERY" -> "Delivery";
            default -> "Recojo";
        };
        String mesero = p.getMesero() == null ? null : nombre(p.getMesero().getNombre(), p.getMesero().getApellidos());
        return new PedidoV(p.getIdPedido(), p.getFecha().format(FECHA), p.getTipo(), origen, p.getEstado(),
                p.getTotal(), p.isPagado(), p.getMetodoPago(), p.getNota(), numMesa,
                p.getNombreContacto() != null ? p.getNombreContacto() : nombre(p.getCliente().getNombre(), p.getCliente().getApellidos()),
                p.getTelefono(), p.getDireccion(), mesero, items);
    }

    public static LlamadoV llamado(LlamadoMesero l) {
        Mesero m = l.getMesero();
        return new LlamadoV(l.getIdLlamado(), l.getFecha().format(FECHA), l.getMotivo(), l.getDescripcion(),
                l.getEstado(), l.getMesa().getNumero(),
                l.getCliente() == null ? null : nombre(l.getCliente().getNombre(), l.getCliente().getApellidos()),
                m == null ? null : nombre(m.getNombre(), m.getApellidos()),
                m == null ? null : m.getIdMesero());
    }
}
