package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una oferta académica: un programa en una sede y modalidad (sale de un PDF oficial). */
@Entity
@Table(name = "programa")
public class Programa {

    @Id
    private String id;
    private String sigla;
    private String nombre;
    private String facultad;
    private String nivelFormacion;
    private String modalidad;
    private String sede;
    private String snies;
    private Integer semestres;
    private Integer creditosDeclarados;
    private Integer creditosExtraidos;
    private Integer asignaturas;
    private Integer espaciosGenericos;
    private String informacionActualizada;
    /** true solo para los programas que tienen matriz de competencias (piloto). */
    private boolean piloto;

    protected Programa() {
    }

    public Programa(String id, String sigla, String nombre, String facultad, String nivelFormacion,
                    String modalidad, String sede, String snies, Integer semestres,
                    Integer creditosDeclarados, Integer creditosExtraidos, Integer asignaturas,
                    Integer espaciosGenericos, String informacionActualizada, boolean piloto) {
        this.id = id;
        this.sigla = sigla;
        this.nombre = nombre;
        this.facultad = facultad;
        this.nivelFormacion = nivelFormacion;
        this.modalidad = modalidad;
        this.sede = sede;
        this.snies = snies;
        this.semestres = semestres;
        this.creditosDeclarados = creditosDeclarados;
        this.creditosExtraidos = creditosExtraidos;
        this.asignaturas = asignaturas;
        this.espaciosGenericos = espaciosGenericos;
        this.informacionActualizada = informacionActualizada;
        this.piloto = piloto;
    }

    public String getId() { return id; }
    public String getSigla() { return sigla; }
    public String getNombre() { return nombre; }
    public String getFacultad() { return facultad; }
    public String getNivelFormacion() { return nivelFormacion; }
    public String getModalidad() { return modalidad; }
    public String getSede() { return sede; }
    public String getSnies() { return snies; }
    public Integer getSemestres() { return semestres; }
    public Integer getCreditosDeclarados() { return creditosDeclarados; }
    public Integer getCreditosExtraidos() { return creditosExtraidos; }
    public Integer getAsignaturas() { return asignaturas; }
    public Integer getEspaciosGenericos() { return espaciosGenericos; }
    public String getInformacionActualizada() { return informacionActualizada; }
    public boolean isPiloto() { return piloto; }
}
