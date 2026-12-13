package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Cuánto aporta una asignatura u oportunidad a una competencia.
 * Nivel 1 = tangencial, 2 = importante, 3 = central.
 */
@Entity
@Table(name = "aporte")
public class Aporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoItem tipoItem;
    /** Código de la asignatura o de la oportunidad. */
    private String itemId;
    private String competenciaId;
    private int nivel;
    private String razon;

    protected Aporte() {
    }

    public Aporte(TipoItem tipoItem, String itemId, String competenciaId, int nivel, String razon) {
        this.tipoItem = tipoItem;
        this.itemId = itemId;
        this.competenciaId = competenciaId;
        this.nivel = nivel;
        this.razon = razon;
    }

    public Long getId() { return id; }
    public TipoItem getTipoItem() { return tipoItem; }
    public String getItemId() { return itemId; }
    public String getCompetenciaId() { return competenciaId; }
    public int getNivel() { return nivel; }
    public String getRazon() { return razon; }
}
