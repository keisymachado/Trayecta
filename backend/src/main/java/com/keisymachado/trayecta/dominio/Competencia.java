package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "competencia")
public class Competencia {

    @Id
    private String id;
    private String nombre;
    private String grupo;
    private String descripcion;

    protected Competencia() {
    }

    public Competencia(String id, String nombre, String grupo, String descripcion) {
        this.id = id;
        this.nombre = nombre;
        this.grupo = grupo;
        this.descripcion = descripcion;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public String getGrupo() { return grupo; }
    public String getDescripcion() { return descripcion; }
}
