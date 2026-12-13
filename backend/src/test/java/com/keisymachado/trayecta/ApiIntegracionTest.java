package com.keisymachado.trayecta;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Arranca la app completa con una base en memoria y los CSV reales del proyecto. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegracionTest {

    private static final String SISTEMAS = "ingenieria-de-sistemas-presencial-medellin";

    @Autowired
    private MockMvc mvc;

    @Test
    void elCatalogoTieneLos37Programas() throws Exception {
        mvc.perform(get("/api/catalogo/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ofertas").value(37))
                .andExpect(jsonPath("$.facultades").value(6));
    }

    @Test
    void elPlanDeSistemasSuma150Creditos() throws Exception {
        mvc.perform(get("/api/programas/" + SISTEMAS + "/plan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programa.creditos").value(150))
                .andExpect(jsonPath("$.asignaturas", hasSize(53)));
    }

    @Test
    void laBusquedaEncuentraInglesEnVariosProgramas() throws Exception {
        mvc.perform(get("/api/asignaturas").param("q", "inglés"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(10)));
    }

    @Test
    void laBusquedaPideAlMenosTresLetras() throws Exception {
        mvc.perform(get("/api/asignaturas").param("q", "in"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void laRutaDeUnEstudianteTraeSusPerfilesOficiales() throws Exception {
        mvc.perform(get("/api/estudiantes/EST-0002/ruta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfiles", hasSize(5)))
                .andExpect(jsonPath("$.progreso.porcentaje", lessThanOrEqualTo(1.0)));
    }

    @Test
    void laMetaTraeBrechasYRecomendaciones() throws Exception {
        mvc.perform(get("/api/estudiantes/EST-0002/meta/IS-DAT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brechas", hasSize(5)))
                .andExpect(jsonPath("$.recomendaciones.length()", lessThanOrEqualTo(5)));
    }

    @Test
    void unPerfilDeOtroProgramaDa404() throws Exception {
        mvc.perform(get("/api/estudiantes/EST-0002/meta/TDS-QA"))
                .andExpect(status().isNotFound());
    }

    @Test
    void laSimulacionDevuelveAntesYDespues() throws Exception {
        mvc.perform(post("/api/estudiantes/EST-0002/simulacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oportunidades\":[\"EL02\",\"CE02\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.antes", hasSize(5)))
                .andExpect(jsonPath("$.despues", hasSize(5)));
    }

    @Test
    void laArticulacionSoloEsParaTecnologos() throws Exception {
        mvc.perform(get("/api/estudiantes/EST-0002/articulacion"))
                .andExpect(status().isBadRequest());
    }
}
