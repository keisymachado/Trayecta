package com.keisymachado.trayecta.web.dto;

import java.util.List;

/** Lo que devuelve la API, en JSON. Cada record es una forma de respuesta. */
public final class Respuestas {

    private Respuestas() {
    }

    // ---------- Catálogo ----------

    public record ProgramaResumen(String id, String sigla, String nombre, String facultad, String nivelFormacion,
                                  String modalidad, String sede, String snies, Integer semestres,
                                  Integer creditos, Integer asignaturas, Integer espaciosGenericos,
                                  String informacionActualizada, boolean piloto, boolean creditosCuadran) {
    }

    public record AsignaturaPlan(String id, int nivel, String nombre, int creditos, boolean espacioGenerico) {
    }

    public record PlanPrograma(ProgramaResumen programa, List<AsignaturaPlan> asignaturas) {
    }

    public record ResultadoBusqueda(String asignaturaId, String asignatura, int nivel, int creditos,
                                    String programaId, String programa, String sede, String facultad) {
    }

    public record ResumenCatalogo(int ofertas, int programas, int facultades, int asignaturas,
                                  int espaciosGenericos, int creditosEnEspaciosGenericos,
                                  List<ConteoFacultad> porFacultad) {
    }

    public record ConteoFacultad(String facultad, int ofertas, int asignaturas, int espaciosGenericos) {
    }

    // ---------- Estudiante ----------

    public record EstudianteResumen(String id, String programaId, int semestreActual) {
    }

    public record Progreso(int creditosAprobados, int creditosTotales, double porcentaje) {
    }

    public record PerfilAfinidad(String perfilId, String nombre, double afinidad) {
    }

    public record CompetenciaDominio(String competenciaId, String nombre, String grupo, double dominio) {
    }

    public record AsignaturaPendiente(String asignaturaId, String nombre, int nivel, int creditos,
                                      String estado, List<String> desarrolla) {
    }

    public record Ruta(String estudianteId, String programaId, String programa, int semestreActual,
                       int semestresDelPrograma, String cohorte, Progreso progreso, Double promedio,
                       int asignaturasReprobadas, int formacionComplementaria,
                       String perfilInteres, String perfilMasAfin, String aviso,
                       List<PerfilAfinidad> perfiles, List<CompetenciaDominio> competencias,
                       List<AsignaturaPendiente> pendientes, boolean tieneArticulacion) {
    }

    public record BrechaCompetencia(String competenciaId, String nombre, double requerido, double actual,
                                    double falta, int peso) {
    }

    public record Recomendacion(String oportunidadId, String nombre, String tipo, int creditos,
                                double ganancia, List<String> fortalece) {
    }

    public record Meta(String perfilId, String nombre, String descripcionOficial, double afinidad,
                       List<BrechaCompetencia> brechas, List<Recomendacion> recomendaciones) {
    }

    public record OpcionDisponible(String oportunidadId, String nombre, String tipo, int creditos) {
    }

    public record Simulacion(List<String> oportunidades, List<PerfilAfinidad> antes, List<PerfilAfinidad> despues,
                             int electivasPendientes, boolean superaElectivasPendientes) {
    }

    // ---------- Articulación ----------

    public record Coincidencia(String origenId, String origen, String destinoId, String destino, int nivelDestino,
                               int creditosDestino, String tipo, boolean aprobadaPorElEstudiante) {
    }

    public record Articulacion(String estudianteId, String programaOrigen, String programaDestino,
                               List<Coincidencia> coincidencias, int creditosCoincidentesAprobados,
                               int creditosDestino, List<AsignaturaPlan> faltarian, String aviso) {
    }
}
