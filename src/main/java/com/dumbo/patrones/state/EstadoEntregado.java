package com.dumbo.patrones.state;

public class EstadoEntregado implements EstadoPedido {

    @Override public NombreEstado nombre() { return NombreEstado.ENTREGADO; }
    @Override public EstadoPedido avanzar() { throw new IllegalStateException("Un pedido entregado no puede cambiar de estado"); }
    @Override public EstadoPedido cancelar() { throw new IllegalStateException("Un pedido entregado no se puede cancelar"); }
}
