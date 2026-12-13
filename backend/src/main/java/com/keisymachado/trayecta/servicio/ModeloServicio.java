package com.keisymachado.trayecta.servicio;

import com.keisymachado.trayecta.dominio.Aporte;
import com.keisymachado.trayecta.dominio.Competencia;
import com.keisymachado.trayecta.dominio.EstadoRegistro;
import com.keisymachado.trayecta.dominio.Oportunidad;
import com.keisymachado.trayecta.dominio.Perfil;
import com.keisymachado.trayecta.dominio.RegistroHistorial;
import com.keisymachado.trayecta.dominio.RequisitoPerfil;
import com.keisymachado.trayecta.motor.AporteCompetencia;
import com.keisymachado.trayecta.motor.ItemAprobado;
import com.keisymachado.trayecta.motor.MotorCompetencias;
import com.keisymachado.trayecta.motor.Requisito;
import com.keisymachado.trayecta.repositorio.AporteRepositorio;
import com.keisymachado.trayecta.repositorio.CompetenciaRepositorio;
import com.keisymachado.trayecta.repositorio.OportunidadRepositorio;
import com.keisymachado.trayecta.repositorio.PerfilRepositorio;
import com.keisymachado.trayecta.repositorio.RequisitoPerfilRepositorio;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Prepara lo que necesita el motor: qué aporta cada ítem, qué pide cada perfil y
 * los nombres. Estos datos no cambian mientras la app corre, así que se leen una
 * vez de la base y se guardan en memoria.
 */
@Service
public class ModeloServicio {

    private final AporteRepositorio aportes;
    private final RequisitoPerfilRepositorio requisitos;
    private final PerfilRepositorio perfiles;
    private final CompetenciaRepositorio competencias;
    private final OportunidadRepositorio oportunidades;

    private volatile Map<String, List<AporteCompetencia>> aportesPorItem;
    private volatile Map<String, List<Requisito>> requisitosPorPerfil;
    private volatile Map<String, Competencia> competenciasPorId;
    private volatile Map<String, Oportunidad> oportunidadesPorId;

    public ModeloServicio(AporteRepositorio aportes, RequisitoPerfilRepositorio requisitos,
                          PerfilRepositorio perfiles, CompetenciaRepositorio competencias,
                          OportunidadRepositorio oportunidades) {
        this.aportes = aportes;
        this.requisitos = requisitos;
        this.perfiles = perfiles;
        this.competencias = competencias;
        this.oportunidades = oportunidades;
    }

    public Map<String, List<AporteCompetencia>> aportesPorItem() {
        if (aportesPorItem == null) {
            aportesPorItem = aportes.findAll().stream().collect(Collectors.groupingBy(Aporte::getItemId,
                    Collectors.mapping(a -> new AporteCompetencia(a.getCompetenciaId(), a.getNivel()), Collectors.toList())));
        }
        return aportesPorItem;
    }

    public List<Requisito> requisitos(String perfilId) {
        if (requisitosPorPerfil == null) {
            requisitosPorPerfil = requisitos.findAll().stream().collect(Collectors.groupingBy(RequisitoPerfil::getPerfilId,
                    Collectors.mapping(r -> new Requisito(r.getCompetenciaId(), r.getDominioRequerido(), r.getPeso()),
                            Collectors.toList())));
        }
        return requisitosPorPerfil.getOrDefault(perfilId, List.of());
    }

    /** Requisitos de los perfiles de un programa, en orden estable. */
    public Map<String, List<Requisito>> requisitosDelPrograma(String programaId) {
        Map<String, List<Requisito>> mapa = new LinkedHashMap<>();
        for (Perfil p : perfiles.findByProgramaIdOrderByIdAsc(programaId)) {
            mapa.put(p.getId(), requisitos(p.getId()));
        }
        return mapa;
    }

    public List<Perfil> perfilesDelPrograma(String programaId) {
        return perfiles.findByProgramaIdOrderByIdAsc(programaId);
    }

    public Competencia competencia(String id) {
        if (competenciasPorId == null) {
            competenciasPorId = competencias.findAll().stream()
                    .collect(Collectors.toMap(Competencia::getId, c -> c));
        }
        return competenciasPorId.get(id);
    }

    public List<Competencia> todasLasCompetencias() {
        competencia("C01");
        return competenciasPorId.values().stream().sorted(Comparator.comparing(Competencia::getId)).toList();
    }

    public Oportunidad oportunidad(String id) {
        if (oportunidadesPorId == null) {
            oportunidadesPorId = oportunidades.findAll().stream()
                    .collect(Collectors.toMap(Oportunidad::getId, o -> o));
        }
        return oportunidadesPorId.get(id);
    }

    public Collection<Oportunidad> todasLasOportunidades() {
        oportunidad("");
        return oportunidadesPorId.values();
    }

    /** El mejor intento aprobado de cada ítem (una materia repetida cuenta una sola vez). */
    public static Collection<ItemAprobado> aprobados(List<RegistroHistorial> historial) {
        Map<String, ItemAprobado> mejor = new HashMap<>();
        for (RegistroHistorial r : historial) {
            if (r.getEstado() != EstadoRegistro.APROBADO) {
                continue;
            }
            ItemAprobado item = new ItemAprobado(r.getItemId(), r.getNota());
            mejor.merge(r.getItemId(), item,
                    (a, b) -> a.factorNota() >= b.factorNota() ? a : b);
        }
        return mejor.values();
    }

    public Map<String, Double> dominio(List<RegistroHistorial> historial) {
        return MotorCompetencias.dominio(aprobados(historial), aportesPorItem());
    }
}
