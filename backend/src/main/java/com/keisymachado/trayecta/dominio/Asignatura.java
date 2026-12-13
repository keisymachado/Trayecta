package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Una asignatura de un plan de estudios. Ej.: IS-MED-05-03 Bases de Datos I. */
@Entity
@Table(name = "asignatura")
public class Asignatura {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id")
    private Programa programa;

    private int nivel;
    private String nombre;
    private int creditos;
    private int orden;
    /** Electiva, banco de electivos o línea de profundización sin nombre en el plan. */
    private boolean espacioGenerico;

    protected Asignatura() {
    }

    public Asignatura(String id, Programa programa, int nivel, String nombre, int creditos,
                      int orden, boolean espacioGenerico) {
        this.id = id;
        this.programa = programa;
        this.nivel = nivel;
        this.nombre = nombre;
        this.creditos = creditos;
        this.orden = orden;
        this.espacioGenerico = espacioGenerico;
    }

    public String getId() { return id; }
    public Programa getPrograma() { return programa; }
    public int getNivel() { return nivel; }
    public String getNombre() { return nombre; }
    public int getCreditos() { return creditos; }
    public int getOrden() { return orden; }
    public boolean isEspacioGenerico() { return espacioGenerico; }
}
