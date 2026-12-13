# Prepara las tablas que usa el tablero de Power BI.
#
# Lee los CSV que ya existen (planes, competencias, perfiles, estudiantes e historial)
# y calcula para cada estudiante:
#   - su progreso (créditos, promedio, materias perdidas)
#   - el dominio de cada competencia
#   - la afinidad con cada perfil y qué le falta (brechas)
#   - qué electivas, cursos y certificaciones le suman más
#
# Las reglas son las mismas que usa el motor del backend (MotorCompetencias.java):
#   dominio   = suma de (nivel de aporte 1-3 x nota/5) / 12, sin pasar de 1
#   afinidad  = promedio ponderado de min(lo que tiene, lo que pide) / lo que pide
#   ganancia  = cuánto sube la afinidad si aprueba la opción (electivas con nota 4.0)
#
# El resultado queda en data/powerbi/, una tabla por archivo (modelo en estrella).
#
# Cómo correrlo (desde la carpeta datos_python):  python preparar_powerbi.py

from pathlib import Path

import pandas as pd

CARPETA_PROYECTO = Path(__file__).resolve().parent.parent
CARPETA_DATA = CARPETA_PROYECTO / "data"
CARPETA_SALIDA = CARPETA_DATA / "powerbi"

PUNTOS_PARA_DOMINIO_COMPLETO = 12  # cuatro materias centrales (nivel 3) aprobadas con 5.0
NOTA_SUPUESTA_ELECTIVA = 4.0       # para simular una electiva que todavía no ha tomado
DIFERENCIA_PARA_AVISO = 0.05       # 5 puntos de diferencia entre lo que dice y lo que hace



# Reglas del modelo


def calcular_dominio(aprobados, aportes):
    """aprobados: {item: factor de nota entre 0 y 1}. Devuelve {competencia: dominio entre 0 y 1}."""
    puntos = {}
    for item, factor in aprobados.items():
        for competencia, nivel in aportes.get(item, []):
            puntos[competencia] = puntos.get(competencia, 0) + nivel * factor

    dominio = {}
    for competencia, total in puntos.items():
        dominio[competencia] = min(1.0, total / PUNTOS_PARA_DOMINIO_COMPLETO)
    return dominio


def calcular_afinidad(dominio, requisitos):
    """requisitos: lista de (competencia, nivel requerido, peso)."""
    suma = 0
    suma_pesos = 0
    for competencia, requerido, peso in requisitos:
        tiene = dominio.get(competencia, 0)
        suma += peso * min(tiene, requerido) / requerido
        suma_pesos += peso
    return suma / suma_pesos


# Lectura de datos


def leer(ruta):
    return pd.read_csv(CARPETA_DATA / ruta)


# El SNIES es un código, no un número: se lee como texto para que no quede "11846.0"
programas = pd.read_csv(CARPETA_DATA / "catalogo/programas.csv", dtype={"snies": str})
plan = leer("catalogo/plan_estudios.csv")
competencias = leer("piloto/competencias.csv")
perfiles = leer("piloto/perfiles.csv")
perfil_competencia = leer("piloto/perfil_competencia.csv")
oportunidades = leer("piloto/oportunidades.csv")
estudiantes = leer("sinteticos/estudiantes.csv")
historial = leer("sinteticos/historial.csv")

# Qué competencias desarrolla cada materia u oportunidad: aportes[item] = [(competencia, nivel)]
aportes = {}
for archivo, columna in [("piloto/asignatura_competencia.csv", "asignatura_id"),
                         ("piloto/oportunidad_competencia.csv", "oportunidad_id")]:
    for fila in leer(archivo).to_dict("records"):
        aportes.setdefault(fila[columna], []).append((fila["competencia_id"], int(fila["nivel"])))

# Qué pide cada perfil: requisitos[perfil] = [(competencia, requerido, peso)]
requisitos = {}
for fila in perfil_competencia.to_dict("records"):
    requisitos.setdefault(fila["perfil_id"], []).append(
        (fila["competencia_id"], float(fila["dominio_requerido"]), int(fila["peso"])))

nombre_perfil = dict(zip(perfiles["perfil_id"], perfiles["nombre"]))
nombre_programa = dict(zip(programas["programa_id"], programas["programa"]))

