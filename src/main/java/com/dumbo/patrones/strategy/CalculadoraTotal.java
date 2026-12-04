package com.dumbo.patrones.strategy;

import java.math.BigDecimal;

/** Contexto del Strategy: calcula el total sin saber qué regla de envío se aplica. */
public class CalculadoraTotal {

    private final EstrategiaEnvio envio;

    public CalculadoraTotal(EstrategiaEnvio envio) {
        this.envio = envio;
    }

    public BigDecimal total(BigDecimal subtotal) {
        return subtotal.add(envio.costo(subtotal));
    }
}
