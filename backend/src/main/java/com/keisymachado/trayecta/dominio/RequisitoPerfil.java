package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Qué dominio de una competencia pide un perfil y qué tan importante es (peso 1 a 5). */
@Entity
@Table(name = "requisito_perfil")
public class RequisitoPerfil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String perfilId;
    private String competenciaId;
    private double dominioRequerido;
    private int peso;

    protected RequisitoPerfil() {
    }

    public RequisitoPerfil(String perfilId, String competenciaId, double dominioRequerido, int peso) {
        this.perfilId = perfilId;
        this.competenciaId = competenciaId;
        this.dominioRequerido = dominioRequerido;
        this.peso = peso;
    }

    public Long getId() { return id; }
    public String getPerfilId() { return perfilId; }
    public String getCompetenciaId() { return competenciaId; }
    public double getDominioRequerido() { return dominioRequerido; }
    public int getPeso() { return peso; }
}
