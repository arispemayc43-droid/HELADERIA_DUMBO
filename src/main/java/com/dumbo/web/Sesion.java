package com.dumbo.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Datos que guardamos en la sesión HTTP (sin Spring Security). */
public final class Sesion {
    private Sesion() {}

    public static final String CLIENTE = "clienteId";
    public static final String MESA = "mesaId";
    public static final String ROL = "staffRol";       // ADMIN o MESERO
    public static final String STAFF = "staffId";
    public static final String NOMBRE = "staffNombre";

    /** Id del cliente con sesión; si no inició sesión responde 401. */
    public static Integer cliente(HttpSession s) {
        Object v = s.getAttribute(CLIENTE);
        if (v == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar");
        return (Integer) v;
    }

    public static Integer clienteOpcional(HttpSession s) {
        return (Integer) s.getAttribute(CLIENTE);
    }

    public static Integer mesa(HttpSession s) {
        return (Integer) s.getAttribute(MESA);
    }

    public static Integer staff(HttpSession s) {
        return (Integer) s.getAttribute(STAFF);
    }

    public static String rol(HttpSession s) {
        return (String) s.getAttribute(ROL);
    }
}
