# Extrae los planes de estudio de los PDF de la Universidad Católica Luis Amigó
# y los guarda en tablas CSV (programas.csv y plan_estudios.csv).
#
# Los PDF se descargaron de la página oficial, sección Oferta académica:
# https://ucatolicaluisamigo.edu.co/oferta-academica/
#
# Problema: los folletos están diseñados como afiches, en columnas. Si se saca el
# texto de corrido sale todo desordenado. Por eso aquí se usa la POSICIÓN de cada
# línea en la página:
#   - una asignatura es una línea que empieza con "•"
#   - su semestre es el título "NIVEL N" que tiene encima, en la misma columna
#   - sus créditos son el número que está a la derecha, a la misma altura
#
# Al final se revisa que la suma de créditos sea igual a la que dice el folleto.
#
# Cómo correrlo (desde la carpeta datos_python):  python extraer_planes.py

import re
import unicodedata
from pathlib import Path

import pandas as pd
import pymupdf

CARPETA_PROYECTO = Path(__file__).resolve().parent.parent
CARPETA_PDFS = CARPETA_PROYECTO / "data" / "fuentes" / "planes_pdf"
CARPETA_SALIDA = CARPETA_PROYECTO / "data" / "catalogo"

# El nombre de la carpeta del PDF dice el nivel de formación
NIVELES_DE_FORMACION = {
    "Pregrado": "Profesional universitario",
    "Tecnología": "Tecnológico",
    "Técnico laboral": "Técnico laboral",
}

# Palabras que indican que una "asignatura" en realidad es un espacio de electiva sin nombre
PALABRAS_ELECTIVA = re.compile(
    r"electiv|línea de profundizaci|creditos complementario|créditos complementario|banco electivo",
    re.IGNORECASE)

# Palabras que no se usan para armar la sigla del programa
PALABRAS_SIN_SIGLA = ["de", "en", "y", "con", "por", "la", "el", "e"]


def es_numero(texto):
    """True si el texto es un número de 1 o 2 cifras (así aparecen los créditos)."""
    return re.fullmatch(r"\d{1,2}", texto) is not None


def es_titulo_de_nivel(texto):
    return re.match(r"^(NIVEL|SEMESTRE)", texto, re.IGNORECASE) is not None


def quitar_tildes_y_espacios(texto):
    """'Ingeniería de Sistemas' -> 'ingenieria-de-sistemas'"""
    sin_tildes = unicodedata.normalize("NFKD", texto).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "-", sin_tildes.lower()).strip("-")


def crear_sigla(nombre, sede):
    """Ingeniería de Sistemas en Medellín -> IS-MED"""
    palabras = []
    for palabra in quitar_tildes_y_espacios(nombre).split("-"):
        if palabra not in PALABRAS_SIN_SIGLA:
            palabras.append(palabra)

    if len(palabras) == 1:
        # Programas de una sola palabra (Psicología, Publicidad): primeras dos letras
        iniciales = palabras[0][:2]
    else:
        iniciales = ""
        for palabra in palabras:
            iniciales += palabra[0]

    return iniciales.upper() + "-" + quitar_tildes_y_espacios(sede)[:3].upper()


def leer_lineas(pagina):
    """Devuelve las líneas de texto de la página con su posición (x0, y0, x1, y1)."""
    lineas = []
    for bloque in pagina.get_text("dict")["blocks"]:
        for linea in bloque.get("lines", []):
            texto = ""
            for pedazo in linea["spans"]:
                texto += pedazo["text"]
            texto = texto.strip()
            if texto != "":
                x0, y0, x1, y1 = linea["bbox"]
                lineas.append({"texto": texto, "x0": x0, "y0": y0, "x1": x1, "y1": y1})
    return lineas


def buscar_titulo_de_nivel(linea, titulos):
    """El título 'NIVEL N' que está más cerca por encima de la línea, en la misma columna."""
    mejor = None
    for titulo in titulos:
        esta_encima = titulo["y0"] < linea["y0"]
        misma_columna = abs(titulo["x0"] - linea["x0"]) < 120
        if esta_encima and misma_columna:
            if mejor is None or titulo["y0"] > mejor["y0"]:
                mejor = titulo
    return mejor


