package com.dumbo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "mesero")
public class Mesero {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mesero")
    private Integer idMesero;

    private String nombre;
    private String apellidos;
    private String username;
    private String password;
    private String cargo;

    public Integer getIdMesero() { return idMesero; }
    public void setIdMesero(Integer idMesero) { this.idMesero = idMesero; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
}
