package com.dumbo.web;

import com.dumbo.model.*;
import com.dumbo.repo.*;
import com.dumbo.service.Vistas;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro e inicio de sesión de clientes, y acceso del personal (administrador y mesero). */
@RestController
@RequestMapping("/api")
public class AuthController {

    public record RegistroReq(String nombre, String apellidos, String telefono, String email, String password) {}
    public record LoginReq(String email, String password) {}
    public record StaffLoginReq(String usuario, String password, String rol) {}

    private final ClienteRepo clientes;
    private final MeseroRepo meseros;
    private final AdministradorRepo admins;
    private final MesaRepo mesas;
    private final BCryptPasswordEncoder encoder;

    public AuthController(ClienteRepo clientes, MeseroRepo meseros, AdministradorRepo admins, MesaRepo mesas,
                          BCryptPasswordEncoder encoder) {
        this.clientes = clientes;
        this.meseros = meseros;
        this.admins = admins;
        this.mesas = mesas;
        this.encoder = encoder;
    }

    // ------------------------------------------------------------------ cliente

    @PostMapping("/auth/registro")
    public Map<String, Object> registro(@RequestBody RegistroReq r, HttpServletRequest req) {
        String nombre = limpio(r.nombre(), 80, "El nombre");
        String apellidos = limpio(r.apellidos(), 100, "Los apellidos");
        String email = limpio(r.email(), 120, "El correo").toLowerCase();
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("El correo no es válido");
        if (r.password() == null || r.password().length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres");
        }
        String tel = r.telefono() == null ? null : r.telefono().trim();
        if (tel != null && tel.length() > 20) throw new IllegalArgumentException("El teléfono es demasiado largo");
        if (clientes.findByEmail(email).isPresent()) throw new IllegalStateException("Ese correo ya tiene una cuenta");

        Cliente c = new Cliente();
        c.setNombre(nombre);
        c.setApellidos(apellidos);
        c.setTelefono(tel == null || tel.isEmpty() ? null : tel);
        c.setEmail(email);
        c.setPassword(encoder.encode(r.password()));
        c.setPuntos(0);
        clientes.save(c);

        HttpSession s = req.getSession();
        req.changeSessionId();
        s.setAttribute(Sesion.CLIENTE, c.getIdCliente());
        return yo(s);
    }

    @PostMapping("/auth/ingresar")
    public Map<String, Object> ingresar(@RequestBody LoginReq r, HttpServletRequest req) {
        String email = r.email() == null ? "" : r.email().trim().toLowerCase();
        Cliente c = clientes.findByEmail(email).orElse(null);
        if (c == null || r.password() == null || !encoder.matches(r.password(), c.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        HttpSession s = req.getSession();
        req.changeSessionId();
        s.setAttribute(Sesion.CLIENTE, c.getIdCliente());
        return yo(s);
    }

    @PostMapping("/auth/salir")
    public Map<String, Object> salir(HttpSession s) {
        s.removeAttribute(Sesion.CLIENTE);
        return Map.of("ok", true);
    }

    @GetMapping("/auth/yo")
    public Map<String, Object> yo(HttpSession s) {
        Map<String, Object> r = new LinkedHashMap<>();
        Integer id = Sesion.clienteOpcional(s);
        Cliente c = id == null ? null : clientes.findById(id).orElse(null);
        r.put("logueado", c != null);
        if (c != null) {
            r.put("nombre", c.getNombre());
            r.put("apellidos", c.getApellidos());
            r.put("email", c.getEmail());
            r.put("telefono", c.getTelefono());
            r.put("puntos", c.getPuntos());
        }
        Integer idMesa = Sesion.mesa(s);
        r.put("mesa", idMesa == null ? null : mesas.findById(idMesa).map(Mesa::getNumero).orElse(null));
        return r;
    }

    // ---------------------------------------------------------------- personal

    @PostMapping("/staff/login")
    public Map<String, Object> staffLogin(@RequestBody StaffLoginReq r, HttpServletRequest req) {
        String usuario = r.usuario() == null ? "" : r.usuario().trim();
        String clave = r.password() == null ? "" : r.password();
        String rol = "MESERO".equalsIgnoreCase(r.rol()) ? "MESERO" : "ADMIN";

        Integer id = null;
        String nombre = null;
        if (rol.equals("ADMIN")) {
            Administrador a = admins.findByUsername(usuario).orElse(null);
            if (a != null && encoder.matches(clave, a.getPassword())) {
                id = a.getIdAdmin();
                nombre = Vistas.nombre(a.getNombre(), a.getApellidos());
            }
        } else {
            Mesero m = meseros.findByUsername(usuario).orElse(null);
            if (m != null && encoder.matches(clave, m.getPassword())) {
                id = m.getIdMesero();
                nombre = Vistas.nombre(m.getNombre(), m.getApellidos());
            }
        }
        if (id == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos");

        HttpSession s = req.getSession();
        req.changeSessionId();
        s.setAttribute(Sesion.ROL, rol);
        s.setAttribute(Sesion.STAFF, id);
        s.setAttribute(Sesion.NOMBRE, nombre);
        return staffYo(s);
    }

    @PostMapping("/staff/salir")
    public Map<String, Object> staffSalir(HttpSession s) {
        s.removeAttribute(Sesion.ROL);
        s.removeAttribute(Sesion.STAFF);
        s.removeAttribute(Sesion.NOMBRE);
        return Map.of("ok", true);
    }

    @GetMapping("/staff/yo")
    public Map<String, Object> staffYo(HttpSession s) {
        Map<String, Object> r = new LinkedHashMap<>();
        String rol = Sesion.rol(s);
        r.put("logueado", rol != null);
        r.put("rol", rol);
        r.put("nombre", s.getAttribute(Sesion.NOMBRE));
        return r;
    }

    private static String limpio(String valor, int max, String campo) {
        String v = valor == null ? "" : valor.trim();
        if (v.isEmpty()) throw new IllegalArgumentException(campo + " es obligatorio");
        if (v.length() > max) throw new IllegalArgumentException(campo + " es demasiado largo");
        return v;
    }
}
