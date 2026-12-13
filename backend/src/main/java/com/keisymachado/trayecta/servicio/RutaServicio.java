package com.keisymachado.trayecta.servicio;

import com.keisymachado.trayecta.dominio.Asignatura;
import com.keisymachado.trayecta.dominio.Competencia;
import com.keisymachado.trayecta.dominio.EstadoRegistro;
import com.keisymachado.trayecta.dominio.Estudiante;
import com.keisymachado.trayecta.dominio.Oportunidad;
import com.keisymachado.trayecta.dominio.Perfil;
import com.keisymachado.trayecta.dominio.Programa;
import com.keisymachado.trayecta.dominio.RegistroHistorial;
import com.keisymachado.trayecta.dominio.TipoItem;
import com.keisymachado.trayecta.dominio.TipoOportunidad;
import com.keisymachado.trayecta.motor.AfinidadPerfil;
import com.keisymachado.trayecta.motor.AporteCompetencia;
import com.keisymachado.trayecta.motor.Brecha;
import com.keisymachado.trayecta.motor.ItemAprobado;
import com.keisymachado.trayecta.motor.MotorCompetencias;
import com.keisymachado.trayecta.motor.Requisito;
import com.keisymachado.trayecta.repositorio.AsignaturaRepositorio;
import com.keisymachado.trayecta.repositorio.EstudianteRepositorio;
import com.keisymachado.trayecta.repositorio.ProgramaRepositorio;
import com.keisymachado.trayecta.repositorio.RegistroHistorialRepositorio;
import com.keisymachado.trayecta.web.dto.Respuestas.AsignaturaPendiente;
import com.keisymachado.trayecta.web.dto.Respuestas.BrechaCompetencia;
import com.keisymachado.trayecta.web.dto.Respuestas.CompetenciaDominio;
import com.keisymachado.trayecta.web.dto.Respuestas.EstudianteResumen;
import com.keisymachado.trayecta.web.dto.Respuestas.Meta;
import com.keisymachado.trayecta.web.dto.Respuestas.OpcionDisponible;
import com.keisymachado.trayecta.web.dto.Respuestas.PerfilAfinidad;
import com.keisymachado.trayecta.web.dto.Respuestas.Progreso;
import com.keisymachado.trayecta.web.dto.Respuestas.Recomendacion;
import com.keisymachado.trayecta.web.dto.Respuestas.Ruta;
import com.keisymachado.trayecta.web.dto.Respuestas.Simulacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

/** Arma lo que ve el estudiante: su ruta, su meta, recomendaciones y simulaciones. */
@Service
@Transactional(readOnly = true)
public class RutaServicio {

    /** Desde este semestre la afinidad ya dice algo; antes casi todos los perfiles empatan. */
    private static final int SEMESTRE_SENAL_CLARA = 5;
    private static final int MAX_RECOMENDACIONES = 5;

    private final EstudianteRepositorio estudiantes;
    private final RegistroHistorialRepositorio historial;
    private final AsignaturaRepositorio asignaturas;
    private final ProgramaRepositorio programas;
    private final ModeloServicio modelo;

    public RutaServicio(EstudianteRepositorio estudiantes, RegistroHistorialRepositorio historial,
                        AsignaturaRepositorio asignaturas, ProgramaRepositorio programas, ModeloServicio modelo) {
        this.estudiantes = estudiantes;
        this.historial = historial;
        this.asignaturas = asignaturas;
        this.programas = programas;
        this.modelo = modelo;
    }

    public List<EstudianteResumen> listar(String programaId, int semestre) {
        return estudiantes.findByProgramaIdAndSemestreActualOrderByIdAsc(programaId, semestre).stream()
                .map(e -> new EstudianteResumen(e.getId(), e.getProgramaId(), e.getSemestreActual()))
                .toList();
    }

