# Diccionario de datos

Qué significa cada tabla y cada columna. Las tablas viven como CSV en `data/` y el
backend las carga en PostgreSQL con los mismos nombres de columna (en camelCase).

Tipos: **texto**, **entero**, **decimal**, **booleano** (`True`/`False`), **fecha** (texto `AAAA-S`).

## Catálogo (`data/catalogo/`) — datos reales de los PDF oficiales

### programas.csv — una fila por oferta (programa + sede + modalidad)

| Columna | Tipo | Significado | Ejemplo |
| --- | --- | --- | --- |
| programa_id | texto | Identificador único armado con nombre, modalidad y sede | ingenieria-de-sistemas-presencial-medellin |
| sigla | texto | Código corto: iniciales del programa + sede | IS-MED |
| programa | texto | Nombre del programa como aparece en el folleto | Ingeniería de Sistemas |
| facultad | texto | Una de las 6 facultades | Ingenierías y Arquitectura |
| nivel_formacion | texto | Profesional universitario, Tecnológico o Técnico laboral | Profesional universitario |
| modalidad | texto | Presencial, Híbrida o Distancia | Presencial |
| sede | texto | Ciudad, o "Varias sedes" | Medellín |
| snies | texto | Código del programa en el SNIES; vacío si el folleto no lo trae | 11846 |
| semestres | entero | Duración en semestres según el folleto | 10 |
| creditos_declarados | entero | Créditos totales que dice el folleto | 150 |
| informacion_actualizada | texto | Fecha de actualización que dice el pie del folleto | enero de 2025 |
| archivo | texto | Ruta del PDF de donde salió | Ingenierías y Arquitectura/Pregrado/… |
| asignaturas | entero | Asignaturas extraídas | 53 |
| creditos_extraidos | entero | Suma de créditos extraídos (para validar) | 150 |
| espacios_genericos | entero | Asignaturas sin nombre propio: electivas, bancos, líneas de profundización | 6 |

### plan_estudios.csv — una fila por asignatura de cada plan

| Columna | Tipo | Significado | Ejemplo |
| --- | --- | --- | --- |
| asignatura_id | texto | Sigla del programa + nivel + orden dentro del nivel | IS-MED-05-03 |
| programa_id | texto | Programa al que pertenece | ingenieria-de-sistemas-presencial-medellin |
| nivel | entero | Nivel o semestre del plan | 5 |
| nombre | texto | Nombre de la asignatura como aparece en el folleto | Bases de Datos I |
| creditos | entero | Créditos académicos (0 si el folleto no los trae) | 3 |
| orden | entero | Posición dentro del nivel | 3 |
| es_espacio_generico | booleano | True si es una electiva, banco o línea de profundización sin nombre | False |

### calidad_extraccion.csv — resultado de validar cada programa

| Columna | Tipo | Significado |
| --- | --- | --- |
| programa_id | texto | Programa |
| estado | texto | OK si cuadran créditos y niveles; REVISAR si no |
| creditos_declarados | entero | Lo que dice el folleto |
| creditos_extraidos | entero | Lo que suman las asignaturas extraídas |
| niveles | entero | Niveles distintos extraídos |
| asignaturas | entero | Asignaturas extraídas |
| observaciones | texto | Diferencias, notas descartadas y actividades sin créditos |

## Piloto (`data/piloto/`) — modelo de competencias, propuesta para validar con docentes

### competencias.csv

| Columna | Tipo | Significado | Ejemplo |
| --- | --- | --- | --- |
| competencia_id | texto | Código | C04 |
| nombre | texto | Nombre corto | Bases de datos y SQL |
| grupo | texto | Desarrollo, Datos, Infraestructura, Gestión, Fundamentos o Transversal | Datos |
| descripcion | texto | Qué sabe hacer quien la domina | Modelar consultar y administrar datos estructurados |

### asignatura_competencia.csv — qué desarrolla cada asignatura del piloto

