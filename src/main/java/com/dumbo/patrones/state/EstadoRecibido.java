package com.dumbo.patrones.state;

public class EstadoRecibido implements EstadoPedido {

    @Override public NombreEstado nombre() { return NombreEstado.RECIBIDO; }
    @Override public EstadoPedido avanzar() { return new EstadoEnCocina(); }
    @Override public EstadoPedido cancelar() { return new EstadoCancelado(); }
}
