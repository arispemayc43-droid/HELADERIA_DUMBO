package com.dumbo.patrones.state;

/**
 * PATRÓN STATE: cada estado del pedido sabe a cuál puede pasar y a cuál no.
 * Las transiciones inválidas lanzan IllegalStateException.
 */
public interface EstadoPedido {

    NombreEstado nombre();

    /** Siguiente estado del flujo normal: Recibido → En cocina → Listo → Entregado. */
    EstadoPedido avanzar();

    EstadoPedido cancelar();
}
