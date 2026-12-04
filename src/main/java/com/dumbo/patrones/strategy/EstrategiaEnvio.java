package com.dumbo.patrones.strategy;

import java.math.BigDecimal;

/**
 * PATRÓN STRATEGY: cada tipo de pedido calcula su costo de envío con su propia regla.
 * Si mañana hay una regla nueva (por ejemplo, envío por zona), se agrega una clase nueva
 * sin tocar el resto del código.
 */
public interface EstrategiaEnvio {

    BigDecimal costo(BigDecimal subtotal);

    /** Elige la estrategia según el tipo de pedido: MESA, RECOJO o DELIVERY. */
    static EstrategiaEnvio para(String tipo) {
        return switch (tipo) {
            case "DELIVERY" -> new EnvioDelivery();
            case "MESA", "RECOJO" -> new EnvioSinCosto();
            default -> throw new IllegalArgumentException("Tipo de pedido desconocido: " + tipo);
        };
    }
}
