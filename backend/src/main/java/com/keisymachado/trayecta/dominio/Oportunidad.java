package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Arrays;

/** Electiva, curso complementario o certificación que el estudiante puede tomar. */
@Entity
@Table(name = "oportunidad")
public class Oportunidad {

    @Id
    private String id;
    private String nombre;
    @Enumerated(EnumType.STRING)
    private TipoOportunidad tipo;
    private int creditos;
    private int nivelMinimo;
    /** Siglas de los programas donde aplica, separadas por "|". Ej.: IS-MED|TDS-MED */
    private String programas;
    private String fuente;

    protected Oportunidad() {
    }

    public Oportunidad(String id, String nombre, TipoOportunidad tipo, int creditos, int nivelMinimo,
                       String programas, String fuente) {
        this.id = id;
        this.nombre = nombre;
        this.tipo = tipo;
        this.creditos = creditos;
        this.nivelMinimo = nivelMinimo;
        this.programas = programas;
        this.fuente = fuente;
    }

    public boolean aplicaA(String siglaPrograma) {
        return Arrays.asList(programas.split("\\|")).contains(siglaPrograma);
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public TipoOportunidad getTipo() { return tipo; }
    public int getCreditos() { return creditos; }
    public int getNivelMinimo() { return nivelMinimo; }
    public String getProgramas() { return programas; }
    public String getFuente() { return fuente; }
}
