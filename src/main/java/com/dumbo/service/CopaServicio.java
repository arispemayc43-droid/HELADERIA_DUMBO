package com.dumbo.service;

import com.dumbo.patrones.decorator.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/** Arma la copa del cliente con el patrón Decorator: base (tamaño) + sabores + toppings. */
@Service
public class CopaServicio {

    public static final List<String> SABORES = List.of("Chocolate", "Vainilla", "Frutilla", "Canela", "Lúcuma", "Menta");

    public record Opcion(String id, String nombre, BigDecimal precio) {}

    public Copa armar(String tamano, List<String> sabores, List<String> toppings) {
        TamanoCopa t;
        try {
            t = TamanoCopa.valueOf(tamano == null ? "" : tamano.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Elige el tamaño de tu copa");
        }
        Set<String> elegidos = new LinkedHashSet<>(sabores == null ? List.of() : sabores);
        if (elegidos.isEmpty()) throw new IllegalArgumentException("Elige al menos un sabor");
        if (elegidos.size() > 3) throw new IllegalArgumentException("Puedes elegir hasta 3 sabores");

        Copa copa = new CopaBase(t);
        for (String s : elegidos) {
            if (!SABORES.contains(s)) throw new IllegalArgumentException("Sabor no disponible: " + s);
            copa = new ConSabor(copa, s);
        }
        for (String nombre : new LinkedHashSet<>(toppings == null ? List.<String>of() : toppings)) {
            try {
                copa = new ConTopping(copa, Topping.valueOf(nombre));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Topping no disponible: " + nombre);
            }
        }
        return copa;
    }

    public Map<String, Object> opciones() {
        List<Opcion> tamanos = Arrays.stream(TamanoCopa.values())
                .map(t -> new Opcion(t.name(), t.nombre(), t.precio())).toList();
        List<Opcion> toppings = Arrays.stream(Topping.values())
                .map(t -> new Opcion(t.name(), t.nombre(), t.precio())).toList();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("tamanos", tamanos);
        r.put("sabores", SABORES);
        r.put("toppings", toppings);
        return r;
    }
}
