package com.dumbo.patrones.state;

import com.dumbo.patrones.observer.Aviso;
import com.dumbo.patrones.observer.CentralAvisos;
import com.dumbo.patrones.observer.TipoAviso;

/**
 * Contexto del State. Cada cambio de estado se publica en la CentralAvisos (Observer),
 * así el cliente, la caja y el mesero se enteran sin acoplarse entre sí.
 */
public class Pedido {

    private final int id;
    private final CentralAvisos central;
    private EstadoPedido estado = new EstadoRecibido();

    public Pedido(int id, CentralAvisos central) {
        this.id = id;
        this.central = central;
    }

    /** Reconstruye el State a partir del estado guardado en la base de datos. */
    public static Pedido restaurar(int id, CentralAvisos central, NombreEstado actual) {
        Pedido p = new Pedido(id, central);
        p.estado = switch (actual) {
            case RECIBIDO -> new EstadoRecibido();
            case EN_COCINA -> new EstadoEnCocina();
            case LISTO -> new EstadoListo();
            case ENTREGADO -> new EstadoEntregado();
            case CANCELADO -> new EstadoCancelado();
        };
        return p;
    }

    public NombreEstado estado() {
        return estado.nombre();
    }

    public void avanzar() {
        cambiar(estado.avanzar());
    }

    public void cancelar() {
        cambiar(estado.cancelar());
    }

    /** Cambia a un estado concreto solo si es una transición válida. */
    public void cambiarA(NombreEstado destino) {
        if (destino == NombreEstado.CANCELADO) {
            cancelar();
            return;
        }
        EstadoPedido siguiente = estado.avanzar();
        if (siguiente.nombre() != destino) {
            throw new IllegalStateException("No se puede pasar de " + estado.nombre() + " a " + destino);
        }
        cambiar(siguiente);
    }

    private void cambiar(EstadoPedido nuevo) {
        NombreEstado anterior = estado.nombre();
        estado = nuevo;
        if (central != null) {
            central.publicar(new Aviso(TipoAviso.PEDIDO,
                    "Pedido #" + id + ": " + anterior + " → " + nuevo.nombre()));
        }
    }
}
