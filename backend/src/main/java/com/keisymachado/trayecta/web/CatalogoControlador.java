package com.keisymachado.trayecta.web;

import com.keisymachado.trayecta.servicio.CatalogoServicio;
import com.keisymachado.trayecta.web.dto.Respuestas.PlanPrograma;
import com.keisymachado.trayecta.web.dto.Respuestas.ProgramaResumen;
import com.keisymachado.trayecta.web.dto.Respuestas.ResultadoBusqueda;
import com.keisymachado.trayecta.web.dto.Respuestas.ResumenCatalogo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Catálogo", description = "Planes de estudio oficiales de pregrado, tecnología y técnico laboral")
public class CatalogoControlador {

    private final CatalogoServicio catalogo;

    public CatalogoControlador(CatalogoServicio catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/catalogo/resumen")
    @Operation(summary = "Cifras generales de la oferta")
    public ResumenCatalogo resumen() {
        return catalogo.resumen();
    }

    @GetMapping("/programas")
    @Operation(summary = "Programas, con filtros opcionales por facultad y nivel de formación")
    public List<ProgramaResumen> programas(@RequestParam(required = false) String facultad,
                                           @RequestParam(required = false) String nivel) {
        return catalogo.programas(facultad, nivel);
    }

    @GetMapping("/programas/{id}/plan")
    @Operation(summary = "Plan de estudios completo de un programa")
    public PlanPrograma plan(@PathVariable String id) {
        return catalogo.plan(id);
    }

    @GetMapping("/asignaturas")
    @Operation(summary = "Busca una asignatura por nombre en todos los programas")
    public List<ResultadoBusqueda> buscar(@RequestParam("q") String texto) {
        return catalogo.buscar(texto);
    }
}
