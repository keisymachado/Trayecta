# Inventa estudiantes para los tres programas del piloto: Ingeniería de Sistemas,
# Tecnología en Desarrollo de Software y Psicología (Medellín).
#
# No se usan datos reales porque son datos personales protegidos por la
# Ley 1581 de 2012. Los estudiantes se inventan con reglas parecidas a la realidad:
#   - hay más estudiantes en los primeros semestres que en los últimos
#   - cada estudiante "tira" hacia un perfil y le va un poco mejor en las materias
#     de ese perfil; también escoge electivas y cursos de ese perfil
#   - lo que el estudiante dice que le interesa no siempre es lo que hace
#   - algunas materias se pierden y se repiten el semestre siguiente
#
# La semilla es fija, así que siempre salen los mismos estudiantes.
#
# Cómo correrlo (desde la carpeta datos_python):  python generar_estudiantes.py

from pathlib import Path

import numpy as np
import pandas as pd

CARPETA_PROYECTO = Path(__file__).resolve().parent.parent
CARPETA_CATALOGO = CARPETA_PROYECTO / "data" / "catalogo"
CARPETA_PILOTO = CARPETA_PROYECTO / "data" / "piloto"
CARPETA_SALIDA = CARPETA_PROYECTO / "data" / "sinteticos"

SEMILLA = 2026
ANIO_ACTUAL = 2026
SEMESTRE_ACTUAL = 2  # el último semestre que ya se cursó es 2026-2

PROGRAMAS = [
    {"id": "ingenieria-de-sistemas-presencial-medellin", "sigla": "IS-MED", "area": "software", "estudiantes": 360},
    {"id": "tecnologia-en-desarrollo-de-software-presencial-medellin", "sigla": "TDS-MED", "area": "software", "estudiantes": 180},
    # Una carrera que no tiene nada que ver con sistemas, para mostrar que el modelo sirve para cualquier programa
    {"id": "psicologia-presencial-medellin", "sigla": "PS-MED", "area": "psicologia", "estudiantes": 240},
]

PROB_DICE_SU_PERFIL = 0.62       # dice que le interesa el perfil al que de verdad tira
PROB_DICE_OTRO_PERFIL = 0.20     # dice otro perfil; el resto dice "SIN_DEFINIR"
PROB_HACE_CURSO = 0.18           # por semestre
PROB_HACE_CERTIFICACION = 0.08   # por semestre

azar = np.random.default_rng(SEMILLA)


def nombre_del_periodo(semestres_atras):
    """nombre_del_periodo(0) -> '2026-2', nombre_del_periodo(1) -> '2026-1', nombre_del_periodo(2) -> '2025-2'"""
    contador = ANIO_ACTUAL * 2 + (SEMESTRE_ACTUAL - 1) - semestres_atras
    anio = contador // 2
    semestre = contador % 2 + 1
    return f"{anio}-{semestre}"


def calcular_gustos(aportes, columna_id, requisitos_perfil):
    """Qué tanto tiene que ver cada materia (u oportunidad) con cada perfil.
    Devuelve un diccionario: gustos[materia][perfil] = puntaje.
    Solo se usa para inventar los gustos; no es el cálculo de la app."""
    # Para cada competencia, qué perfiles la piden y con qué peso
    perfiles_por_competencia = {}
    for _, requisito in requisitos_perfil.iterrows():
        competencia = requisito["competencia_id"]
        if competencia not in perfiles_por_competencia:
            perfiles_por_competencia[competencia] = []
        perfiles_por_competencia[competencia].append((requisito["perfil_id"], requisito["peso"]))

    gustos = {}
    for _, aporte in aportes.iterrows():
        materia = aporte[columna_id]
        for perfil, peso in perfiles_por_competencia.get(aporte["competencia_id"], []):
            if materia not in gustos:
                gustos[materia] = {}
            gustos[materia][perfil] = gustos[materia].get(perfil, 0.0) + float(aporte["nivel"] * peso)
    return gustos


