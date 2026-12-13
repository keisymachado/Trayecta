package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Perfil ocupacional que la Universidad publica en el plan de cada programa. */
@Entity
@Table(name = "perfil")
public class Perfil {

    @Id
    private String id;
    private String programaId;
    private String nombre;
    private String descripcionOficial;

    protected Perfil() {
    }

    public Perfil(String id, String programaId, String nombre, String descripcionOficial) {
        this.id = id;
        this.programaId = programaId;
        this.nombre = nombre;
        this.descripcionOficial = descripcionOficial;
    }

    public String getId() { return id; }
    public String getProgramaId() { return programaId; }
    public String getNombre() { return nombre; }
    public String getDescripcionOficial() { return descripcionOficial; }
}
