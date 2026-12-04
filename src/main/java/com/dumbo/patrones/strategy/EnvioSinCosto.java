package com.dumbo.patrones.strategy;

import java.math.BigDecimal;

/** Pedidos en mesa y recojo en tienda no tienen costo de envío. */
public class EnvioSinCosto implements EstrategiaEnvio {

    @Override
    public BigDecimal costo(BigDecimal subtotal) {
        return BigDecimal.ZERO;
    }
}