def escoger_opcion(candidatas, perfil, ya_tomadas, gustos):
    """Escoge al azar una electiva, curso o certificación.
    Las que tienen que ver con el perfil del estudiante tienen más probabilidad."""
    disponibles = []
    for opcion in candidatas:
        if opcion["oportunidad_id"] not in ya_tomadas:
            disponibles.append(opcion["oportunidad_id"])
    if len(disponibles) == 0:
        return None

    puntajes = []
    for opcion in disponibles:
        puntajes.append(gustos.get(opcion, {}).get(perfil, 0.0))
    pesos = np.exp(np.array(puntajes) / 4.0)
    return azar.choice(np.array(disponibles), p=pesos / pesos.sum())


def que_tanto_le_gusta(materia, perfil, gustos):
    """Entre 0 y 1: qué tanto tiene que ver la materia con el perfil del estudiante."""
    puntajes = gustos.get(materia)
    if puntajes is None:
        return 0.0
    maximo = max(puntajes.values())
    if maximo <= 0:
        return 0.0
    return puntajes.get(perfil, 0.0) / maximo


def calcular_nota(habilidad, gusto, intento):
    """La nota depende de qué tan buen estudiante es, de si le gusta la materia
    y de si la está repitiendo (quien repite suele mejorar). Más un poco de azar."""
    bono_por_repetir = 0.5 * (intento - 1)
    nota = habilidad + 0.45 * gusto - 0.15 + bono_por_repetir + azar.normal(0, 0.45)
    nota = round(nota, 1)
    if nota < 0:
        nota = 0.0
    if nota > 5:
        nota = 5.0
    return float(nota)


