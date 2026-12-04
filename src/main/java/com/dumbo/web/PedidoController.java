package com.dumbo.web;

import com.dumbo.service.PedidoServicio;
import com.dumbo.service.PedidoServicio.*;
import com.dumbo.service.Vistas.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    public record CotizarReq(String tipo, List<ItemReq> items) {}
    public record PagarReq(String metodo, Integer dividir) {}

    private final PedidoServicio pedidos;

    public PedidoController(PedidoServicio pedidos) {
        this.pedidos = pedidos;
    }

    @PostMapping("/cotizar")
    public Cotizacion cotizar(@RequestBody CotizarReq r) {
        return pedidos.cotizar(r.tipo(), r.items());
    }

    /** Para pedir hay que haber iniciado sesión (pedido.id_cliente es obligatorio). */
    @PostMapping
    public PedidoV crear(@RequestBody PedidoReq r, HttpSession s) {
        return pedidos.crear(Sesion.cliente(s), Sesion.mesa(s), r);
    }

    @GetMapping("/mios")
    public List<PedidoV> mios(HttpSession s) {
        return pedidos.deCliente(Sesion.cliente(s));
    }

    @GetMapping("/{id}")
    public PedidoV uno(@PathVariable Integer id, HttpSession s) {
        return pedidos.delCliente(id, Sesion.cliente(s));
    }

    @GetMapping("/cuenta")
    public CuentaV cuenta(HttpSession s) {
        return pedidos.cuenta(Sesion.mesa(s));
    }

    @PostMapping("/pagar")
    public Map<String, Object> pagar(@RequestBody PagarReq r, HttpSession s) {
        pedidos.pedirCuenta(Sesion.mesa(s), Sesion.clienteOpcional(s), r.metodo(), r.dividir() == null ? 1 : r.dividir());
        return Map.of("ok", true);
    }
}
