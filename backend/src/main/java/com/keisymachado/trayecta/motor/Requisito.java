package com.keisymachado.trayecta.motor;

/** Un perfil pide esta competencia con este dominio (0 a 1) y esta importancia (1 a 5). */
public record Requisito(String competenciaId, double dominioRequerido, int peso) {
}
