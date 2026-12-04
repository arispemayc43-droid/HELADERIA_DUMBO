package com.dumbo.patrones.decorator;

import java.math.BigDecimal;

public enum Topping {
    MANI("maní", "2"), GALLETA("galleta", "2"), FRUTAS("frutas", "3"),
    SALSA_CACAO("salsa de cacao", "2"), GRAGEAS("grageas", "1"), CREMA("crema", "2");

    private final String nombre;
    private final BigDecimal precio;

    Topping(String nombre, String precio) {
        this.nombre = nombre;
        this.precio = new BigDecimal(precio);
    }

    public String nombre() { return nombre; }
    public BigDecimal precio() { return precio; }
}
