package com.gamerzone.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "configuracion_tienda")
public class ConfiguracionTienda {

    @Id
    private Long id = 1L;

    @Column(nullable = false, length = 120)
    private String correo;

    @Column(nullable = false, length = 40)
    private String telefono;

    @Column(nullable = false, length = 150)
    private String ubicacion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
}
