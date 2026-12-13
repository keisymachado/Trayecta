package com.keisymachado.trayecta.web;

import com.keisymachado.trayecta.servicio.ArticulacionServicio;
import com.keisymachado.trayecta.servicio.RutaServicio;
import com.keisymachado.trayecta.web.dto.Respuestas.Articulacion;
import com.keisymachado.trayecta.web.dto.Respuestas.EstudianteResumen;
import com.keisymachado.trayecta.web.dto.Respuestas.Meta;
import com.keisymachado.trayecta.web.dto.Respuestas.OpcionDisponible;
import com.keisymachado.trayecta.web.dto.Respuestas.Ruta;
import com.keisymachado.trayecta.web.dto.Respuestas.Simulacion;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/estudiantes")
@Tag(name = "Estudiante", description = "La ruta académica de un estudiante")
public class EstudianteControlador {

    private final RutaServicio rutas;
    private final ArticulacionServicio articulacion;

    public EstudianteControlador(RutaServicio rutas, ArticulacionServicio articulacion) {
        this.rutas = rutas;
        this.articulacion = articulacion;
    }

    @GetMapping
    @Operation(summary = "Estudiantes de un programa y semestre (para escoger uno en la demo)")
    public List<EstudianteResumen> listar(@RequestParam String programa, @RequestParam int semestre) {
        return rutas.listar(programa, semestre);
    }

    @GetMapping("/{id}/ruta")
    @Operation(summary = "Progreso, competencias, afinidad con cada perfil y lo que le falta del plan")
    public Ruta ruta(@PathVariable String id) {
        return rutas.ruta(id);
    }

    @GetMapping("/{id}/meta/{perfilId}")
    @Operation(summary = "Brechas y recomendaciones para llegar a un perfil")
    public Meta meta(@PathVariable String id, @PathVariable String perfilId) {
        return rutas.meta(id, perfilId);
    }

    @GetMapping("/{id}/opciones")
    @Operation(summary = "Electivas, cursos y certificaciones que puede tomar ahora")
    public List<OpcionDisponible> opciones(@PathVariable String id) {
        return rutas.opciones(id);
    }

    @PostMapping("/{id}/simulacion")
    @Operation(summary = "¿Y si tomo...? Afinidad antes y después de aprobar las opciones escogidas")
    public Simulacion simular(@PathVariable String id, @Valid @RequestBody PedidoSimulacion pedido) {
        return rutas.simular(id, pedido.oportunidades());
    }

    @GetMapping("/{id}/articulacion")
    @Operation(summary = "Coincidencias de la Tecnología en Desarrollo de Software con la Ingeniería de Sistemas")
    public Articulacion articulacion(@PathVariable String id) {
        return articulacion.paraEstudiante(id);
    }

    public record PedidoSimulacion(@NotEmpty @Size(max = 10) List<String> oportunidades) {
    }
}
