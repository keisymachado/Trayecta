package com.keisymachado.trayecta.servicio;

import com.keisymachado.trayecta.dominio.Competencia;
import com.keisymachado.trayecta.dominio.Estudiante;
import com.keisymachado.trayecta.dominio.RegistroHistorial;
import com.keisymachado.trayecta.dominio.ResultadoAfinidad;
import com.keisymachado.trayecta.dominio.ResultadoDominio;
import com.keisymachado.trayecta.motor.AfinidadPerfil;
import com.keisymachado.trayecta.motor.MotorCompetencias;
import com.keisymachado.trayecta.repositorio.EstudianteRepositorio;
import com.keisymachado.trayecta.repositorio.RegistroHistorialRepositorio;
import com.keisymachado.trayecta.repositorio.ResultadoAfinidadRepositorio;
import com.keisymachado.trayecta.repositorio.ResultadoDominioRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Calcula y guarda la afinidad y el dominio de todos los estudiantes.
 * Power BI lee estas tablas: así el tablero y la app muestran los mismos números
 * y la lógica vive en un solo lugar (el motor en Java).
 */
@Service
public class ResultadosServicio {

    private static final Logger log = LoggerFactory.getLogger(ResultadosServicio.class);

    private final EstudianteRepositorio estudiantes;
    private final RegistroHistorialRepositorio historial;
    private final ResultadoAfinidadRepositorio afinidades;
    private final ResultadoDominioRepositorio dominios;
    private final ModeloServicio modelo;

    public ResultadosServicio(EstudianteRepositorio estudiantes, RegistroHistorialRepositorio historial,
                              ResultadoAfinidadRepositorio afinidades, ResultadoDominioRepositorio dominios,
                              ModeloServicio modelo) {
        this.estudiantes = estudiantes;
        this.historial = historial;
        this.afinidades = afinidades;
        this.dominios = dominios;
        this.modelo = modelo;
    }

    @Transactional
    public void recalcularTodo() {
        afinidades.deleteAllInBatch();
        dominios.deleteAllInBatch();
        Map<String, List<RegistroHistorial>> porEstudiante = historial.findAll().stream()
                .collect(Collectors.groupingBy(RegistroHistorial::getEstudianteId));
        List<Competencia> competencias = modelo.todasLasCompetencias();

        List<ResultadoAfinidad> filasAfinidad = new ArrayList<>();
        List<ResultadoDominio> filasDominio = new ArrayList<>();
        for (Estudiante e : estudiantes.findAll()) {
            Map<String, Double> dominio = modelo.dominio(porEstudiante.getOrDefault(e.getId(), List.of()));
            for (Competencia c : competencias) {
                filasDominio.add(new ResultadoDominio(e.getId(), c.getId(), dominio.getOrDefault(c.getId(), 0.0)));
            }
            List<AfinidadPerfil> lista = MotorCompetencias.afinidades(dominio,
                    modelo.requisitosDelPrograma(e.getProgramaId()));
            for (int i = 0; i < lista.size(); i++) {
                AfinidadPerfil a = lista.get(i);
                filasAfinidad.add(new ResultadoAfinidad(e.getId(), a.perfilId(), a.afinidad(), i == 0));
            }
        }
        afinidades.saveAll(filasAfinidad);
        dominios.saveAll(filasDominio);
        log.info("Resultados calculados: {} filas de afinidad y {} de dominio",
                filasAfinidad.size(), filasDominio.size());
    }
}
