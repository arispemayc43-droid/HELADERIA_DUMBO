package com.dumbo.patrones.observer;

import com.dumbo.patrones.state.Pedido;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Observer: caja y mesero reciben los avisos sin conocer al cliente. */
class CentralAvisosTest {

    @Test
    void todosLosSuscritosRecibenLaLlamada() {
        CentralAvisos central = new CentralAvisos();
        List<Aviso> caja = new ArrayList<>();
        List<Aviso> mesero = new ArrayList<>();
        central.suscribir(caja::add);
        central.suscribir(mesero::add);

        central.publicar(Aviso.llamada(5, "quiere pagar"));

        assertEquals(1, caja.size());
        assertEquals(1, mesero.size());
        assertEquals("Mesa 5: quiere pagar", mesero.get(0).mensaje());
        assertEquals(TipoAviso.LLAMADA, caja.get(0).tipo());
    }

    @Test
    void quienSeDesuscribeDejaDeRecibir() {
        CentralAvisos central = new CentralAvisos();
        List<Aviso> recibidos = new ArrayList<>();
        ObservadorAvisos o = recibidos::add;
        central.suscribir(o);
        central.desuscribir(o);

        central.publicar(Aviso.reclamo("demora"));

        assertTrue(recibidos.isEmpty());
    }

    @Test
    void cadaCambioDeEstadoDelPedidoSePublica() {
        CentralAvisos central = new CentralAvisos();
        List<Aviso> recibidos = new ArrayList<>();
        central.suscribir(recibidos::add);

        Pedido p = new Pedido(128, central);
        p.avanzar();

        assertEquals(1, recibidos.size());
        assertEquals("Pedido #128: RECIBIDO → EN_COCINA", recibidos.get(0).mensaje());
    }
}