# Competencias que le importan a cada programa: las que piden sus perfiles o desarrollan sus materias
competencias_del_programa = {}
for programa_id in perfiles["programa_id"].unique():
    sus_perfiles = perfiles[perfiles["programa_id"] == programa_id]["perfil_id"]
    sus_materias = plan[plan["programa_id"] == programa_id]["asignatura_id"]
    conjunto = set()
    for perfil in sus_perfiles:
        for competencia, _, _ in requisitos[perfil]:
            conjunto.add(competencia)
    for materia in sus_materias:
        for competencia, _ in aportes.get(materia, []):
            conjunto.add(competencia)
    competencias_del_programa[programa_id] = conjunto
sigla_programa = dict(zip(programas["programa_id"], programas["sigla"]))
datos_oportunidad = oportunidades.set_index("oportunidad_id").to_dict("index")
historial_por_estudiante = {e: h for e, h in historial.groupby("estudiante_id")}



# Cálculo por estudiante


filas_estudiante = []
filas_afinidad = []
filas_dominio = []
filas_brecha = []
filas_recomendacion = []

for estudiante in estudiantes.to_dict("records"):
    est_id = estudiante["estudiante_id"]
    programa_id = estudiante["programa_id"]
    sigla = sigla_programa[programa_id]
    semestre = int(estudiante["semestre_actual"])
    su_historial = historial_por_estudiante.get(est_id, historial.iloc[0:0])
    su_plan = plan[plan["programa_id"] == programa_id]
    perfiles_programa = perfiles[perfiles["programa_id"] == programa_id]["perfil_id"].tolist()

    # Mejor intento aprobado de cada materia. Sin nota (cursos, certificaciones) cuenta como 5.0.
    aprobados = {}
    espacios_llenos = set()
    for fila in su_historial.to_dict("records"):
        if fila["estado"] != "APROBADO":
            continue
        factor = 1.0 if pd.isna(fila["nota"]) else fila["nota"] / 5
        if factor > aprobados.get(fila["item_id"], -1):
            aprobados[fila["item_id"]] = factor
        if not pd.isna(fila["espacio_id"]):
            espacios_llenos.add(fila["espacio_id"])

    # --- Progreso ---
    creditos_totales = int(su_plan["creditos"].sum())
    creditos_aprobados = 0
    espacios_electiva_libres = 0
    for materia in su_plan.to_dict("records"):
        if materia["es_espacio_generico"]:
            ya_cumplido = materia["asignatura_id"] in espacios_llenos
            if not ya_cumplido:
                espacios_electiva_libres += max(1, int(materia["creditos"]) // 2)
        else:
            ya_cumplido = materia["asignatura_id"] in aprobados
        if ya_cumplido:
            creditos_aprobados += int(materia["creditos"])

    notas = su_historial["nota"].dropna()
    complementaria = 0
    for item in aprobados:
        if item in datos_oportunidad and datos_oportunidad[item]["tipo"] != "electiva":
            complementaria += 1

    # --- Competencias y perfiles ---
    dominio = calcular_dominio(aprobados, aportes)
    for competencia in competencias["competencia_id"]:
        if competencia not in competencias_del_programa[programa_id]:
            continue
        filas_dominio.append({"estudiante_id": est_id, "competencia_id": competencia,
                              "dominio": round(dominio.get(competencia, 0), 4)})

    afinidades = {}
    for perfil in perfiles_programa:
        afinidades[perfil] = calcular_afinidad(dominio, requisitos[perfil])
    # El más afín: mayor afinidad; si empatan, el de código menor
    mas_afin = sorted(afinidades, key=lambda p: (-afinidades[p], p))[0]

    interes = None if estudiante["perfil_interes"] == "SIN_DEFINIR" else estudiante["perfil_interes"]
    if interes is None:
        coincide = "Sin definir"
    elif afinidades[mas_afin] - afinidades[interes] >= DIFERENCIA_PARA_AVISO:
        coincide = "No coincide"
    else:
        coincide = "Coincide"

    for perfil, valor in afinidades.items():
        filas_afinidad.append({
            "estudiante_id": est_id, "perfil_id": perfil, "afinidad": round(valor, 4),
            "es_el_mas_afin": perfil == mas_afin, "es_su_interes": perfil == interes,
        })
        for competencia, requerido, peso in requisitos[perfil]:
            tiene = dominio.get(competencia, 0)
            filas_brecha.append({
                "estudiante_id": est_id, "perfil_id": perfil, "competencia_id": competencia,
                "requerido": requerido, "actual": round(tiene, 4),
                "falta": round(max(0, requerido - tiene), 4), "peso": peso,
            })

    # --- Oportunidades que todavía puede tomar ---
    candidatas = []
    for op_id, op in datos_oportunidad.items():
        if sigla not in op["programas"] or op_id in aprobados:
            continue
        if op["nivel_minimo"] > semestre + 1:
            continue
        if op["tipo"] == "electiva" and espacios_electiva_libres <= 0:
            continue
        candidatas.append(op_id)

    for perfil in perfiles_programa:
        ganancias = []
        for op_id in candidatas:
            simulado = dict(aprobados)
            nota = NOTA_SUPUESTA_ELECTIVA if datos_oportunidad[op_id]["tipo"] == "electiva" else 5.0
            simulado[op_id] = nota / 5
            ganancia = calcular_afinidad(calcular_dominio(simulado, aportes), requisitos[perfil]) - afinidades[perfil]
            if ganancia > 0.0005:
                ganancias.append((op_id, ganancia))
        # De mayor a menor ganancia; si empatan, por código para que el orden no cambie
        ganancias.sort(key=lambda x: (-round(x[1], 6), x[0]))
        for puesto, (op_id, ganancia) in enumerate(ganancias, start=1):
            filas_recomendacion.append({
                "estudiante_id": est_id, "perfil_id": perfil, "oportunidad_id": op_id,
                "ganancia_puntos": round(ganancia * 100, 2), "puesto": puesto,
                # Para mostrarle al estudiante "te llevaría al X %" en vez de puntos
                "afinidad_actual": round(afinidades[perfil], 4),
                "afinidad_con_esta": round(min(1.0, afinidades[perfil] + ganancia), 4),
            })

    filas_estudiante.append({
        "estudiante_id": est_id,
        "programa_id": programa_id,
        "programa": nombre_programa[programa_id],
        "semestre_actual": semestre,
        "cohorte": estudiante["cohorte"],
        "perfil_interes": nombre_perfil.get(interes, "Sin definir"),
        "perfil_mas_afin": nombre_perfil[mas_afin],
        "afinidad_mas_afin": round(afinidades[mas_afin], 4),
        "interes_vs_trayectoria": coincide,
        "creditos_aprobados": creditos_aprobados,
        "creditos_totales": creditos_totales,
        "avance": round(creditos_aprobados / creditos_totales, 4),
        "promedio": round(notas.mean(), 2) if len(notas) else None,
        "intentos_reprobados": int((su_historial["estado"] == "REPROBADO").sum()),
        "formacion_complementaria": complementaria,
        # Qué tan cerca está de la meta que él mismo dijo (vacío si no ha escogido)
        "afinidad_meta": round(afinidades[interes], 4) if interes else None,
    })


# ---------------------------------------------------------------------------
# Guardar las tablas
# ---------------------------------------------------------------------------

CARPETA_SALIDA.mkdir(parents=True, exist_ok=True)


def guardar(nombre, tabla):
    tabla.to_csv(CARPETA_SALIDA / f"{nombre}.csv", index=False, encoding="utf-8-sig")  # utf-8-sig para que Power BI lea bien las tildes
    print(f"  {nombre}.csv: {len(tabla)} filas")


print("Tablas para Power BI:")
# Dimensiones
guardar("dim_estudiante", pd.DataFrame(filas_estudiante))
guardar("dim_perfil", perfiles[["perfil_id", "programa_id", "nombre"]].rename(columns={"nombre": "perfil"}))
guardar("dim_competencia", competencias.rename(columns={"nombre": "competencia"}))
tipos = {"electiva": "Electiva", "curso_complementario": "Curso complementario", "certificacion": "Certificación"}
dim_oportunidad = oportunidades.rename(columns={"nombre": "oportunidad"})
dim_oportunidad["tipo"] = dim_oportunidad["tipo"].map(tipos)
guardar("dim_oportunidad", dim_oportunidad)
guardar("dim_programa", programas)

# Hechos
guardar("hecho_afinidad", pd.DataFrame(filas_afinidad))
guardar("hecho_dominio", pd.DataFrame(filas_dominio))
guardar("hecho_brecha", pd.DataFrame(filas_brecha))
guardar("hecho_recomendacion", pd.DataFrame(filas_recomendacion))

nombre_item = dict(zip(plan["asignatura_id"], plan["nombre"]))
nombre_item.update(zip(oportunidades["oportunidad_id"], oportunidades["nombre"]))
nivel_item = dict(zip(plan["asignatura_id"], plan["nivel"]))
historial_pbi = historial.copy()
historial_pbi["item"] = historial_pbi["item_id"].map(nombre_item)
historial_pbi["semestre_del_plan"] = historial_pbi["item_id"].map(nivel_item).astype("Int64")
guardar("hecho_historial", historial_pbi)
guardar("hecho_plan_estudios", plan)
guardar("calidad_extraccion", leer("catalogo/calidad_extraccion.csv"))
