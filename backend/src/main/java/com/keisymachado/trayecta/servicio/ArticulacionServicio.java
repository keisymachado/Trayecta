package com.keisymachado.trayecta.servicio;

import com.keisymachado.trayecta.dominio.Asignatura;
import com.keisymachado.trayecta.dominio.EstadoRegistro;
import com.keisymachado.trayecta.dominio.Estudiante;
import com.keisymachado.trayecta.dominio.Equivalencia;
import com.keisymachado.trayecta.dominio.Programa;
import com.keisymachado.trayecta.dominio.RegistroHistorial;
import com.keisymachado.trayecta.repositorio.AsignaturaRepositorio;
import com.keisymachado.trayecta.repositorio.EquivalenciaRepositorio;
import com.keisymachado.trayecta.repositorio.EstudianteRepositorio;
import com.keisymachado.trayecta.repositorio.ProgramaRepositorio;
import com.keisymachado.trayecta.repositorio.RegistroHistorialRepositorio;
import com.keisymachado.trayecta.web.dto.Respuestas.Articulacion;
import com.keisymachado.trayecta.web.dto.Respuestas.AsignaturaPlan;
import com.keisymachado.trayecta.web.dto.Respuestas.Coincidencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ruta de la Tecnología en Desarrollo de Software a la Ingeniería de Sistemas:
 * qué materias del tecnólogo coinciden con la ingeniería y cuáles le faltarían.
 * Muestra coincidencias, no homologaciones: esas las decide la Universidad.
 */
@Service
@Transactional(readOnly = true)
public class ArticulacionServicio {

    static final String PROGRAMA_ORIGEN = "tecnologia-en-desarrollo-de-software-presencial-medellin";
    static final String PROGRAMA_DESTINO = "ingenieria-de-sistemas-presencial-medellin";

    private final EstudianteRepositorio estudiantes;
    private final RegistroHistorialRepositorio historial;
    private final EquivalenciaRepositorio equivalencias;
    private final AsignaturaRepositorio asignaturas;
    private final ProgramaRepositorio programas;

    public ArticulacionServicio(EstudianteRepositorio estudiantes, RegistroHistorialRepositorio historial,
                                EquivalenciaRepositorio equivalencias, AsignaturaRepositorio asignaturas,
                                ProgramaRepositorio programas) {
        this.estudiantes = estudiantes;
        this.historial = historial;
        this.equivalencias = equivalencias;
        this.asignaturas = asignaturas;
        this.programas = programas;
    }

    public Articulacion paraEstudiante(String estudianteId) {
        Estudiante e = estudiantes.findById(estudianteId)
                .orElseThrow(() -> new NoSuchElementException("No existe el estudiante " + estudianteId));
        if (!PROGRAMA_ORIGEN.equals(e.getProgramaId())) {
            throw new IllegalArgumentException("La ruta de articulación es para estudiantes de la Tecnología en Desarrollo de Software");
        }
        Set<String> aprobadas = historial.findByEstudianteId(estudianteId).stream()
                .filter(r -> r.getEstado() == EstadoRegistro.APROBADO)
                .map(RegistroHistorial::getItemId).collect(Collectors.toSet());

        List<Asignatura> planOrigen = asignaturas.findByProgramaIdOrderByNivelAscOrdenAsc(PROGRAMA_ORIGEN);
        List<Asignatura> planDestino = asignaturas.findByProgramaIdOrderByNivelAscOrdenAsc(PROGRAMA_DESTINO);
        Map<String, Asignatura> origen = planOrigen.stream().collect(Collectors.toMap(Asignatura::getId, Function.identity()));
        Map<String, Asignatura> destino = planDestino.stream().collect(Collectors.toMap(Asignatura::getId, Function.identity()));

        List<Coincidencia> coincidencias = new ArrayList<>();
        int creditosAprobados = 0;
        Set<String> destinosCubiertos = new HashSet<>();
        for (Equivalencia eq : equivalencias.findAllByOrderByOrigenIdAsc()) {
            Asignatura o = origen.get(eq.getOrigenId());
            Asignatura d = destino.get(eq.getDestinoId());
            boolean aprobada = aprobadas.contains(eq.getOrigenId());
            if (aprobada) {
                creditosAprobados += d.getCreditos();
                destinosCubiertos.add(d.getId());
            }
            coincidencias.add(new Coincidencia(o.getId(), o.getNombre(), d.getId(), d.getNombre(), d.getNivel(),
                    d.getCreditos(), eq.getTipo(), aprobada));
        }

        List<AsignaturaPlan> faltarian = planDestino.stream()
                .filter(a -> !destinosCubiertos.contains(a.getId()))
                .map(a -> new AsignaturaPlan(a.getId(), a.getNivel(), a.getNombre(), a.getCreditos(), a.isEspacioGenerico()))
                .toList();

        Programa p1 = programas.findById(PROGRAMA_ORIGEN).orElseThrow();
        Programa p2 = programas.findById(PROGRAMA_DESTINO).orElseThrow();
        int creditosDestino = planDestino.stream().mapToInt(Asignatura::getCreditos).sum();
        return new Articulacion(estudianteId, p1.getNombre(), p2.getNombre(), coincidencias, creditosAprobados,
                creditosDestino, faltarian,
                "Estas son coincidencias entre los dos planes oficiales. La homologación real la decide la Universidad.");
    }
}
