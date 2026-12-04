package com.dumbo.web;

import com.dumbo.model.Mesa;
import com.dumbo.repo.MesaRepo;
import com.dumbo.repo.ProductoRepo;
import com.dumbo.service.CopaServicio;
import com.dumbo.service.Vistas;
import com.dumbo.service.Vistas.ProductoV;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Información pública: menú, mesas, armado de copa. */
@RestController
@RequestMapping("/api")
public class CatalogoController {

    public record MesaV(Integer id, Integer numero, String estado, Integer capacidad) {}
    public record ElegirMesaReq(Integer numero, String codigo) {}
    public record CopaCotizarReq(String tamano, List<String> sabores, List<String> toppings) {}

    private final ProductoRepo productos;
    private final MesaRepo mesas;
    private final CopaServicio copas;

    public CatalogoController(ProductoRepo productos, MesaRepo mesas, CopaServicio copas) {
        this.productos = productos;
        this.mesas = mesas;
        this.copas = copas;
    }

    @GetMapping("/productos")
    public List<ProductoV> productos() {
        return productos.findByActivoTrueOrderByIdProductoAsc().stream().map(Vistas::producto).toList();
    }

    /** Nunca se envía el código de la mesa. */
    @GetMapping("/mesas")
    public List<MesaV> mesas() {
        return mesas.findAllByOrderByNumeroAsc().stream()
                .map(m -> new MesaV(m.getIdMesa(), m.getNumero(), m.getEstado(), m.getCapacidad())).toList();
    }

    /** El cliente demuestra que está sentado ahí escribiendo el código impreso en la mesa. */
    @PostMapping("/mesa/elegir")
    public Map<String, Object> elegirMesa(@RequestBody ElegirMesaReq r, HttpSession s) {
        Mesa m = r.numero() == null ? null : mesas.findByNumero(r.numero()).orElse(null);
        if (m == null) throw new IllegalArgumentException("Elige una mesa");
        if (r.codigo() == null || !m.getCodigo().equalsIgnoreCase(r.codigo().trim())) {
            throw new IllegalArgumentException("El código no corresponde a esa mesa");
        }
        s.setAttribute(Sesion.MESA, m.getIdMesa());
        return Map.of("mesa", m.getNumero());
    }

    @GetMapping("/copa/opciones")
    public Map<String, Object> opciones() {
        return copas.opciones();
    }

    @PostMapping("/copa/cotizar")
    public Map<String, Object> cotizar(@RequestBody CopaCotizarReq r) {
        var copa = copas.armar(r.tamano(), r.sabores(), r.toppings());
        BigDecimal precio = copa.precio();
        return Map.of("descripcion", copa.descripcion(), "precio", precio);
    }
}
