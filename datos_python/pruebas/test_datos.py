"""Pruebas de los datos que producen los scripts de Python."""
from pathlib import Path

import pandas as pd

DATA = Path(__file__).resolve().parents[2] / "data"


def test_se_extrajeron_los_37_programas():
    programas = pd.read_csv(DATA / "catalogo" / "programas.csv")
    assert len(programas) == 37
    assert programas["sigla"].is_unique


def test_sistemas_medellin_cuadra_con_el_folleto():
    plan = pd.read_csv(DATA / "catalogo" / "plan_estudios.csv")
    sistemas = plan[plan["programa_id"] == "ingenieria-de-sistemas-presencial-medellin"]
    assert sistemas["creditos"].sum() == 150
    assert sistemas["nivel"].nunique() == 10
    assert sistemas["es_espacio_generico"].sum() == 6


def test_los_codigos_de_asignatura_son_unicos():
    plan = pd.read_csv(DATA / "catalogo" / "plan_estudios.csv")
    assert plan["asignatura_id"].is_unique


def test_toda_asignatura_del_piloto_tiene_competencias():
    plan = pd.read_csv(DATA / "catalogo" / "plan_estudios.csv")
    aportes = pd.read_csv(DATA / "piloto" / "asignatura_competencia.csv")
    piloto = plan[plan["asignatura_id"].str.match(r"^(IS|TDS|PS)-MED-") & ~plan["es_espacio_generico"]]
    sin_competencias = set(piloto["asignatura_id"]) - set(aportes["asignatura_id"])
    assert not sin_competencias


def test_las_equivalencias_apuntan_a_asignaturas_que_existen():
    plan = pd.read_csv(DATA / "catalogo" / "plan_estudios.csv")
    equivalencias = pd.read_csv(DATA / "piloto" / "equivalencias_articulacion.csv")
    ids = set(plan["asignatura_id"])
    assert set(equivalencias["origen_id"]) <= ids
    assert set(equivalencias["destino_id"]) <= ids


def test_las_notas_estan_entre_0_y_5():
    historial = pd.read_csv(DATA / "sinteticos" / "historial.csv")
    notas = historial["nota"].dropna()
    assert notas.between(0, 5).all()
    assert ((historial["estado"] == "APROBADO") == (historial["nota"].fillna(5) >= 3)).all()


def test_tablas_de_power_bi():
    carpeta = DATA / "powerbi"
    estudiantes = pd.read_csv(carpeta / "dim_estudiante.csv")
    afinidad = pd.read_csv(carpeta / "hecho_afinidad.csv")
    dominio = pd.read_csv(carpeta / "hecho_dominio.csv")
    assert len(estudiantes) == 780
    assert afinidad["afinidad"].between(0, 1).all()
    assert dominio["dominio"].between(0, 1).all()
    # cada estudiante tiene exactamente un perfil "más afín"
    assert (afinidad.groupby("estudiante_id")["es_el_mas_afin"].sum() == 1).all()


def test_psicologia_tiene_perfiles_y_estudiantes():
    perfiles = pd.read_csv(DATA / "piloto" / "perfiles.csv")
    estudiantes = pd.read_csv(DATA / "sinteticos" / "estudiantes.csv")
    assert (perfiles["programa_id"] == "psicologia-presencial-medellin").sum() == 5
    assert (estudiantes["programa_id"] == "psicologia-presencial-medellin").sum() == 240
