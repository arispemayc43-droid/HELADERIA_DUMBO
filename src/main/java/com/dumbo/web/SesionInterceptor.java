package com.dumbo.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/** Protege /api/admin (solo ADMIN), /api/mesero (solo MESERO) y /api/avisos (cualquier personal). */
public class SesionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        HttpSession s = req.getSession(false);
        String rol = s == null ? null : Sesion.rol(s);
        String ruta = req.getRequestURI();
        boolean permitido = rol != null
                && (ruta.startsWith("/api/avisos")
                || (ruta.startsWith("/api/admin") && rol.equals("ADMIN"))
                || (ruta.startsWith("/api/mesero") && rol.equals("MESERO")));
        if (permitido) return true;

        res.setStatus(rol == null ? HttpServletResponse.SC_UNAUTHORIZED : HttpServletResponse.SC_FORBIDDEN);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":\"" + (rol == null ? "Inicia sesión para continuar" : "No tienes permiso para esta sección") + "\"}");
        return false;
    }
}
