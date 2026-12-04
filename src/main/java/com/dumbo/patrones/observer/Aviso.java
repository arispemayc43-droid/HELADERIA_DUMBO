package com.dumbo.patrones.observer;

/** Mensaje que viaja del cliente hacia caja y mesero. */
public record Aviso(TipoAviso tipo, String mensaje) {

    public static Aviso llamada(int mesa, String motivo) {
        return new Aviso(TipoAviso.LLAMADA, "Mesa " + mesa + ": " + motivo);
    }

    public static Aviso reclamo(String motivo) {
        return new Aviso(TipoAviso.RECLAMO, "Nuevo reclamo: " + motivo);
    }
}