def generar():
    plan = pd.read_csv(CARPETA_CATALOGO / "plan_estudios.csv")
    perfiles = pd.read_csv(CARPETA_PILOTO / "perfiles.csv")
    requisitos_perfil = pd.read_csv(CARPETA_PILOTO / "perfil_competencia.csv")
    oportunidades = pd.read_csv(CARPETA_PILOTO / "oportunidades.csv")

    aportes_materias = pd.read_csv(CARPETA_PILOTO / "asignatura_competencia.csv")
    aportes_oportunidades = pd.read_csv(CARPETA_PILOTO / "oportunidad_competencia.csv")

    # Los gustos se calculan por área: Sistemas y la Tecnología comparten perfiles de software;
    # Psicología solo se compara con sus propios perfiles.
    gustos_por_area = {}
    for area in set(p["area"] for p in PROGRAMAS):
        programas_del_area = [p["id"] for p in PROGRAMAS if p["area"] == area]
        perfiles_del_area = perfiles[perfiles["programa_id"].isin(programas_del_area)]["perfil_id"]
        requisitos_del_area = requisitos_perfil[requisitos_perfil["perfil_id"].isin(perfiles_del_area)]
        gustos_por_area[area] = (calcular_gustos(aportes_materias, "asignatura_id", requisitos_del_area),
                                 calcular_gustos(aportes_oportunidades, "oportunidad_id", requisitos_del_area))

    estudiantes = []
    historial = []
    numero = 0

    for programa in PROGRAMAS:
        sigla = programa["sigla"]
        gustos_materias, gustos_oportunidades = gustos_por_area[programa["area"]]
        materias = plan[plan["programa_id"] == programa["id"]].to_dict("records")
        total_semestres = max(m["nivel"] for m in materias)
        perfiles_del_programa = perfiles[perfiles["programa_id"] == programa["id"]]["perfil_id"].tolist()
        opciones_del_programa = []
        for opcion in oportunidades.to_dict("records"):
            if sigla in opcion["programas"]:
                opciones_del_programa.append(opcion)

        # Probabilidad de estar en cada semestre: más alta en los primeros
        prob_semestre = np.linspace(1.6, 0.6, total_semestres)
        prob_semestre = prob_semestre / prob_semestre.sum()

        for _ in range(programa["estudiantes"]):
            numero += 1
            estudiante_id = f"EST-{numero:04d}"

            # --- Datos del estudiante ---
            semestre_actual = int(azar.choice(np.arange(1, total_semestres + 1), p=prob_semestre))
            perfil_real = azar.choice(perfiles_del_programa)  # al que de verdad tira (oculto)

            dado = azar.random()
            if dado < PROB_DICE_SU_PERFIL:
                perfil_que_dice = perfil_real
            elif dado < PROB_DICE_SU_PERFIL + PROB_DICE_OTRO_PERFIL:
                otros = [p for p in perfiles_del_programa if p != perfil_real]
                perfil_que_dice = azar.choice(otros)
            else:
                perfil_que_dice = "SIN_DEFINIR"

            # Qué tan buen estudiante es: promedio esperado entre 3.1 y 4.7
            habilidad = float(np.clip(azar.normal(3.75, 0.35), 3.1, 4.7))

            estudiantes.append({
                "estudiante_id": estudiante_id,
                "programa_id": programa["id"],
                "semestre_actual": semestre_actual,
                "cohorte": nombre_del_periodo(semestre_actual - 1),
                "perfil_interes": perfil_que_dice,
                "inclinacion_simulada": perfil_real,
            })

            # --- Historial: semestre por semestre hasta el anterior al actual ---
            ya_tomadas = set()
            perdidas = []   # materias perdidas que se repiten el semestre siguiente
            intentos = {}

            for semestre in range(1, semestre_actual):
                periodo = nombre_del_periodo(semestre_actual - semestre)

                # Lo que cursa este semestre: primero lo que perdió, luego lo del plan
                a_cursar = []
                for materia in perdidas:
                    a_cursar.append((materia, None))
                perdidas = []

                for materia in materias:
                    if materia["nivel"] != semestre:
                        continue
                    if materia["es_espacio_generico"]:
                        # Un espacio de electiva se llena con electivas (de 2 créditos cada una)
                        electivas = []
                        for opcion in opciones_del_programa:
                            if opcion["tipo"] == "electiva" and opcion["nivel_minimo"] <= semestre:
                                electivas.append(opcion)
                        cuantas = max(1, int(materia["creditos"]) // 2)
                        for _ in range(cuantas):
                            elegida = escoger_opcion(electivas, perfil_real, ya_tomadas, gustos_oportunidades)
                            if elegida:
                                ya_tomadas.add(elegida)
                                a_cursar.append((elegida, materia["asignatura_id"]))
                    else:
                        a_cursar.append((materia["asignatura_id"], None))

                for item, espacio in a_cursar:
                    es_asignatura = item.startswith(sigla)
                    gustos = gustos_materias if es_asignatura else gustos_oportunidades
                    intentos[item] = intentos.get(item, 0) + 1
                    nota = calcular_nota(habilidad, que_tanto_le_gusta(item, perfil_real, gustos), intentos[item])
                    estado = "APROBADO" if nota >= 3.0 else "REPROBADO"
                    historial.append({
                        "estudiante_id": estudiante_id,
                        "item_id": item,
                        "tipo_item": "ASIGNATURA" if es_asignatura else "OPORTUNIDAD",
                        "espacio_id": espacio,
                        "periodo": periodo,
                        "nota": nota,
                        "estado": estado,
                    })
                    if estado == "REPROBADO":
                        perdidas.append(item)

                # Cursos y certificaciones por fuera del plan (voluntarios, sin nota)
                for tipo, probabilidad in [("curso_complementario", PROB_HACE_CURSO),
                                           ("certificacion", PROB_HACE_CERTIFICACION)]:
                    if azar.random() < probabilidad:
                        candidatas = []
                        for opcion in opciones_del_programa:
                            if opcion["tipo"] == tipo and opcion["nivel_minimo"] <= semestre:
                                candidatas.append(opcion)
                        elegida = escoger_opcion(candidatas, perfil_real, ya_tomadas, gustos_oportunidades)
                        if elegida:
                            ya_tomadas.add(elegida)
                            historial.append({
                                "estudiante_id": estudiante_id,
                                "item_id": elegida,
                                "tipo_item": "OPORTUNIDAD",
                                "espacio_id": None,
                                "periodo": periodo,
                                "nota": None,
                                "estado": "APROBADO",
                            })

    return estudiantes, historial


if __name__ == "__main__":
    CARPETA_SALIDA.mkdir(parents=True, exist_ok=True)
    estudiantes, historial = generar()
    pd.DataFrame(estudiantes).to_csv(CARPETA_SALIDA / "estudiantes.csv", index=False)
    pd.DataFrame(historial).to_csv(CARPETA_SALIDA / "historial.csv", index=False)
    print(f"{len(estudiantes)} estudiantes y {len(historial)} registros de historial")
