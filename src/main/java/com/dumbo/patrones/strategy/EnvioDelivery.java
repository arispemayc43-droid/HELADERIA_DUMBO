package com.dumbo.patrones.strategy;

import java.math.BigDecimal;

/** Delivery cuesta Bs 8, gratis desde Bs 60 de productos. */
public class EnvioDelivery implements EstrategiaEnvio {

    public static final BigDecimal COSTO = new BigDecimal("8");
    public static final BigDecimal GRATIS_DESDE = new BigDecimal("60");

    @Override
    public BigDecimal costo(BigDecimal subtotal) {
        return subtotal.compareTo(GRATIS_DESDE) >= 0 ? BigDecimal.ZERO : COSTO;
    }
}