def unir_vinetas_sueltas(lineas):
    """En algunos folletos la viñeta '•' quedó separada del nombre. Las pego."""
    vinetas = []
    for linea in lineas:
        if linea["texto"] == "•":
            vinetas.append(linea)

    for vineta in vinetas:
        nombre = None
        for linea in lineas:
            if linea is vineta or es_numero(linea["texto"]):
                continue
            misma_altura = abs(linea["y0"] - vineta["y0"]) < 3
            distancia = linea["x0"] - vineta["x1"]
            justo_a_la_derecha = 0 < distancia < 30
            if misma_altura and justo_a_la_derecha:
                if nombre is None or linea["x0"] < nombre["x0"]:
                    nombre = linea
        if nombre is not None:
            vineta["texto"] = "• " + nombre["texto"]
            vineta["x1"] = nombre["x1"]
            lineas.remove(nombre)


def buscar_creditos(asignatura, numeros):
    """Los créditos son el número que está a la derecha del nombre y a la misma altura."""
    # Primero se busca a la altura de la última línea del nombre
    altura = asignatura["y1"] - 5
    opciones = []
    for numero in numeros:
        centro_numero = (numero["y0"] + numero["y1"]) / 2
        if numero["x0"] > asignatura["x0"] + 60 and abs(centro_numero - altura) < 6:
            opciones.append(numero)

    # Si no hay, algunos folletos lo ponen a la altura de la primera línea
    if len(opciones) == 0:
        altura = asignatura["y0"] + 6
        for numero in numeros:
            if numero["x0"] > asignatura["x0"] + 60 and numero["y0"] - 4 <= altura <= numero["y1"] + 4:
                opciones.append(numero)

    if len(opciones) == 0:
        return None

    # Si hay varios, el más cercano hacia la derecha
    mas_cercano = opciones[0]
    for numero in opciones:
        if numero["x0"] - asignatura["x0"] < mas_cercano["x0"] - asignatura["x0"]:
            mas_cercano = numero
    return int(mas_cercano["texto"])


def asignaturas_de_la_pagina(pagina):
    lineas = leer_lineas(pagina)

    # 1. Encontrar los títulos "NIVEL 1", "NIVEL 2"...
    titulos = []
    for linea in lineas:
        encontrado = re.match(r"^(NIVEL|SEMESTRE)\s+(\d+)$", linea["texto"], re.IGNORECASE)
        if encontrado:
            titulo = dict(linea)
            titulo["nivel"] = int(encontrado.group(2))
            titulos.append(titulo)
    if len(titulos) == 0:
        return [], []

    numeros = []
    for linea in lineas:
        if es_numero(linea["texto"]):
            numeros.append(linea)

    unir_vinetas_sueltas(lineas)

    # 2. Recorrer las líneas de arriba hacia abajo y armar las asignaturas
    asignaturas = []
    actual = None
    lineas_ordenadas = sorted(lineas, key=lambda linea: (linea["y0"], linea["x0"]))
    for linea in lineas_ordenadas:
        texto = linea["texto"]

        if texto.startswith("•"):
            titulo = buscar_titulo_de_nivel(linea, titulos)
            if titulo is None:
                actual = None
                continue
            actual = {
                "nivel": titulo["nivel"],
                "nombre": texto.lstrip("• ").strip(),
                "x0": linea["x0"], "y0": linea["y0"], "y1": linea["y1"],
            }
            asignaturas.append(actual)

        elif actual is not None:
            # ¿Es la segunda línea de un nombre largo? Está justo debajo y alineada.
            justo_debajo = 0 <= linea["y0"] - actual["y1"] < 6
            alineada = actual["x0"] - 2 <= linea["x0"] and linea["x0"] - actual["x0"] < 40
            if (justo_debajo and alineada and not es_numero(texto)
                    and not es_titulo_de_nivel(texto) and "Créditos" not in texto):
                actual["nombre"] += " " + texto.strip()
                actual["y1"] = linea["y1"]

    # 3. Ponerle los créditos a cada asignatura
    avisos = []
    for asignatura in asignaturas:
        asignatura["creditos"] = buscar_creditos(asignatura, numeros)
        if asignatura["creditos"] is None:
            avisos.append(f"Sin créditos: nivel {asignatura['nivel']} · {asignatura['nombre']}")

    return asignaturas, avisos


def buscar_en_texto(patron, texto):
    """Devuelve lo que encuentre el patrón, o None si no está."""
    encontrado = re.search(patron, texto, re.IGNORECASE)
    if encontrado:
        return encontrado.group(1)
    return None


