package com.keisymachado.trayecta.servicio;

import com.keisymachado.trayecta.dominio.Asignatura;
import com.keisymachado.trayecta.dominio.Programa;
import com.keisymachado.trayecta.repositorio.AsignaturaRepositorio;
import com.keisymachado.trayecta.repositorio.ProgramaRepositorio;
import com.keisymachado.trayecta.web.dto.Respuestas.AsignaturaPlan;
import com.keisymachado.trayecta.web.dto.Respuestas.ConteoFacultad;
import com.keisymachado.trayecta.web.dto.Respuestas.PlanPrograma;
import com.keisymachado.trayecta.web.dto.Respuestas.ProgramaResumen;
import com.keisymachado.trayecta.web.dto.Respuestas.ResultadoBusqueda;
import com.keisymachado.trayecta.web.dto.Respuestas.ResumenCatalogo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** La oferta completa: los 37 planes de pregrado, tecnología y técnico laboral. */
@Service
@Transactional(readOnly = true)
public class CatalogoServicio {

    private static final int MINIMO_CARACTERES_BUSQUEDA = 3;
    private static final int MAXIMO_RESULTADOS = 200;

    private final ProgramaRepositorio programas;
    private final AsignaturaRepositorio asignaturas;

    public CatalogoServicio(ProgramaRepositorio programas, AsignaturaRepositorio asignaturas) {
        this.programas = programas;
        this.asignaturas = asignaturas;
    }

    public List<ProgramaResumen> programas(String facultad, String nivelFormacion) {
        return programas.findAllByOrderByFacultadAscNombreAscSedeAsc().stream()
                .filter(p -> facultad == null || facultad.isBlank() || p.getFacultad().equalsIgnoreCase(facultad))
                .filter(p -> nivelFormacion == null || nivelFormacion.isBlank()
                        || p.getNivelFormacion().equalsIgnoreCase(nivelFormacion))
                .map(CatalogoServicio::resumen)
                .toList();
    }

    public PlanPrograma plan(String programaId) {
        Programa p = programas.findById(programaId)
                .orElseThrow(() -> new NoSuchElementException("No existe el programa " + programaId));
        List<AsignaturaPlan> lista = asignaturas.findByProgramaIdOrderByNivelAscOrdenAsc(programaId).stream()
                .map(a -> new AsignaturaPlan(a.getId(), a.getNivel(), a.getNombre(), a.getCreditos(), a.isEspacioGenerico()))
                .toList();
        return new PlanPrograma(resumen(p), lista);
    }

    public List<ResultadoBusqueda> buscar(String texto) {
        if (texto == null || texto.trim().length() < MINIMO_CARACTERES_BUSQUEDA) {
            throw new IllegalArgumentException("Escribe al menos " + MINIMO_CARACTERES_BUSQUEDA + " letras para buscar");
        }
        return asignaturas.findByNombreContainingIgnoreCaseOrderByProgramaIdAscNivelAsc(texto.trim()).stream()
                .limit(MAXIMO_RESULTADOS)
                .map(a -> new ResultadoBusqueda(a.getId(), a.getNombre(), a.getNivel(), a.getCreditos(),
                        a.getPrograma().getId(), a.getPrograma().getNombre(), a.getPrograma().getSede(),
                        a.getPrograma().getFacultad()))
                .toList();
    }

    public ResumenCatalogo resumen() {
        List<Programa> todos = programas.findAll();
        List<Asignatura> todas = asignaturas.findAll();
        Map<String, List<Asignatura>> porPrograma = todas.stream()
                .collect(Collectors.groupingBy(a -> a.getPrograma().getId()));

        Map<String, int[]> porFacultad = new TreeMap<>();
        for (Programa p : todos) {
            int[] c = porFacultad.computeIfAbsent(p.getFacultad(), f -> new int[3]);
            List<Asignatura> suyas = porPrograma.getOrDefault(p.getId(), List.of());
            c[0]++;
            c[1] += suyas.size();
            c[2] += (int) suyas.stream().filter(Asignatura::isEspacioGenerico).count();
        }
        List<ConteoFacultad> conteos = new ArrayList<>();
        porFacultad.forEach((f, c) -> conteos.add(new ConteoFacultad(f, c[0], c[1], c[2])));

        List<Asignatura> genericas = todas.stream().filter(Asignatura::isEspacioGenerico).toList();
        return new ResumenCatalogo(todos.size(),
                (int) todos.stream().map(p -> p.getNombre().toLowerCase()).distinct().count(),
                porFacultad.size(), todas.size(), genericas.size(),
                genericas.stream().mapToInt(Asignatura::getCreditos).sum(), conteos);
    }

    private static ProgramaResumen resumen(Programa p) {
        return new ProgramaResumen(p.getId(), p.getSigla(), p.getNombre(), p.getFacultad(), p.getNivelFormacion(),
                p.getModalidad(), p.getSede(), p.getSnies(), p.getSemestres(), p.getCreditosDeclarados(),
                p.getAsignaturas(), p.getEspaciosGenericos(), p.getInformacionActualizada(), p.isPiloto(),
                Objects.equals(p.getCreditosDeclarados(), p.getCreditosExtraidos()));
    }
}
