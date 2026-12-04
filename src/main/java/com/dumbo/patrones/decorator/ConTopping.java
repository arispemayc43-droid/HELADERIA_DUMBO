package com.dumbo.patrones.decorator;

import java.math.BigDecimal;

public class ConTopping extends CopaDecorator {

    private final Topping topping;

    public ConTopping(Copa copa, Topping topping) {
        super(copa);
        this.topping = topping;
    }

    @Override public BigDecimal precio() { return copa.precio().add(topping.precio()); }
    @Override public String descripcion() { return copa.descripcion() + ", " + topping.nombre(); }
}
