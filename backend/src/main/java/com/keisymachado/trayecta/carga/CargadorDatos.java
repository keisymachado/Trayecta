package com.keisymachado.trayecta.carga;

import com.keisymachado.trayecta.dominio.Aporte;
import com.keisymachado.trayecta.dominio.Asignatura;
import com.keisymachado.trayecta.dominio.Competencia;
import com.keisymachado.trayecta.dominio.Equivalencia;
import com.keisymachado.trayecta.dominio.EstadoRegistro;
import com.keisymachado.trayecta.dominio.Estudiante;
import com.keisymachado.trayecta.dominio.Oportunidad;
import com.keisymachado.trayecta.dominio.Perfil;
import com.keisymachado.trayecta.dominio.Programa;
import com.keisymachado.trayecta.dominio.RegistroHistorial;
import com.keisymachado.trayecta.dominio.RequisitoPerfil;
import com.keisymachado.trayecta.dominio.TipoItem;
import com.keisymachado.trayecta.dominio.TipoOportunidad;
import com.keisymachado.trayecta.repositorio.AporteRepositorio;
import com.keisymachado.trayecta.repositorio.AsignaturaRepositorio;
import com.keisymachado.trayecta.repositorio.CompetenciaRepositorio;
import com.keisymachado.trayecta.repositorio.EquivalenciaRepositorio;
import com.keisymachado.trayecta.repositorio.EstudianteRepositorio;
import com.keisymachado.trayecta.repositorio.OportunidadRepositorio;
import com.keisymachado.trayecta.repositorio.PerfilRepositorio;
import com.keisymachado.trayecta.repositorio.ProgramaRepositorio;
import com.keisymachado.trayecta.repositorio.RegistroHistorialRepositorio;
import com.keisymachado.trayecta.repositorio.RequisitoPerfilRepositorio;
import com.keisymachado.trayecta.servicio.ResultadosServicio;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Al arrancar, carga los CSV que produce la parte de Python en la base de datos.
 * Si la base ya tiene datos no hace nada. Después pide calcular los resultados
 * que lee Power BI.
 */