def datos_del_programa(texto, ruta):
    """Facultad, nivel, modalidad y sede salen de la carpeta y del nombre del archivo.
    SNIES, duración y créditos salen del texto del folleto."""
    ruta_relativa = ruta.relative_to(CARPETA_PDFS)
    facultad = ruta_relativa.parts[0]
    tipo = ruta_relativa.parts[1]
    # El archivo se llama "Programa - Modalidad - Sede.pdf"
    partes = ruta.stem.split(" - ")
    nombre = partes[0].strip()
    modalidad = partes[1].strip()
    sede = partes[2].strip()

    snies = re.search(r"SNIES\s*:?\s*(\d+)", texto)  # en mayúscula sostenida en el folleto
    semestres = buscar_en_texto(r"DURACI[ÓO]N:?\s*(\d+)\s*semestres", texto)
    creditos = buscar_en_texto(r"\(\s*(\d+)\s*cr[ée]ditos\s*\)", texto)
    actualizado = buscar_en_texto(r"actualizada a\s+([a-záéíóú]+ de \d{4})", texto)

    sigla = crear_sigla(nombre, sede)
    if modalidad == "Distancia":
        sigla += "-D"

    return {
        "programa_id": quitar_tildes_y_espacios(f"{nombre}-{modalidad}-{sede}"),
        "sigla": sigla,
        "programa": nombre,
        "facultad": facultad,
        "nivel_formacion": NIVELES_DE_FORMACION.get(tipo, tipo),
        "modalidad": modalidad,
        "sede": sede,
        "snies": snies.group(1) if snies else None,
        "semestres": int(semestres) if semestres else None,
        "creditos_declarados": int(creditos) if creditos else None,
        "informacion_actualizada": actualizado,
        "archivo": str(ruta_relativa),
    }


def es_nota_y_no_asignatura(asignatura):
    """Algunas viñetas son notas o pasos para inscribirse, no materias."""
    if asignatura["creditos"] is not None:
        return False
    nombre = asignatura["nombre"]
    if len(nombre) > 60:
        return True
    return re.search(r"inscripci|men[úu] |bot[óo]n", nombre, re.IGNORECASE) is not None


def leer_pdf(ruta):
    documento = pymupdf.open(ruta)
    textos = []
    for pagina in documento:
        textos.append(pagina.get_text())
    texto = "\n".join(textos)
    programa = datos_del_programa(texto, ruta)

    asignaturas, avisos = [], []
    for pagina in documento:
        de_la_pagina, avisos_pagina = asignaturas_de_la_pagina(pagina)
        asignaturas += de_la_pagina
        avisos += avisos_pagina

    # Quitar repetidas (mismo nivel y mismo nombre)
    vistas = set()
    sin_repetir = []
    for asignatura in asignaturas:
        clave = (asignatura["nivel"], asignatura["nombre"])
        if clave not in vistas:
            vistas.add(clave)
            sin_repetir.append(asignatura)

    # Limpiar nombres: ligaduras como "ﬁ" -> "fi" y espacios dobles
    for asignatura in sin_repetir:
        nombre = unicodedata.normalize("NFKC", asignatura["nombre"])
        asignatura["nombre"] = re.sub(r"\s+", " ", nombre).strip()

    # Quitar las notas que no son materias
    limpias = []
    for asignatura in sin_repetir:
        if es_nota_y_no_asignatura(asignatura):
            avisos.append(f"Descartada (nota, no asignatura): {asignatura['nombre'][:50]}…")
        else:
            limpias.append(asignatura)
    for asignatura in limpias:
        if asignatura["creditos"] is None:
            avisos.append(f"Actividad sin créditos en el folleto: {asignatura['nombre']}")
            asignatura["creditos"] = 0

    # Ordenar por semestre y numerar dentro de cada semestre
    limpias.sort(key=lambda asignatura: asignatura["nivel"])
    filas = []
    contador_por_nivel = {}
    for asignatura in limpias:
        nivel = asignatura["nivel"]
        contador_por_nivel[nivel] = contador_por_nivel.get(nivel, 0) + 1
        orden = contador_por_nivel[nivel]
        filas.append({
            "asignatura_id": f"{programa['sigla']}-{nivel:02d}-{orden:02d}",  # ej.: IS-MED-05-03
            "programa_id": programa["programa_id"],
            "nivel": nivel,
            "nombre": asignatura["nombre"],
            "creditos": asignatura["creditos"],
            "orden": orden,
            "es_espacio_generico": PALABRAS_ELECTIVA.search(asignatura["nombre"]) is not None,
        })
    return programa, filas, avisos


