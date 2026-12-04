package com.dumbo.patrones.state;

import com.dumbo.patrones.observer.CentralAvisos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** El estado guardado en la base de datos se restaura y respeta las mismas reglas del State. */
class PedidoRestaurarTest {

    @Test
    void restauraElEstadoGuardadoYSigueElFlujo() {
        Pedido p = Pedido.restaurar(1, new CentralAvisos(), NombreEstado.LISTO);
        assertEquals(NombreEstado.LISTO, p.estado());
        p.cambiarA(NombreEstado.ENTREGADO);
        assertEquals(NombreEstado.ENTREGADO, p.estado());
    }

    @Test
    void unPedidoRestauradoNoSaltaEstados() {
        Pedido p = Pedido.restaurar(2, new CentralAvisos(), NombreEstado.EN_COCINA);
        assertThrows(IllegalStateException.class, () -> p.cambiarA(NombreEstado.ENTREGADO));
    }

    @Test
    void unPedidoEntregadoRestauradoNoSePuedeCancelar() {
        Pedido p = Pedido.restaurar(3, new CentralAvisos(), NombreEstado.ENTREGADO);
        assertThrows(IllegalStateException.class, p::cancelar);
    }
}