    public Ruta ruta(String estudianteId) {
        Estudiante e = buscar(estudianteId);
        Programa programa = programas.findById(e.getProgramaId()).orElseThrow();
        List<RegistroHistorial> registros = historial.findByEstudianteId(estudianteId);
        List<Asignatura> plan = asignaturas.findByProgramaIdOrderByNivelAscOrdenAsc(e.getProgramaId());

        Map<String, Double> dominio = modelo.dominio(registros);
        List<PerfilAfinidad> perfiles = afinidadesConNombre(dominio, e.getProgramaId());
        String masAfin = perfiles.get(0).perfilId();

        List<CompetenciaDominio> competencias = modelo.todasLasCompetencias().stream()
                .map(c -> new CompetenciaDominio(c.getId(), c.getNombre(), c.getGrupo(), dominio.getOrDefault(c.getId(), 0.0)))
                .toList();

        List<Double> notas = registros.stream().map(RegistroHistorial::getNota).filter(n -> n != null).toList();
        Double promedio = notas.isEmpty() ? null
                : Math.round(notas.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 100) / 100.0;
        int reprobadas = (int) registros.stream().filter(r -> r.getEstado() == EstadoRegistro.REPROBADO).count();
        int complementaria = (int) registros.stream()
                .filter(r -> r.getTipoItem() == TipoItem.OPORTUNIDAD && r.getEstado() == EstadoRegistro.APROBADO)
                .map(r -> modelo.oportunidad(r.getItemId()))
                .filter(o -> o != null && o.getTipo() != TipoOportunidad.ELECTIVA)
                .count();

        return new Ruta(e.getId(), e.getProgramaId(), programa.getNombre(), e.getSemestreActual(),
                programa.getSemestres(), e.getCohorte(), progreso(plan, registros), promedio, reprobadas,
                complementaria, e.getPerfilInteres(), masAfin, aviso(e, perfiles), perfiles, competencias,
                pendientes(plan, registros, e.getSemestreActual()), programa.getSigla().startsWith("TDS"));
    }

    public Meta meta(String estudianteId, String perfilId) {
        Estudiante e = buscar(estudianteId);
        Perfil perfil = modelo.perfilesDelPrograma(e.getProgramaId()).stream()
                .filter(p -> p.getId().equals(perfilId)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("El perfil " + perfilId + " no es de este programa"));
        List<RegistroHistorial> registros = historial.findByEstudianteId(estudianteId);
        Collection<ItemAprobado> aprobados = ModeloServicio.aprobados(registros);
        Map<String, Double> dominio = modelo.dominio(registros);
        List<Requisito> requisitos = modelo.requisitos(perfilId);

        List<BrechaCompetencia> brechas = new ArrayList<>();
        for (Brecha b : MotorCompetencias.brechas(dominio, requisitos)) {
            brechas.add(new BrechaCompetencia(b.competenciaId(), modelo.competencia(b.competenciaId()).getNombre(),
                    b.requerido(), b.actual(), b.falta(), b.peso()));
        }

        List<Recomendacion> recomendaciones = new ArrayList<>();
        for (Oportunidad o : candidatas(e, registros)) {
            double ganancia = MotorCompetencias.ganancia(aprobados, itemSimulado(o), modelo.aportesPorItem(), requisitos);
            if (ganancia > 0.0005) {
                recomendaciones.add(new Recomendacion(o.getId(), o.getNombre(), o.getTipo().name(), o.getCreditos(),
                        ganancia, competenciasQueCierra(o, dominio, requisitos)));
            }
        }
        recomendaciones.sort(Comparator.comparingDouble(Recomendacion::ganancia).reversed());

        return new Meta(perfil.getId(), perfil.getNombre(), perfil.getDescripcionOficial(),
                MotorCompetencias.afinidad(dominio, requisitos), brechas,
                recomendaciones.subList(0, Math.min(MAX_RECOMENDACIONES, recomendaciones.size())));
    }

    public List<OpcionDisponible> opciones(String estudianteId) {
        Estudiante e = buscar(estudianteId);
        return candidatas(e, historial.findByEstudianteId(estudianteId)).stream()
                .sorted(Comparator.comparing((Oportunidad o) -> o.getTipo()).thenComparing(Oportunidad::getNombre))
                .map(o -> new OpcionDisponible(o.getId(), o.getNombre(), o.getTipo().name(), o.getCreditos()))
                .toList();
    }

