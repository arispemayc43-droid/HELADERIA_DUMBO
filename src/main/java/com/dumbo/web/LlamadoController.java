package com.dumbo.web;

import com.dumbo.service.LlamadoServicio;
import com.dumbo.service.Vistas.LlamadoV;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

/** El cliente llama al mesero desde su mesa (no necesita sesión). Llega primero al administrador. */
@RestController
@RequestMapping("/api/llamados")
public class LlamadoController {

    public record LlamadoReq(String motivo, String descripcion) {}

    private final LlamadoServicio llamados;

    public LlamadoController(LlamadoServicio llamados) {
        this.llamados = llamados;
    }

    @PostMapping
    public LlamadoV crear(@RequestBody LlamadoReq r, HttpSession s) {
        return llamados.crear(Sesion.mesa(s), Sesion.clienteOpcional(s), r.motivo(), r.descripcion());
    }
}
