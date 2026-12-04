package com.dumbo.patrones.decorator;

import java.math.BigDecimal;

/** Componente del Decorator: una copa con precio y descripción. */
public interface Copa {
    BigDecimal precio();
    String descripcion();
}