    public Simulacion simular(String estudianteId, List<String> oportunidadIds) {
        Estudiante e = buscar(estudianteId);
        List<RegistroHistorial> registros = historial.findByEstudianteId(estudianteId);
        List<ItemAprobado> conSimulados = new ArrayList<>(ModeloServicio.aprobados(registros));
        int electivasEscogidas = 0;
        for (String id : oportunidadIds) {
            Oportunidad o = modelo.oportunidad(id);
            if (o == null) {
                throw new NoSuchElementException("No existe la oportunidad " + id);
            }
            if (o.getTipo() == TipoOportunidad.ELECTIVA) {
                electivasEscogidas++;
            }
            conSimulados.add(itemSimulado(o));
        }
        Map<String, Double> antes = modelo.dominio(registros);
        Map<String, Double> despues = MotorCompetencias.dominio(conSimulados, modelo.aportesPorItem());
        int pendientes = electivasPendientes(registros, asignaturas.findByProgramaIdOrderByNivelAscOrdenAsc(e.getProgramaId()));
        return new Simulacion(oportunidadIds,
                ordenarPorPerfil(afinidadesConNombre(antes, e.getProgramaId())),
                ordenarPorPerfil(afinidadesConNombre(despues, e.getProgramaId())),
                pendientes, electivasEscogidas > pendientes);
    }

    // ---------- ayudas ----------

    private Estudiante buscar(String id) {
        return estudiantes.findById(id).orElseThrow(() -> new NoSuchElementException("No existe el estudiante " + id));
    }

    private List<PerfilAfinidad> afinidadesConNombre(Map<String, Double> dominio, String programaId) {
        Map<String, String> nombres = modelo.perfilesDelPrograma(programaId).stream()
                .collect(Collectors.toMap(Perfil::getId, Perfil::getNombre));
        List<PerfilAfinidad> lista = new ArrayList<>();
        for (AfinidadPerfil a : MotorCompetencias.afinidades(dominio, modelo.requisitosDelPrograma(programaId))) {
            lista.add(new PerfilAfinidad(a.perfilId(), nombres.get(a.perfilId()), a.afinidad()));
        }
        return lista;
    }

    private static List<PerfilAfinidad> ordenarPorPerfil(List<PerfilAfinidad> lista) {
        return lista.stream().sorted(Comparator.comparing(PerfilAfinidad::perfilId)).toList();
    }

    private String aviso(Estudiante e, List<PerfilAfinidad> perfiles) {
        if (e.getSemestreActual() < SEMESTRE_SENAL_CLARA) {
            return null;
        }
        if (e.getPerfilInteres() == null) {
            return "Aún no has definido qué perfil te interesa. Te mostramos al que más se parece tu trayectoria.";
        }
        PerfilAfinidad primero = perfiles.get(0);
        if (!primero.perfilId().equals(e.getPerfilInteres())) {
            PerfilAfinidad interes = perfiles.stream().filter(p -> p.perfilId().equals(e.getPerfilInteres()))
                    .findFirst().orElse(null);
            if (interes != null && primero.afinidad() - interes.afinidad() >= 0.05) {
                return "Dijiste que te interesa " + interes.nombre() + ", pero hoy tu trayectoria se parece más a "
                        + primero.nombre() + ". No es un error: es una conversación para tener con tu consejero académico.";
            }
        }
        return null;
    }

    /** Las electivas cuentan por el espacio del plan que llenan, no por sus propios créditos. */
    private Progreso progreso(List<Asignatura> plan, List<RegistroHistorial> registros) {
        int total = plan.stream().mapToInt(Asignatura::getCreditos).sum();
        Set<String> aprobadas = idsAprobados(registros);
        Set<String> espaciosLlenos = espaciosLlenos(registros);
        int aprobados = plan.stream()
                .filter(a -> a.isEspacioGenerico() ? espaciosLlenos.contains(a.getId()) : aprobadas.contains(a.getId()))
                .mapToInt(Asignatura::getCreditos).sum();
        return new Progreso(aprobados, total, total == 0 ? 0 : (double) aprobados / total);
    }

