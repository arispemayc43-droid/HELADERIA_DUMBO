package com.dumbo.patrones.observer;

/** Observador: el panel de caja o el del mesero implementan esta interfaz. */
@FunctionalInterface
public interface ObservadorAvisos {
    void recibir(Aviso aviso);
}
