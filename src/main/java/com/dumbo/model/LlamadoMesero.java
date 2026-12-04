package com.dumbo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "llamado_mesero")
public class LlamadoMesero {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_llamado")
    private Integer idLlamado;

    private LocalDateTime fecha;
    private String motivo;
    private String descripcion;
    private String estado;
    @ManyToOne @JoinColumn(name = "id_cliente")
    private Cliente cliente;
    @ManyToOne @JoinColumn(name = "id_mesa")
    private Mesa mesa;
    @ManyToOne @JoinColumn(name = "id_admin")
    private Administrador administrador;
    @ManyToOne @JoinColumn(name = "id_mesero")
    private Mesero mesero;

    public Integer getIdLlamado() { return idLlamado; }
    public void setIdLlamado(Integer idLlamado) { this.idLlamado = idLlamado; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Mesa getMesa() { return mesa; }
    public void setMesa(Mesa mesa) { this.mesa = mesa; }
    public Administrador getAdministrador() { return administrador; }
    public void setAdministrador(Administrador administrador) { this.administrador = administrador; }
    public Mesero getMesero() { return mesero; }
    public void setMesero(Mesero mesero) { this.mesero = mesero; }
}
