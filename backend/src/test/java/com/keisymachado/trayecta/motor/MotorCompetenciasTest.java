package com.keisymachado.trayecta.motor;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotorCompetenciasTest {

    private static final Map<String, List<AporteCompetencia>> APORTES = Map.of(
            "BD1", List.of(new AporteCompetencia("SQL", 3)),
            "BD2", List.of(new AporteCompetencia("SQL", 3)),
            "EST", List.of(new AporteCompetencia("ESTADISTICA", 3), new AporteCompetencia("VISUAL", 1)),
            "PBI", List.of(new AporteCompetencia("VISUAL", 3)));

    private static final List<Requisito> ANALISTA = List.of(
            new Requisito("SQL", 0.8, 4),
            new Requisito("ESTADISTICA", 0.9, 5),
            new Requisito("VISUAL", 0.9, 5));

    @Test
    void unCursoNivel3ConCincoDaUnCuartoDeDominio() {
        Map<String, Double> dominio = MotorCompetencias.dominio(List.of(new ItemAprobado("BD1", 5.0)), APORTES);
        assertEquals(3.0 / MotorCompetencias.PUNTOS_DOMINIO, dominio.get("SQL"), 1e-9);
    }

    @Test
    void laNotaPesa() {
        double conTres = MotorCompetencias.dominio(List.of(new ItemAprobado("BD1", 3.0)), APORTES).get("SQL");
        double conCinco = MotorCompetencias.dominio(List.of(new ItemAprobado("BD1", 5.0)), APORTES).get("SQL");
        assertTrue(conCinco > conTres);
    }

    @Test
    void elDominioNuncaPasaDeCien() {
        List<ItemAprobado> muchos = List.of(new ItemAprobado("BD1", 5.0), new ItemAprobado("BD2", 5.0),
                new ItemAprobado("BD1", 5.0), new ItemAprobado("BD2", 5.0), new ItemAprobado("BD1", 5.0));
        assertEquals(1.0, MotorCompetencias.dominio(muchos, APORTES).get("SQL"), 1e-9);
    }

    @Test
    void certificacionSinNotaCuentaComoCumplida() {
        Map<String, Double> dominio = MotorCompetencias.dominio(List.of(new ItemAprobado("PBI", null)), APORTES);
        assertEquals(3.0 / MotorCompetencias.PUNTOS_DOMINIO, dominio.get("VISUAL"), 1e-9);
    }

    @Test
    void afinidadEsCeroSinNadaYUnoConTodo() {
        assertEquals(0.0, MotorCompetencias.afinidad(Map.of(), ANALISTA), 1e-9);
        assertEquals(1.0, MotorCompetencias.afinidad(Map.of("SQL", 1.0, "ESTADISTICA", 1.0, "VISUAL", 1.0), ANALISTA), 1e-9);
    }

    @Test
    void tenerDeMasNoSubeLaAfinidad() {
        double justo = MotorCompetencias.afinidad(Map.of("SQL", 0.8), ANALISTA);
        double deMas = MotorCompetencias.afinidad(Map.of("SQL", 1.0), ANALISTA);
        assertEquals(justo, deMas, 1e-9);
    }

    @Test
    void afinidadPonderaPorImportancia() {
        // SQL completo (peso 4 de 14) = 4/14
        assertEquals(4.0 / 14.0, MotorCompetencias.afinidad(Map.of("SQL", 0.8), ANALISTA), 1e-9);
    }

    @Test
    void lasBrechasVanDeMayorAMenor() {
        List<Brecha> brechas = MotorCompetencias.brechas(Map.of("SQL", 0.8, "ESTADISTICA", 0.5), ANALISTA);
        assertEquals("VISUAL", brechas.get(0).competenciaId());
        assertEquals(0.0, brechas.get(2).falta(), 1e-9);
    }

    @Test
    void laGananciaEsPositivaSiCierraUnaBrecha() {
        List<ItemAprobado> base = List.of(new ItemAprobado("BD1", 4.0));
        double gananciaPbi = MotorCompetencias.ganancia(base, new ItemAprobado("PBI", null), APORTES, ANALISTA);
        double gananciaRepetida = MotorCompetencias.ganancia(base, new ItemAprobado("XXX", 4.0), APORTES, ANALISTA);
        assertTrue(gananciaPbi > 0);
        assertEquals(0.0, gananciaRepetida, 1e-9);
    }
}
