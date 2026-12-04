package com.dumbo.web;

import com.dumbo.repo.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EstadoBdController {

    private final ProductoRepo productos;
    private final MesaRepo mesas;
    private final MeseroRepo meseros;
    private final AdministradorRepo administradores;

    public EstadoBdController(ProductoRepo productos, MesaRepo mesas, MeseroRepo meseros, AdministradorRepo administradores) {
        this.productos = productos;
        this.mesas = mesas;
        this.meseros = meseros;
        this.administradores = administradores;
    }

    @GetMapping("/estado-bd")
    public Map<String, Object> estado() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("estado", "ok");
        r.put("productos", productos.count());
        r.put("mesas", mesas.count());
        r.put("meseros", meseros.count());
        r.put("administradores", administradores.count());
        return r;
    }
}
