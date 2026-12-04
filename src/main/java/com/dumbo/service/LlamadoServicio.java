package com.dumbo.service;

import com.dumbo.model.*;
import com.dumbo.patrones.observer.Aviso;
import com.dumbo.patrones.observer.CentralAvisos;
import com.dumbo.patrones.observer.TipoAviso;
import com.dumbo.repo.*;
import com.dumbo.service.Vistas.LlamadoV;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Flujo de «Llamar al mesero» (según el diagrama):
 * cliente → PENDIENTE (llega al administrador) → administrador lo DERIVA a un mesero →
 * el mesero lo recibe en vivo y lo marca ATENDIDO.
 */
@Service
public class LlamadoServicio {

    private final LlamadoMeseroRepo llamados;
    private final MesaRepo mesas;
    private final ClienteRepo clientes;
    private final MeseroRepo meseros;
    private final AdministradorRepo admins;
    private final CentralAvisos central;
    private final AvisosHub hub;

    public LlamadoServicio(LlamadoMeseroRepo llamados, MesaRepo mesas, ClienteRepo clientes, MeseroRepo meseros,
                           AdministradorRepo admins, CentralAvisos central, AvisosHub hub) {
        this.llamados = llamados;
        this.mesas = mesas;
        this.clientes = clientes;
        this.meseros = meseros;
        this.admins = admins;
        this.central = central;
        this.hub = hub;
    }

    /** El cliente llama desde su mesa. El cliente puede no haber iniciado sesión. */
    @Transactional
    public LlamadoV crear(Integer idMesa, Integer idCliente, String motivo, String descripcion) {
        if (idMesa == null) throw new IllegalArgumentException("Primero elige tu mesa");
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Cuéntanos el motivo de la llamada");
        Mesa mesa = mesas.findById(idMesa).orElseThrow(() -> new IllegalArgumentException("La mesa no existe"));

        LlamadoMesero l = new LlamadoMesero();
        l.setFecha(LocalDateTime.now());
        l.setMotivo(recortar(motivo.trim(), 100));
        l.setDescripcion(descripcion == null || descripcion.isBlank() ? null : descripcion.trim());
        l.setEstado("PENDIENTE");
        l.setMesa(mesa);
        if (idCliente != null) l.setCliente(clientes.findById(idCliente).orElse(null));
        llamados.save(l);

        central.publicar(Aviso.llamada(mesa.getNumero(), l.getMotivo()));
        return Vistas.llamado(l);
    }

    /** Lo que ve el administrador: llamadas por derivar y derivadas que aún no se atienden. */
    @Transactional(readOnly = true)
    public List<LlamadoV> abiertos() {
        return llamados.findByEstadoInOrderByFechaAsc(List.of("PENDIENTE", "DERIVADO")).stream()
                .map(Vistas::llamado).toList();
    }

    /** El administrador deriva la llamada a un mesero (botón «Derivar al mesero»). */
    @Transactional
    public LlamadoV derivar(Integer idLlamado, Integer idAdmin, Integer idMesero) {
        if (idMesero == null) throw new IllegalArgumentException("Elige a qué mesero derivarla");
        LlamadoMesero l = buscar(idLlamado);
        if ("ATENDIDO".equals(l.getEstado())) throw new IllegalStateException("Esa llamada ya fue atendida");
        Mesero mesero = meseros.findById(idMesero).orElseThrow(() -> new IllegalArgumentException("El mesero no existe"));
        Administrador admin = admins.findById(idAdmin).orElseThrow(() -> new IllegalStateException("Administrador no válido"));

        l.setAdministrador(admin);
        l.setMesero(mesero);
        l.setEstado("DERIVADO");

        int numMesa = l.getMesa().getNumero();
        central.publicar(new Aviso(TipoAviso.LLAMADA,
                "Mesa " + numMesa + " derivada a " + Vistas.nombre(mesero.getNombre(), mesero.getApellidos())));
        hub.notificarMesero(idMesero, Aviso.llamada(numMesa, l.getMotivo()));
        return Vistas.llamado(l);
    }

    /** El mesero marca la llamada como atendida (solo la que le derivaron a él). */
    @Transactional
    public LlamadoV atender(Integer idLlamado, Integer idMesero) {
        LlamadoMesero l = buscar(idLlamado);
        if (!"DERIVADO".equals(l.getEstado()) || l.getMesero() == null || !l.getMesero().getIdMesero().equals(idMesero)) {
            throw new IllegalStateException("Esa llamada no está asignada a ti");
        }
        l.setEstado("ATENDIDO");
        central.publicar(new Aviso(TipoAviso.LLAMADA, "Mesa " + l.getMesa().getNumero() + " atendida por "
                + Vistas.nombre(l.getMesero().getNombre(), l.getMesero().getApellidos())));
        return Vistas.llamado(l);
    }

    @Transactional(readOnly = true)
    public List<LlamadoV> derivadosA(Integer idMesero) {
        return llamados.findByMeseroIdMeseroAndEstadoOrderByFechaAsc(idMesero, "DERIVADO").stream()
                .map(Vistas::llamado).toList();
    }

    private LlamadoMesero buscar(Integer id) {
        return llamados.findById(id).orElseThrow(() -> new IllegalArgumentException("La llamada no existe"));
    }

    private static String recortar(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
