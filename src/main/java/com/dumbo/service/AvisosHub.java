package com.dumbo.service;

import com.dumbo.patrones.observer.Aviso;
import com.dumbo.patrones.observer.CentralAvisos;
import com.dumbo.patrones.observer.ObservadorAvisos;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Observador de la CentralAvisos que empuja los avisos en vivo (SSE) a los paneles abiertos.
 * - El administrador recibe todos los avisos (llamadas, pedidos).
 * - El mesero recibe solo una señal para refrescar, y el aviso completo cuando el administrador
 *   le deriva una llamada (notificarMesero).
 * Los envíos se hacen cuando la transacción ya confirmó, para que el panel lea datos actualizados.
 */
@Component
public class AvisosHub implements ObservadorAvisos {

    private record Sub(String rol, Integer id, SseEmitter emisor) {}

    private final List<Sub> subs = new CopyOnWriteArrayList<>();

    public AvisosHub(CentralAvisos central) {
        central.suscribir(this);
    }

    public SseEmitter suscribir(String rol, Integer id) {
        SseEmitter emisor = new SseEmitter(30L * 60 * 1000);
        Sub sub = new Sub(rol, id, emisor);
        subs.add(sub);
        Runnable quitar = () -> subs.remove(sub);
        emisor.onCompletion(quitar);
        emisor.onTimeout(quitar);
        emisor.onError(e -> quitar.run());
        try {
            emisor.send(SseEmitter.event().name("conectado").data("ok"));
        } catch (Exception e) {
            quitar.run();
        }
        return emisor;
    }

    @Override
    public void recibir(Aviso aviso) {
        despuesDelCommit(() -> {
            enviar(s -> "ADMIN".equals(s.rol()), "aviso", aviso);
            enviar(s -> "MESERO".equals(s.rol()), "refrescar", Map.of("tipo", aviso.tipo().name()));
        });
    }

    /** Aviso directo al mesero al que el administrador le derivó la llamada. */
    public void notificarMesero(Integer idMesero, Aviso aviso) {
        despuesDelCommit(() -> enviar(s -> "MESERO".equals(s.rol()) && idMesero.equals(s.id()), "aviso", aviso));
    }

    private void despuesDelCommit(Runnable envio) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { envio.run(); }
            });
        } else {
            envio.run();
        }
    }

    private void enviar(Predicate<Sub> destino, String evento, Object datos) {
        for (Sub s : subs) {
            if (!destino.test(s)) continue;
            try {
                s.emisor().send(SseEmitter.event().name(evento).data(datos, org.springframework.http.MediaType.APPLICATION_JSON));
            } catch (Exception e) {
                subs.remove(s);
            }
        }
    }
}
