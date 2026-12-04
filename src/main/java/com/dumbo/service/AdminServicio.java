package com.dumbo.service;

import com.dumbo.model.*;
import com.dumbo.repo.*;
import com.dumbo.service.Vistas.ProductoV;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;

/** Operaciones del panel de administración: resumen, menú y stock, usuarios y reportes. */
@Service
public class AdminServicio {

    private static final Set<String> CATEGORIAS = Set.of("helados", "pasteles", "comidas");

    public record ProductoReq(String nombre, String categoria, BigDecimal precio, Integer stock, String descripcion) {}
    public record UsuarioReq(String usuario, String password, String nombre, String cargo) {}
    public record UsuarioV(String rol, Integer id, String usuario, String nombre, String cargo) {}
    public record MeseroV(Integer id, String nombre) {}

    private final PedidoRepo pedidos;
    private final LlamadoMeseroRepo llamados;
    private final MesaRepo mesas;
    private final ProductoRepo productos;
    private final MeseroRepo meseros;
    private final AdministradorRepo admins;
    private final BCryptPasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    public AdminServicio(PedidoRepo pedidos, LlamadoMeseroRepo llamados, MesaRepo mesas, ProductoRepo productos,
                         MeseroRepo meseros, AdministradorRepo admins, BCryptPasswordEncoder encoder, JdbcTemplate jdbc) {
        this.pedidos = pedidos;
        this.llamados = llamados;
        this.mesas = mesas;
        this.productos = productos;
        this.meseros = meseros;
        this.admins = admins;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ resumen

    @Transactional(readOnly = true)
    public Map<String, Object> resumen() {
        var hoy = LocalDate.now().atStartOfDay();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("pedidosHoy", pedidos.contarDesde(hoy));
        BigDecimal ventas = pedidos.ventasDesde(hoy);
        r.put("ventasHoy", ventas == null ? BigDecimal.ZERO : ventas);
        r.put("llamadasPendientes", llamados.countByEstado("PENDIENTE"));
        r.put("mesasOcupadas", mesas.findAll().stream().filter(m -> "OCUPADA".equals(m.getEstado())).count());
        return r;
    }

    @Transactional(readOnly = true)
    public List<MeseroV> meseros() {
        return meseros.findAllByOrderByNombreAsc().stream()
                .map(m -> new MeseroV(m.getIdMesero(), Vistas.nombre(m.getNombre(), m.getApellidos()))).toList();
    }

    // ------------------------------------------------------------- menú y stock

    @Transactional(readOnly = true)
    public List<ProductoV> productos() {
        return productos.findAllByOrderByIdProductoAsc().stream().map(Vistas::producto).toList();
    }

    @Transactional
    public ProductoV crearProducto(ProductoReq r) {
        Producto p = new Producto();
        p.setActivo(true);
        aplicar(p, r);
        return Vistas.producto(productos.save(p));
    }

    @Transactional
    public ProductoV actualizarProducto(Integer id, ProductoReq r) {
        Producto p = productos.findById(id).orElseThrow(() -> new IllegalArgumentException("El producto no existe"));
        aplicar(p, r);
        return Vistas.producto(p);
    }

    @Transactional
    public ProductoV visibilidad(Integer id, boolean activo) {
        Producto p = productos.findById(id).orElseThrow(() -> new IllegalArgumentException("El producto no existe"));
        p.setActivo(activo);
        return Vistas.producto(p);
    }

    private void aplicar(Producto p, ProductoReq r) {
        if (r.nombre() == null || r.nombre().isBlank()) throw new IllegalArgumentException("Escribe el nombre del producto");
        if (r.nombre().trim().length() > 100) throw new IllegalArgumentException("El nombre es demasiado largo");
        String cat = r.categoria() == null ? "" : r.categoria().trim().toLowerCase();
        if (!CATEGORIAS.contains(cat)) throw new IllegalArgumentException("Elige una categoría válida");
        if (r.precio() == null || r.precio().signum() < 0) throw new IllegalArgumentException("El precio no es válido");
        if (r.stock() == null || r.stock() < 0) throw new IllegalArgumentException("El stock no es válido");
        String desc = r.descripcion() == null ? null : r.descripcion().trim();
        if (desc != null && desc.length() > 300) throw new IllegalArgumentException("La descripción es demasiado larga");
        p.setNombre(r.nombre().trim());
        p.setCategoria(cat);
        p.setPrecio(r.precio().setScale(2, RoundingMode.HALF_UP));
        p.setStock(r.stock());
        p.setDescripcion(desc == null || desc.isEmpty() ? null : desc);
    }

    // ----------------------------------------------------------------- usuarios

    @Transactional(readOnly = true)
    public List<UsuarioV> usuarios() {
        List<UsuarioV> out = new ArrayList<>();
        admins.findAllByOrderByNombreAsc().forEach(a -> out.add(new UsuarioV("ADMIN", a.getIdAdmin(), a.getUsername(),
                Vistas.nombre(a.getNombre(), a.getApellidos()), "Administrador")));
        meseros.findAllByOrderByNombreAsc().forEach(m -> out.add(new UsuarioV("MESERO", m.getIdMesero(), m.getUsername(),
                Vistas.nombre(m.getNombre(), m.getApellidos()), m.getCargo() == null ? "Mesero" : capitalizar(m.getCargo()))));
        return out;
    }

    @Transactional
    public UsuarioV crearUsuario(UsuarioReq r) {
        String usuario = r.usuario() == null ? "" : r.usuario().trim();
        if (usuario.length() < 3 || usuario.length() > 50 || usuario.contains(" ")) {
            throw new IllegalArgumentException("El usuario debe tener entre 3 y 50 caracteres, sin espacios");
        }
        if (r.password() == null || r.password().length() < 6) throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres");
        if (r.nombre() == null || r.nombre().isBlank()) throw new IllegalArgumentException("Escribe el nombre");
        if (admins.findByUsername(usuario).isPresent() || meseros.findByUsername(usuario).isPresent()) {
            throw new IllegalStateException("Ese usuario ya existe");
        }
        String[] partes = r.nombre().trim().split("\\s+", 2);
        String nombre = partes[0];
        String apellidos = partes.length > 1 ? partes[1] : "-";
        String hash = encoder.encode(r.password());

        if ("administrador".equalsIgnoreCase(r.cargo())) {
            Administrador a = new Administrador();
            a.setNombre(nombre); a.setApellidos(apellidos); a.setUsername(usuario); a.setPassword(hash);
            admins.save(a);
            return new UsuarioV("ADMIN", a.getIdAdmin(), usuario, Vistas.nombre(nombre, apellidos), "Administrador");
        }
        Mesero m = new Mesero();
        m.setNombre(nombre); m.setApellidos(apellidos); m.setUsername(usuario); m.setPassword(hash); m.setCargo("MESERO");
        meseros.save(m);
        return new UsuarioV("MESERO", m.getIdMesero(), usuario, Vistas.nombre(nombre, apellidos), "Mesero");
    }

    private static String capitalizar(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    // ----------------------------------------------------------------- reportes

    /** Usa las vistas v_ventas_por_dia y v_productos_mas_vendidos de la base de datos. */
    @Transactional(readOnly = true)
    public Map<String, Object> reportes() {
        LocalDate hoy = LocalDate.now();
        LocalDate desde = hoy.minusDays(6);
        Map<LocalDate, BigDecimal> ventas = new HashMap<>();
        Map<LocalDate, Long> cantidad = new HashMap<>();
        for (Map<String, Object> f : jdbc.queryForList(
                "select dia, pedidos, ventas from v_ventas_por_dia where dia >= ?", Date.valueOf(desde))) {
            LocalDate dia = ((Date) f.get("dia")).toLocalDate();
            ventas.put(dia, (BigDecimal) f.get("ventas"));
            cantidad.put(dia, ((Number) f.get("pedidos")).longValue());
        }
        List<Map<String, Object>> porDia = new ArrayList<>();
        BigDecimal totalSemana = BigDecimal.ZERO;
        long pedidosSemana = 0;
        for (int i = 0; i < 7; i++) {
            LocalDate d = desde.plusDays(i);
            BigDecimal v = ventas.getOrDefault(d, BigDecimal.ZERO);
            totalSemana = totalSemana.add(v);
            pedidosSemana += cantidad.getOrDefault(d, 0L);
            String etiqueta = capitalizar(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es")).replace(".", ""));
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("dia", d.toString());
            fila.put("etiqueta", etiqueta);
            fila.put("ventas", v);
            porDia.add(fila);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ventasSemana", totalSemana);
        r.put("pedidosSemana", pedidosSemana);
        r.put("porDia", porDia);
        r.put("masVendidos", jdbc.queryForList(
                "select nombre, unidades, ventas from v_productos_mas_vendidos order by unidades desc, nombre limit 5"));
        r.put("porTipo", jdbc.queryForList(
                "select tipo, count(*) as pedidos, sum(total) as ventas from pedido where estado <> 'CANCELADO' group by tipo order by ventas desc"));
        return r;
    }
}
