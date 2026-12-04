package com.dumbo.patrones.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** TDD 2 – State del pedido. */
class PedidoEstadoTest {

    @Test
    void empiezaRecibido() {
        assertEquals(NombreEstado.RECIBIDO, new Pedido(1, null).estado());
    }

    @Test
    void recorreElFlujoCompleto() {
        Pedido p = new Pedido(1, null);
        p.avanzar();
        assertEquals(NombreEstado.EN_COCINA, p.estado());
        p.avanzar();
        assertEquals(NombreEstado.LISTO, p.estado());
        p.avanzar();
        assertEquals(NombreEstado.ENTREGADO, p.estado());
    }

    @Test
    void pedidoEntregadoNoPuedeVolverAEnCocina() {
        Pedido p = new Pedido(1, null);
        p.avanzar(); p.avanzar(); p.avanzar();
        assertThrows(IllegalStateException.class, () -> p.cambiarA(NombreEstado.EN_COCINA));
        assertEquals(NombreEstado.ENTREGADO, p.estado());
    }

    @Test
    void noSePuedeSaltarEstados() {
        Pedido p = new Pedido(1, null);
        assertThrows(IllegalStateException.class, () -> p.cambiarA(NombreEstado.LISTO));
    }

    @Test
    void sePuedeCancelarAntesDeQuedarListo() {
        Pedido p = new Pedido(1, null);
        p.avanzar();
        p.cancelar();
        assertEquals(NombreEstado.CANCELADO, p.estado());
    }

    @Test
    void noSePuedeCancelarUnPedidoListo() {
        Pedido p = new Pedido(1, null);
        p.avanzar(); p.avanzar();
        assertThrows(IllegalStateException.class, p::cancelar);
    }

    @Test
    void pedidoCanceladoNoAvanza() {
        Pedido p = new Pedido(1, null);
        p.cancelar();
        assertThrows(IllegalStateException.class, p::avanzar);
    }
}
