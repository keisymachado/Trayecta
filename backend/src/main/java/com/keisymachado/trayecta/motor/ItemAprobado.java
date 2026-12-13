package com.keisymachado.trayecta.motor;

/**
 * Una asignatura u oportunidad aprobada.
 * nota es null en cursos complementarios y certificaciones: cuentan como cumplidos.
 */
public record ItemAprobado(String itemId, Double nota) {

    public double factorNota() {
        return nota == null ? 1.0 : nota / 5.0;
    }
}
