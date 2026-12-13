package com.keisymachado.trayecta.motor;

/** Lo que pide el perfil, lo que tiene el estudiante y lo que le falta, en una competencia. */
public record Brecha(String competenciaId, double requerido, double actual, double falta, int peso) {
}