| Columna | Tipo | Significado |
| --- | --- | --- |
| asignatura_id | texto | Asignatura del plan (IS-MED o TDS-MED) |
| competencia_id | texto | Competencia que desarrolla |
| nivel | entero | 1 tangencial, 2 importante, 3 central |
| razon | texto | Por qué se asignó, en una frase |

### perfiles.csv — perfiles ocupacionales oficiales

| Columna | Tipo | Significado |
| --- | --- | --- |
| perfil_id | texto | Código: sigla corta del programa + perfil (IS-DAT) |
| programa_id | texto | Programa que publica ese perfil |
| nombre | texto | Nombre del perfil como lo publica la Universidad |
| descripcion_oficial | texto | Descripción tomada del folleto |

### perfil_competencia.csv — qué pide cada perfil

| Columna | Tipo | Significado |
| --- | --- | --- |
| perfil_id | texto | Perfil |
| competencia_id | texto | Competencia que pide |
| dominio_requerido | decimal | Dominio que pide, de 0 a 1 |
| peso | entero | Importancia de 1 a 5 dentro del perfil |

### oportunidades.csv — electivas, cursos complementarios y certificaciones

| Columna | Tipo | Significado |
| --- | --- | --- |
| oportunidad_id | texto | EL = electiva, CC = curso complementario, CE = certificación |
| nombre | texto | Nombre |
| tipo | texto | electiva, curso_complementario o certificacion |
| creditos | entero | Créditos (solo las electivas tienen) |
| nivel_minimo | entero | Desde qué semestre tiene sentido tomarla |
| programas | texto | Siglas de los programas donde aplica, separadas por "|" |
| fuente | texto | "catálogo propuesto" o "certificación de la industria" |

### oportunidad_competencia.csv — igual que asignatura_competencia, para las oportunidades

### equivalencias_articulacion.csv — coincidencias Tecnología → Ingeniería

| Columna | Tipo | Significado |
| --- | --- | --- |
| origen_id | texto | Asignatura de la Tecnología en Desarrollo de Software |
| destino_id | texto | Asignatura de la Ingeniería de Sistemas |
| tipo | texto | mismo nombre, mismo nivel de inglés, nombre parecido o contenido parecido (por validar) |
| nota | texto | Explicación corta |

## Sintéticos (`data/sinteticos/`) — inventados, no son personas reales

### estudiantes.csv

| Columna | Tipo | Significado |
| --- | --- | --- |
| estudiante_id | texto | Código inventado (EST-0001) |
| programa_id | texto | Programa del piloto |
| semestre_actual | entero | Semestre que está cursando |
| cohorte | fecha | Semestre en que entró |
| perfil_interes | texto | Perfil que dice que le interesa, o SIN_DEFINIR |
| inclinacion_simulada | texto | Perfil hacia el que se simuló su comportamiento. Solo existe porque los datos son inventados: sirve para comprobar que el modelo lo detecta |

### historial.csv — un intento por fila

| Columna | Tipo | Significado |
| --- | --- | --- |
| estudiante_id | texto | Estudiante |
| item_id | texto | Asignatura u oportunidad |
| tipo_item | texto | ASIGNATURA u OPORTUNIDAD |
| espacio_id | texto | Si es una electiva, el espacio genérico del plan que llena |
| periodo | fecha | Semestre en que la cursó |
| nota | decimal | De 0 a 5; vacía en cursos complementarios y certificaciones |
| estado | texto | APROBADO (nota de 3.0 o más) o REPROBADO |

## Resultados (tablas que calcula el backend, las lee Power BI)

| Tabla | Columnas | Significado |
| --- | --- | --- |
| resultado_afinidad | estudiante_id, perfil_id, afinidad, es_el_mas_afin | Afinidad de 0 a 1 de cada estudiante con cada perfil de su programa |
| resultado_dominio | estudiante_id, competencia_id, dominio | Dominio de 0 a 1 de cada estudiante en cada competencia |
