package com.dumbo.patrones.decorator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** TDD 3 – Decorator de la copa. */
class CopaDecoratorTest {

    private void assertMonto(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    @Test
    void copaBaseTienePrecioDelTamano() {
        assertMonto("25", new CopaBase(TamanoCopa.GRANDE).precio());
    }

    @Test
    void copaMedianaConManiYCremaCuestaVeintiDos() {
        Copa copa = new ConTopping(new ConTopping(new CopaBase(TamanoCopa.MEDIANA), Topping.MANI), Topping.CREMA);
        assertMonto("22", copa.precio());
        assertEquals("Copa mediana, maní, crema", copa.descripcion());
    }

    @Test
    void losSaboresNoCambianElPrecio() {
        Copa copa = new ConSabor(new ConSabor(new CopaBase(TamanoCopa.MEDIANA), "chocolate"), "frutilla");
        assertMonto("18", copa.precio());
        assertEquals("Copa mediana, chocolate, frutilla", copa.descripcion());
    }

    @Test
    void elOrdenDeLosDecoradoresNoCambiaElPrecio() {
        Copa a = new ConTopping(new ConSabor(new CopaBase(TamanoCopa.CHICA), "vainilla"), Topping.FRUTAS);
        Copa b = new ConSabor(new ConTopping(new CopaBase(TamanoCopa.CHICA), Topping.FRUTAS), "vainilla");
        assertMonto("15", a.precio());
        assertMonto("15", b.precio());
    }
}
