package com.dumbo.patrones.decorator;

import java.math.BigDecimal;

/** Los sabores van incluidos en el precio de la copa. */
public class ConSabor extends CopaDecorator {

    private final String sabor;

    public ConSabor(Copa copa, String sabor) {
        super(copa);
        this.sabor = sabor;
        }


    @Override public BigDecimal precio() { return copa.precio(); }
    @Override public String descripcion() { return copa.descripcion() + ", " + sabor; }
}
