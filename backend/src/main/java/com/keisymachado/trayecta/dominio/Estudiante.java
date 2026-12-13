package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Estudiante sintético (ver datos_python/generar_estudiantes.py). */
@Entity
@Table(name = "estudiante")
public class Estudiante {

    @Id
    private String id;
    private String programaId;
    private int semestreActual;
    private String cohorte;
    /** Perfil que el estudiante dice que le interesa, o null si no ha definido. */
    private String perfilInteres;
    /** Solo existe porque los datos son simulados: sirve para comprobar el modelo. */
    private String inclinacionSimulada;

    protected Estudiante() {
    }

    public Estudiante(String id, String programaId, int semestreActual, String cohorte,
                      String perfilInteres, String inclinacionSimulada) {
        this.id = id;
        this.programaId = programaId;
        this.semestreActual = semestreActual;
        this.cohorte = cohorte;
        this.perfilInteres = perfilInteres;
        this.inclinacionSimulada = inclinacionSimulada;
    }

    public String getId() { return id; }
    public String getProgramaId() { return programaId; }
    public int getSemestreActual() { return semestreActual; }
    public String getCohorte() { return cohorte; }
    public String getPerfilInteres() { return perfilInteres; }
    public String getInclinacionSimulada() { return inclinacionSimulada; }
}
