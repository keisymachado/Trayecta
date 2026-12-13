package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Dominio ya calculado (0 a 1) de cada estudiante en cada competencia, para Power BI. */
@Entity
@Table(name = "resultado_dominio")
public class ResultadoDominio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String estudianteId;
    private String competenciaId;
    private double dominio;

    protected ResultadoDominio() {
    }

    public ResultadoDominio(String estudianteId, String competenciaId, double dominio) {
        this.estudianteId = estudianteId;
        this.competenciaId = competenciaId;
        this.dominio = dominio;
    }

    public Long getId() { return id; }
    public String getEstudianteId() { return estudianteId; }
    public String getCompetenciaId() { return competenciaId; }
    public double getDominio() { return dominio; }
}
