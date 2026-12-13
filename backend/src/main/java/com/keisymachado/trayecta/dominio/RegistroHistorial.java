package com.keisymachado.trayecta.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un intento de un estudiante en una asignatura u oportunidad. */
@Entity
@Table(name = "registro_historial")
public class RegistroHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String estudianteId;
    private String itemId;
    @Enumerated(EnumType.STRING)
    private TipoItem tipoItem;
    /** Si es una electiva, el espacio del plan que llena (ej. IS-MED-05-07 Electiva I). */
    private String espacioId;
    private String periodo;
    /** null en cursos complementarios y certificaciones. */
    private Double nota;
    @Enumerated(EnumType.STRING)
    private EstadoRegistro estado;

    protected RegistroHistorial() {
    }

    public RegistroHistorial(String estudianteId, String itemId, TipoItem tipoItem, String espacioId,
                             String periodo, Double nota, EstadoRegistro estado) {
        this.estudianteId = estudianteId;
        this.itemId = itemId;
        this.tipoItem = tipoItem;
        this.espacioId = espacioId;
        this.periodo = periodo;
        this.nota = nota;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public String getEstudianteId() { return estudianteId; }
    public String getItemId() { return itemId; }
    public TipoItem getTipoItem() { return tipoItem; }
    public String getEspacioId() { return espacioId; }
    public String getPeriodo() { return periodo; }
    public Double getNota() { return nota; }
    public EstadoRegistro getEstado() { return estado; }
}