    private List<AsignaturaPendiente> pendientes(List<Asignatura> plan, List<RegistroHistorial> registros, int semestre) {
        Set<String> aprobadas = idsAprobados(registros);
        Set<String> espaciosLlenos = espaciosLlenos(registros);
        Set<String> reprobadas = registros.stream().filter(r -> r.getEstado() == EstadoRegistro.REPROBADO)
                .map(RegistroHistorial::getItemId).collect(Collectors.toSet());
        Map<String, List<AporteCompetencia>> aportes = modelo.aportesPorItem();

        List<AsignaturaPendiente> lista = new ArrayList<>();
        for (Asignatura a : plan) {
            boolean cumplida = a.isEspacioGenerico() ? espaciosLlenos.contains(a.getId()) : aprobadas.contains(a.getId());
            if (cumplida) {
                continue;
            }
            String estado;
            if (reprobadas.contains(a.getId())) {
                estado = "REPETIR";
            } else if (a.getNivel() < semestre) {
                estado = "REZAGADA";
            } else {
                estado = "PENDIENTE";
            }
            List<String> desarrolla = a.isEspacioGenerico()
                    ? List.of("Según la electiva que escojas")
                    : aportes.getOrDefault(a.getId(), List.of()).stream()
                    .sorted(Comparator.comparingInt(AporteCompetencia::nivel).reversed())
                    .map(ap -> modelo.competencia(ap.competenciaId()).getNombre()).toList();
            lista.add(new AsignaturaPendiente(a.getId(), a.getNombre(), a.getNivel(), a.getCreditos(), estado, desarrolla));
        }
        return lista;
    }

    /** Electivas, cursos y certificaciones que el estudiante todavía puede tomar. */
    private List<Oportunidad> candidatas(Estudiante e, List<RegistroHistorial> registros) {
        String sigla = programas.findById(e.getProgramaId()).orElseThrow().getSigla();
        Set<String> tomadas = idsAprobados(registros);
        boolean quedanElectivas = electivasPendientes(registros,
                asignaturas.findByProgramaIdOrderByNivelAscOrdenAsc(e.getProgramaId())) > 0;
        return modelo.todasLasOportunidades().stream()
                .filter(o -> o.aplicaA(sigla))
                .filter(o -> !tomadas.contains(o.getId()))
                .filter(o -> o.getNivelMinimo() <= e.getSemestreActual() + 1)
                .filter(o -> o.getTipo() != TipoOportunidad.ELECTIVA || quedanElectivas)
                .toList();
    }

    /** Cuántas electivas de 2 créditos le faltan para llenar los espacios genéricos del plan. */
    private int electivasPendientes(List<RegistroHistorial> registros, List<Asignatura> plan) {
        Set<String> llenos = espaciosLlenos(registros);
        return plan.stream().filter(Asignatura::isEspacioGenerico).filter(a -> !llenos.contains(a.getId()))
                .mapToInt(a -> Math.max(1, a.getCreditos() / 2)).sum();
    }

    private static ItemAprobado itemSimulado(Oportunidad o) {
        return new ItemAprobado(o.getId(), o.getTipo().tieneNota() ? MotorCompetencias.NOTA_SIMULADA : null);
    }

    private List<String> competenciasQueCierra(Oportunidad o, Map<String, Double> dominio, List<Requisito> requisitos) {
        Set<String> conBrecha = new HashSet<>();
        for (Requisito r : requisitos) {
            if (dominio.getOrDefault(r.competenciaId(), 0.0) < r.dominioRequerido()) {
                conBrecha.add(r.competenciaId());
            }
        }
        return modelo.aportesPorItem().getOrDefault(o.getId(), List.of()).stream()
                .sorted(Comparator.comparingInt(AporteCompetencia::nivel).reversed())
                .map(AporteCompetencia::competenciaId)
                .filter(conBrecha::contains)
                .map(modelo::competencia).map(Competencia::getNombre).toList();
    }

    private static Set<String> idsAprobados(List<RegistroHistorial> registros) {
        return registros.stream().filter(r -> r.getEstado() == EstadoRegistro.APROBADO)
                .map(RegistroHistorial::getItemId).collect(Collectors.toSet());
    }

    private static Set<String> espaciosLlenos(List<RegistroHistorial> registros) {
        return registros.stream().filter(r -> r.getEstado() == EstadoRegistro.APROBADO && r.getEspacioId() != null)
                .map(RegistroHistorial::getEspacioId).collect(Collectors.toSet());
    }
}