@Component
public class CargadorDatos implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargadorDatos.class);

    private final Path carpeta;
    private final ProgramaRepositorio programas;
    private final AsignaturaRepositorio asignaturas;
    private final CompetenciaRepositorio competencias;
    private final AporteRepositorio aportes;
    private final PerfilRepositorio perfiles;
    private final RequisitoPerfilRepositorio requisitos;
    private final OportunidadRepositorio oportunidades;
    private final EquivalenciaRepositorio equivalencias;
    private final EstudianteRepositorio estudiantes;
    private final RegistroHistorialRepositorio historial;
    private final ResultadosServicio resultados;

    public CargadorDatos(@Value("${trayecta.carpeta-datos}") String carpeta,
                         ProgramaRepositorio programas, AsignaturaRepositorio asignaturas,
                         CompetenciaRepositorio competencias, AporteRepositorio aportes,
                         PerfilRepositorio perfiles, RequisitoPerfilRepositorio requisitos,
                         OportunidadRepositorio oportunidades, EquivalenciaRepositorio equivalencias,
                         EstudianteRepositorio estudiantes, RegistroHistorialRepositorio historial,
                         ResultadosServicio resultados) {
        this.carpeta = Path.of(carpeta);
        this.programas = programas;
        this.asignaturas = asignaturas;
        this.competencias = competencias;
        this.aportes = aportes;
        this.perfiles = perfiles;
        this.requisitos = requisitos;
        this.oportunidades = oportunidades;
        this.equivalencias = equivalencias;
        this.estudiantes = estudiantes;
        this.historial = historial;
        this.resultados = resultados;
    }

    @Override
    public void run(String... args) throws IOException {
        if (programas.count() > 0) {
            log.info("La base ya tiene datos; no se vuelven a cargar los CSV.");
            return;
        }
        log.info("Cargando datos desde {}", carpeta.toAbsolutePath().normalize());

        // Los programas del piloto son los que tienen perfiles con competencias
        List<CSVRecord> filasPerfiles = leer("piloto/perfiles.csv");
        Set<String> piloto = filasPerfiles.stream().map(f -> f.get("programa_id")).collect(Collectors.toSet());

        Map<String, Programa> porId = new HashMap<>();
        for (CSVRecord f : leer("catalogo/programas.csv")) {
            Programa p = new Programa(f.get("programa_id"), f.get("sigla"), f.get("programa"), f.get("facultad"),
                    f.get("nivel_formacion"), f.get("modalidad"), f.get("sede"), vacioANull(f.get("snies")),
                    entero(f.get("semestres")), entero(f.get("creditos_declarados")),
                    entero(f.get("creditos_extraidos")), entero(f.get("asignaturas")),
                    entero(f.get("espacios_genericos")), vacioANull(f.get("informacion_actualizada")),
                    piloto.contains(f.get("programa_id")));
            porId.put(p.getId(), p);
        }
        programas.saveAll(porId.values());

        asignaturas.saveAll(convertir("catalogo/plan_estudios.csv", f -> new Asignatura(
                f.get("asignatura_id"), porId.get(f.get("programa_id")), entero(f.get("nivel")),
                f.get("nombre"), entero(f.get("creditos")), entero(f.get("orden")),
                Boolean.parseBoolean(f.get("es_espacio_generico").toLowerCase()))));

        competencias.saveAll(convertir("piloto/competencias.csv", f -> new Competencia(
                f.get("competencia_id"), f.get("nombre"), f.get("grupo"), f.get("descripcion"))));

        List<Aporte> todosLosAportes = new ArrayList<>(convertir("piloto/asignatura_competencia.csv", f -> new Aporte(
                TipoItem.ASIGNATURA, f.get("asignatura_id"), f.get("competencia_id"), entero(f.get("nivel")), f.get("razon"))));
        todosLosAportes.addAll(convertir("piloto/oportunidad_competencia.csv", f -> new Aporte(
                TipoItem.OPORTUNIDAD, f.get("oportunidad_id"), f.get("competencia_id"), entero(f.get("nivel")), null)));
        aportes.saveAll(todosLosAportes);

        perfiles.saveAll(filasPerfiles.stream().map(f -> new Perfil(f.get("perfil_id"), f.get("programa_id"),
                f.get("nombre"), f.get("descripcion_oficial"))).toList());

        requisitos.saveAll(convertir("piloto/perfil_competencia.csv", f -> new RequisitoPerfil(
                f.get("perfil_id"), f.get("competencia_id"), Double.parseDouble(f.get("dominio_requerido")),
                entero(f.get("peso")))));

        oportunidades.saveAll(convertir("piloto/oportunidades.csv", f -> new Oportunidad(
                f.get("oportunidad_id"), f.get("nombre"), TipoOportunidad.desdeCsv(f.get("tipo")),
                entero(f.get("creditos")), entero(f.get("nivel_minimo")), f.get("programas"), f.get("fuente"))));

        equivalencias.saveAll(convertir("piloto/equivalencias_articulacion.csv", f -> new Equivalencia(
                f.get("origen_id"), f.get("destino_id"), f.get("tipo"), f.get("nota"))));

        estudiantes.saveAll(convertir("sinteticos/estudiantes.csv", f -> new Estudiante(
                f.get("estudiante_id"), f.get("programa_id"), entero(f.get("semestre_actual")), f.get("cohorte"),
                "SIN_DEFINIR".equals(f.get("perfil_interes")) ? null : f.get("perfil_interes"),
                f.get("inclinacion_simulada"))));

        historial.saveAll(convertir("sinteticos/historial.csv", f -> new RegistroHistorial(
                f.get("estudiante_id"), f.get("item_id"), TipoItem.valueOf(f.get("tipo_item")),
                vacioANull(f.get("espacio_id")), f.get("periodo"),
                f.get("nota").isBlank() ? null : Double.parseDouble(f.get("nota")),
                EstadoRegistro.valueOf(f.get("estado")))));

        log.info("Cargados {} programas, {} asignaturas, {} estudiantes y {} registros de historial",
                programas.count(), asignaturas.count(), estudiantes.count(), historial.count());

        resultados.recalcularTodo();
    }

    private List<CSVRecord> leer(String archivo) throws IOException {
        CSVFormat formato = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();
        try (Reader lector = Files.newBufferedReader(carpeta.resolve(archivo), StandardCharsets.UTF_8);
             CSVParser parser = formato.parse(lector)) {
            return parser.getRecords();
        }
    }

    private <T> List<T> convertir(String archivo, Function<CSVRecord, T> conversion) throws IOException {
        return leer(archivo).stream().map(conversion).toList();
    }

    private static Integer entero(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return (int) Double.parseDouble(valor);
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor;
    }
}