def escribir_informe(programas, calidad):
    """Informe en Markdown para revisar la extracción sin abrir los CSV."""
    cuadran = 0
    total_asignaturas = 0
    for fila in calidad:
        total_asignaturas += fila["asignaturas"]
        if fila["estado"] == "OK":
            cuadran += 1
    nombres = set(p["programa"].lower() for p in programas)
    facultades = set(p["facultad"] for p in programas)

    texto = [
        "# Informe de calidad de la extracción",
        "",
        "Generado por `datos_python/extraer_planes.py`. No se edita a mano.",
        "",
        f"- Ofertas procesadas: {len(calidad)}",
        f"- Programas distintos: {len(nombres)}",
        f"- Facultades: {len(facultades)}",
        f"- Asignaturas extraídas: {total_asignaturas}",
        f"- Cuadran en créditos y niveles: {cuadran} de {len(calidad)}",
        "",
        "## Por revisar",
        "",
        "| Programa | Créditos declarados | Créditos extraídos | Observaciones |",
        "| --- | --- | --- | --- |",
    ]
    for fila in calidad:
        if fila["estado"] != "OK":
            texto.append(f"| {fila['programa_id']} | {fila['creditos_declarados']} | "
                         f"{fila['creditos_extraidos']} | {fila['observaciones']} |")

    texto += ["", "## Notas de todas las ofertas", "",
              "| Programa | Estado | Asignaturas | Observaciones |", "| --- | --- | --- | --- |"]
    for fila in calidad:
        observaciones = fila["observaciones"] if fila["observaciones"] else "—"
        texto.append(f"| {fila['programa_id']} | {fila['estado']} | {fila['asignaturas']} | {observaciones} |")

    archivo = CARPETA_PROYECTO / "docs" / "informe_calidad_extraccion.md"
    archivo.write_text("\n".join(texto) + "\n", encoding="utf-8")


def main():
    CARPETA_SALIDA.mkdir(parents=True, exist_ok=True)
    programas = []
    todas_las_asignaturas = []
    calidad = []

    for ruta in sorted(CARPETA_PDFS.rglob("*.pdf")):
        programa, asignaturas, avisos = leer_pdf(ruta)

        # Validación: ¿la suma de créditos da lo que dice el folleto?
        suma_creditos = 0
        niveles = set()
        electivas = 0
        for asignatura in asignaturas:
            suma_creditos += asignatura["creditos"]
            niveles.add(asignatura["nivel"])
            if asignatura["es_espacio_generico"]:
                electivas += 1

        estado = "OK" if suma_creditos == programa["creditos_declarados"] else "REVISAR"
        if programa["semestres"] and len(niveles) != programa["semestres"]:
            estado = "REVISAR"
            avisos.append(f"Niveles extraídos {len(niveles)} vs duración {programa['semestres']}")
        if programa["creditos_declarados"] and suma_creditos != programa["creditos_declarados"]:
            avisos.append(f"Créditos extraídos {suma_creditos} vs declarados {programa['creditos_declarados']}")

        programa["asignaturas"] = len(asignaturas)
        programa["creditos_extraidos"] = suma_creditos
        programa["espacios_genericos"] = electivas
        programas.append(programa)
        todas_las_asignaturas += asignaturas
        calidad.append({
            "programa_id": programa["programa_id"],
            "estado": estado,
            "creditos_declarados": programa["creditos_declarados"],
            "creditos_extraidos": suma_creditos,
            "niveles": len(niveles),
            "asignaturas": len(asignaturas),
            "observaciones": " | ".join(avisos),
        })

    pd.DataFrame(programas).to_csv(CARPETA_SALIDA / "programas.csv", index=False)
    pd.DataFrame(todas_las_asignaturas).to_csv(CARPETA_SALIDA / "plan_estudios.csv", index=False)
    pd.DataFrame(calidad).to_csv(CARPETA_SALIDA / "calidad_extraccion.csv", index=False)
    escribir_informe(programas, calidad)

    cuadran = sum(1 for fila in calidad if fila["estado"] == "OK")
    print(f"{len(calidad)} programas · {cuadran} cuadran en créditos · {len(calidad) - cuadran} por revisar")


if __name__ == "__main__":
    main()
