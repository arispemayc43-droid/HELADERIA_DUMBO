package com.dumbo.web;

import com.dumbo.service.AvisosHub;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Canal en vivo (Server-Sent Events) para los paneles del administrador y del mesero. */
@RestController
@RequestMapping("/api/avisos")
public class AvisosController {

    private final AvisosHub hub;

    public AvisosController(AvisosHub hub) {
        this.hub = hub;
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(HttpSession s) {
        return hub.suscribir(Sesion.rol(s), Sesion.staff(s));
    }
}
