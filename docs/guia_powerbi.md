# Tablero de Power BI

Archivo: `data/Trayecta_estilo.pbix`. Lee las tablas de `data/powerbi/`, que se generan con:

```
python datos_python/preparar_powerbi.py
```

Power BI no calcula nada del modelo: la afinidad, el dominio y las recomendaciones ya vienen
calculadas desde Python, así el tablero y la web muestran los mismos números.

## Modelo

Estrella: tablas `dim_` (estudiante, perfil, competencia, oportunidad, programa) y tablas
`hecho_` (afinidad, dominio, brecha, recomendación, historial, plan de estudios). Relaciones
de uno a varios por el id de cada dimensión, con filtro en una sola dirección.

Los CSV usan punto decimal, por eso el archivo tiene la configuración regional en inglés
(Estados Unidos); en español Power BI lee 4.4 como 44.

## Páginas

| Página | Para quién | Qué responde |
| --- | --- | --- |
| Mi progreso | Estudiante | Avance, promedio, notas por semestre y materias perdidas |
| Mis competencias | Estudiante | Qué tanto domina cada competencia según sus notas |
| Mis caminos y oportunidades | Estudiante | Afinidad con cada perfil, brechas y qué le conviene tomar |
| Vista de la Unidad | Universidad | Hacia dónde se orientan por semestre, a quién acompañar, materias con más reprobación |
| Calidad de los datos | Universidad | Cuántos planes cuadran y cuántas electivas no tienen nombre |

En las páginas del estudiante hay una segmentación por estudiante sincronizada entre las tres.
La Vista de la Unidad excluye 1.º y 2.º semestre porque todavía no hay materias suficientes
para hablar de perfiles.

## Medidas principales

```DAX
Estudiantes = DISTINCTCOUNT ( dim_estudiante[estudiante_id] )
Afinidad = AVERAGE ( hecho_afinidad[afinidad] )
Dominio = AVERAGE ( hecho_dominio[dominio] )

Tasa de reprobación =
DIVIDE (
    COUNTROWS ( FILTER ( hecho_historial, hecho_historial[estado] = "REPROBADO" ) ),
    COUNTROWS ( FILTER ( hecho_historial, NOT ISBLANK ( hecho_historial[nota] ) ) )
)
```

## Colores

Los mismos de la web (`data/tema_trayecta_powerbi.json`): azul `#04688A` para lo que tiene
el estudiante y naranja `#EF7A0B` para lo que pide el perfil.
