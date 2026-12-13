package com.keisymachado.trayecta.motor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * El cálculo central de Trayecta. No depende de Spring ni de la base de
 * datos: recibe datos y devuelve números, para poder probarlo solo.
 *
 * Tres reglas:
 * 1. Dominio de una competencia (0 a 1): cada ítem aprobado suma
 *    nivel de aporte (1 a 3) × nota / 5. Llegar a PUNTOS_DOMINIO es dominio pleno.
 * 2. Afinidad con un perfil = cobertura ponderada: por cada competencia que pide
 *    el perfil, qué fracción del nivel requerido ya se tiene (sin pasar de 100 %),
 *    promediada según su importancia.
 * 3. Recomendación: simular que el estudiante aprueba una opción y medir cuánto
 *    sube su afinidad con el perfil que quiere.
 */
public final class MotorCompetencias {

    /**
     * Puntos para el 100 % de dominio: equivale a cuatro cursos centrales (nivel 3)
     * aprobados con 5.0. Se calibró con los datos: con 9 puntos casi todos los
     * estudiantes de último semestre salían por encima del 90 % y el indicador no
     * diferenciaba a nadie; con 12 los perfiles se separan desde 6.º semestre.
     */
    public static final double PUNTOS_DOMINIO = 12.0;
    /** Nota que se supone al simular una electiva que el estudiante aún no ha tomado. */
    public static final double NOTA_SIMULADA = 4.0;

    private MotorCompetencias() {
    }

    /**
     * Dominio de cada competencia a partir de los ítems aprobados.
     *
     * @param aprobados       el mejor intento aprobado de cada ítem
     * @param aportesPorItem  qué competencias desarrolla cada ítem y con qué nivel
     */
    public static Map<String, Double> dominio(Collection<ItemAprobado> aprobados,
                                              Map<String, List<AporteCompetencia>> aportesPorItem) {
        Map<String, Double> puntos = new HashMap<>();
        for (ItemAprobado item : aprobados) {
            double factorNota = item.factorNota();
            for (AporteCompetencia aporte : aportesPorItem.getOrDefault(item.itemId(), List.of())) {
                puntos.merge(aporte.competenciaId(), aporte.nivel() * factorNota, Double::sum);
            }
        }
        Map<String, Double> dominio = new HashMap<>();
        puntos.forEach((competencia, p) -> dominio.put(competencia, Math.min(1.0, p / PUNTOS_DOMINIO)));
        return dominio;
    }

    /** Afinidad (0 a 1) con un perfil: cobertura ponderada de lo que pide. */
    public static double afinidad(Map<String, Double> dominio, List<Requisito> requisitos) {
        double cubierto = 0;
        double pesoTotal = 0;
        for (Requisito r : requisitos) {
            double actual = dominio.getOrDefault(r.competenciaId(), 0.0);
            cubierto += Math.min(actual, r.dominioRequerido()) / r.dominioRequerido() * r.peso();
            pesoTotal += r.peso();
        }
        return pesoTotal == 0 ? 0 : cubierto / pesoTotal;
    }

    /** Afinidad con todos los perfiles, ordenada de mayor a menor. */
    public static List<AfinidadPerfil> afinidades(Map<String, Double> dominio,
                                                  Map<String, List<Requisito>> requisitosPorPerfil) {
        List<AfinidadPerfil> lista = new ArrayList<>();
        requisitosPorPerfil.forEach((perfil, reqs) -> lista.add(new AfinidadPerfil(perfil, afinidad(dominio, reqs))));
        lista.sort(Comparator.comparingDouble(AfinidadPerfil::afinidad).reversed()
                .thenComparing(AfinidadPerfil::perfilId));
        return lista;
    }

    /** Lo que le falta a un estudiante para cada competencia que pide el perfil. */
    public static List<Brecha> brechas(Map<String, Double> dominio, List<Requisito> requisitos) {
        List<Brecha> lista = new ArrayList<>();
        for (Requisito r : requisitos) {
            double actual = dominio.getOrDefault(r.competenciaId(), 0.0);
            lista.add(new Brecha(r.competenciaId(), r.dominioRequerido(), actual,
                    Math.max(0, r.dominioRequerido() - actual), r.peso()));
        }
        lista.sort(Comparator.comparingDouble((Brecha b) -> b.falta() * b.peso()).reversed());
        return lista;
    }

    /**
     * Cuánto subiría la afinidad con el perfil si el estudiante aprobara un ítem más.
     * Se usa para ordenar las recomendaciones y para el simulador.
     */
    public static double ganancia(Collection<ItemAprobado> aprobados, ItemAprobado nuevo,
                                  Map<String, List<AporteCompetencia>> aportesPorItem,
                                  List<Requisito> requisitos) {
        double antes = afinidad(dominio(aprobados, aportesPorItem), requisitos);
        List<ItemAprobado> conNuevo = new ArrayList<>(aprobados);
        conNuevo.add(nuevo);
        double despues = afinidad(dominio(conNuevo, aportesPorItem), requisitos);
        return despues - antes;
    }
}
