package com.dumbo.patrones.decorator;

import java.math.BigDecimal;

/** Precios referenciales; el administrador los podrá cambiar luego desde la base de datos. */
public enum TamanoCopa {
    CHICA("chica", "12"), MEDIANA("mediana", "18"), GRANDE("grande", "25");

    private final String nombre;
    private final BigDecimal precio;

    TamanoCopa(String nombre, String precio) {
        this.nombre = nombre;
        this.precio = new BigDecimal(precio);
    }

    public String nombre() { return nombre; }
    public BigDecimal precio() { return precio; }
}
