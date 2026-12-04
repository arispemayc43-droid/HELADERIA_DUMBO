package com.dumbo.patrones.state;

public class EstadoCancelado implements EstadoPedido {

    @Override public NombreEstado nombre() { return NombreEstado.CANCELADO; }
    @Override public EstadoPedido avanzar() { throw new IllegalStateException("Un pedido cancelado no puede avanzar"); }
    @Override public EstadoPedido cancelar() { throw new IllegalStateException("El pedido ya está cancelado"); }
}
