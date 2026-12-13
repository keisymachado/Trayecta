package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Coincidencia entre una asignatura de la Tecnología y una de la Ingeniería.
 * No es una homologación: esa la decide la Universidad.
 */
@Entity
@Table(name = "equivalencia")
public class Equivalencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String origenId;
    private String destinoId;
    private String tipo;
    private String nota;

    protected Equivalencia() {
    }

    public Equivalencia(String origenId, String destinoId, String tipo, String nota) {
        this.origenId = origenId;
        this.destinoId = destinoId;
        this.tipo = tipo;
        this.nota = nota;
    }

    public Long getId() { return id; }
    public String getOrigenId() { return origenId; }
    public String getDestinoId() { return destinoId; }
    public String getTipo() { return tipo; }
    public String getNota() { return nota; }
}
