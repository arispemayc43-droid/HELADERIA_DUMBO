package com.dumbo.web;

import com.dumbo.service.*;
import com.dumbo.service.AdminServicio.*;
import com.dumbo.service.Vistas.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Panel del administrador (protegido por SesionInterceptor: solo rol ADMIN). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final PedidoServicio pedidos;
    private final LlamadoServicio llamados;
    private final AdminServicio admin;

    public AdminController(PedidoServicio pedidos, LlamadoServicio llamados, AdminServicio admin) {
        this.pedidos = pedidos;
        this.llamados = llamados;
        this.admin = admin;
    }

    @GetMapping("/resumen")
    public Map<String, Object> resumen() { return admin.resumen(); }

    // pedidos
    @GetMapping("/pedidos")
    public List<PedidoV> pedidos() { return pedidos.delDia(); }

    @PutMapping("/pedidos/{id}/estado")
    public PedidoV estado(@PathVariable Integer id, @RequestBody Map<String, String> b) {
        return pedidos.cambiarEstado(id, b.get("estado"), null);
    }

    @PutMapping("/pedidos/{id}/cobrar")
    public PedidoV cobrar(@PathVariable Integer id) { return pedidos.cobrar(id); }

    @PutMapping("/mesas/{id}/liberar")
    public Map<String, Object> liberar(@PathVariable Integer id) {
        pedidos.liberarMesa(id);
        return Map.of("ok", true);
    }

    // llamadas a mesero
    @GetMapping("/llamados")
    public List<LlamadoV> llamados() { return llamados.abiertos(); }

    @PutMapping("/llamados/{id}/derivar")
    public LlamadoV derivar(@PathVariable Integer id, @RequestBody Map<String, Integer> b, HttpSession s) {
        return llamados.derivar(id, Sesion.staff(s), b.get("idMesero"));
    }

    @GetMapping("/meseros")
    public List<MeseroV> meseros() { return admin.meseros(); }

    // menú y stock
    @GetMapping("/productos")
    public List<ProductoV> productos() { return admin.productos(); }

    @PostMapping("/productos")
    public ProductoV crearProducto(@RequestBody ProductoReq r) { return admin.crearProducto(r); }

    @PutMapping("/productos/{id}")
    public ProductoV actualizarProducto(@PathVariable Integer id, @RequestBody ProductoReq r) {
        return admin.actualizarProducto(id, r);
    }

    @PutMapping("/productos/{id}/visible")
    public ProductoV visible(@PathVariable Integer id, @RequestBody Map<String, Boolean> b) {
        return admin.visibilidad(id, Boolean.TRUE.equals(b.get("activo")));
    }

    // usuarios y reportes
    @GetMapping("/usuarios")
    public List<UsuarioV> usuarios() { return admin.usuarios(); }

    @PostMapping("/usuarios")
    public UsuarioV crearUsuario(@RequestBody UsuarioReq r) { return admin.crearUsuario(r); }

    @GetMapping("/reportes")
    public Map<String, Object> reportes() { return admin.reportes(); }
}
