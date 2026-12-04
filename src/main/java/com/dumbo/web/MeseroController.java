package com.dumbo.web;

import com.dumbo.service.LlamadoServicio;
import com.dumbo.service.PedidoServicio;
import com.dumbo.service.Vistas.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/** Panel del mesero (solo rol MESERO): ve lo que el administrador le derivó. */
@RestController
@RequestMapping("/api/mesero")
public class MeseroController {

    private final LlamadoServicio llamados;
    private final PedidoServicio pedidos;

    public MeseroController(LlamadoServicio llamados, PedidoServicio pedidos) {
        this.llamados = llamados;
        this.pedidos = pedidos;
    }

    @GetMapping("/panel")
    public Map<String, Object> panel(HttpSession s) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("llamados", llamados.derivadosA(Sesion.staff(s)));
        r.put("listos", pedidos.listosParaEntregar());
        return r;
    }

    @PutMapping("/llamados/{id}/atender")
    public LlamadoV atender(@PathVariable Integer id, HttpSession s) {
        return llamados.atender(id, Sesion.staff(s));
    }

    @PutMapping("/pedidos/{id}/entregar")
    public PedidoV entregar(@PathVariable Integer id, HttpSession s) {
        return pedidos.cambiarEstado(id, "ENTREGADO", Sesion.staff(s));
    }
}
