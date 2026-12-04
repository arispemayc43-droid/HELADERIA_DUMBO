package com.dumbo.patrones.strategy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** TDD 1 – Strategy de costo de envío. */
class EstrategiaEnvioTest {

    private void assertMonto(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    @Test
    void deliveryDeCincuentaCuestaCincuentaYOcho() {
        assertMonto("58", new CalculadoraTotal(new EnvioDelivery()).total(new BigDecimal("50")));
    }

    @Test
    void deliveryDeSetentaEsGratis() {
        assertMonto("70", new CalculadoraTotal(new EnvioDelivery()).total(new BigDecimal("70")));
    }

    @Test
    void deliveryDeExactamenteSesentaEsGratis() {
        assertMonto("0", new EnvioDelivery().costo(new BigDecimal("60")));
    }

    @Test
    void mesaYRecojoNoTienenEnvio() {
        assertMonto("0", EstrategiaEnvio.para("MESA").costo(new BigDecimal("30")));
        assertMonto("0", EstrategiaEnvio.para("RECOJO").costo(new BigDecimal("30")));
    }

    @Test
    void tipoDesconocidoLanzaError() {
        assertThrows(IllegalArgumentException.class, () -> EstrategiaEnvio.para("VOLANDO"));
    }
}
