package com.dumbo.patrones.state;

public class EstadoEnCocina implements EstadoPedido {

    @Override public NombreEstado nombre() { return NombreEstado.EN_COCINA; }
    @Override public EstadoPedido avanzar() { return new EstadoListo(); }
    @Override public EstadoPedido cancelar() { return new EstadoCancelado(); }
}
