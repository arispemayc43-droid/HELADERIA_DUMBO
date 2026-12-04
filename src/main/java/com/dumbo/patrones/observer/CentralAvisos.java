package com.dumbo.patrones.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * PATRÓN OBSERVER: quien genera un evento (llamada, pedido, reclamo) lo publica aquí
 * y todos los paneles suscritos (caja, mesero) lo reciben, sin que el cliente los conozca.
 * Más adelante el envío real hacia el navegador se hará con SSE o WebSocket.
 */
public class CentralAvisos {

    private final List<ObservadorAvisos> observadores = new CopyOnWriteArrayList<>();

    public void suscribir(ObservadorAvisos o) {
        observadores.add(o);
    }

    public void desuscribir(ObservadorAvisos o) {
        observadores.remove(o);
    }

    public void publicar(Aviso aviso) {
        for (ObservadorAvisos o : observadores) {
            o.recibir(aviso);
        }
    }
}
