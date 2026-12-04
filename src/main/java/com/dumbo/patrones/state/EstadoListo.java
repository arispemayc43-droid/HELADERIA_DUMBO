package com.dumbo.patrones.state;

public class EstadoListo implements EstadoPedido {

    @Override public NombreEstado nombre() { return NombreEstado.LISTO; }
    @Override public EstadoPedido avanzar() { return new EstadoEntregado(); }
    @Override public EstadoPedido cancelar() { throw new IllegalStateException("Un pedido listo ya no se puede cancelar"); }
}
