package com.dumbo.patrones.decorator;

import java.math.BigDecimal;

public class CopaBase implements Copa {

    private final TamanoCopa tamano;

    public CopaBase(TamanoCopa tamano) {
        this.tamano = tamano;
    }

    @Override public BigDecimal precio() { return tamano.precio(); }
    @Override public String descripcion() { return "Copa " + tamano.nombre(); }
}
