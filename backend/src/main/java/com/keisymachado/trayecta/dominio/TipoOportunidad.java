package com.keisymachado.trayecta.dominio;

public enum TipoOportunidad {
    ELECTIVA,
    CURSO_COMPLEMENTARIO,
    CERTIFICACION;

    /** Los CSV usan minúsculas: "electiva", "curso_complementario", "certificacion". */
    public static TipoOportunidad desdeCsv(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }

    /** Las electivas tienen nota; los cursos y certificaciones solo se aprueban. */
    public boolean tieneNota() {
        return this == ELECTIVA;
    }
}
