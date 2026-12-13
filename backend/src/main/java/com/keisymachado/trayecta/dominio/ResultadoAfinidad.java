package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Afinidad ya calculada de cada estudiante con cada perfil.
 * Se guarda para que Power BI lea los mismos números que muestra la app,
 * sin repetir la lógica en otra herramienta.
 */
@Entity
@Table(name = "resultado_afinidad")
public class ResultadoAfinidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String estudianteId;
    private String perfilId;
    private double afinidad;
    private boolean esElMasAfin;

    protected ResultadoAfinidad() {
    }

    public ResultadoAfinidad(String estudianteId, String perfilId, double afinidad, boolean esElMasAfin) {
        this.estudianteId = estudianteId;
        this.perfilId = perfilId;
        this.afinidad = afinidad;
        this.esElMasAfin = esElMasAfin;
    }

    public Long getId() { return id; }
    public String getEstudianteId() { return estudianteId; }
    public String getPerfilId() { return perfilId; }
    public double getAfinidad() { return afinidad; }
    public boolean isEsElMasAfin() { return esElMasAfin; }
}
