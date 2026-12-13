# Trayecta

Trayecta: tu ruta académica, de la primera materia al perfil que quieres.

Propuesta para el reto técnico de la Unidad de Estrategia del Dato y Analítica de la
Universidad Católica Luis Amigó.

**El problema.** El estudiante ve su plan como una lista de materias, pero no sabe qué
competencias le deja cada una ni qué escoger para llegar al perfil que quiere. En el plan
oficial de Ingeniería de Sistemas, por ejemplo, las 6 electivas aparecen sin nombre y no
hay ninguna materia de desarrollo web, seguridad o nube.

**La propuesta.** Un modelo que conecta tres cosas que hoy están separadas: el plan de
estudios, la oferta de electivas, cursos y certificaciones, y los perfiles profesionales
que la propia Universidad publica. Con eso:

- **El estudiante** ve su avance, qué tanto cubre de cada perfil, sus brechas, qué le
  conviene tomar y cómo cambiaría su perfil si toma algo ("¿y si tomo…?").
- **El tecnólogo** ve qué materias de su plan coinciden con la Ingeniería de Sistemas.
- **La Universidad** (en Power BI) ve hacia dónde se forman los estudiantes, qué le falta al
  plan y a quién acompañar.

## Alcance

| Capa | Qué tiene |
| --- | --- |
| Catálogo | Los 37 planes oficiales de pregrado, tecnología y técnico laboral (21 programas, 6 facultades, 2.037 asignaturas), extraídos de los PDF de la página de la Universidad |
| Piloto | Ingeniería de Sistemas, Tecnología en Desarrollo de Software y Psicología (Medellín): competencias, perfiles oficiales y 780 estudiantes sintéticos. Psicología se agregó para probar que el modelo funciona en una carrera que no es de tecnología |
| Articulación | Coincidencias entre los dos planes del piloto |

## Estructura: qué hay en cada carpeta

```
trayecta/
├── data/                      TODOS LOS DATOS (entrada y salida)
│   ├── fuentes/planes_pdf/    Fuente original: los PDF oficiales de cada programa, por facultad y nivel
│   ├── catalogo/              Lo extraído de los PDF: programas, 2.037 materias y su revisión de calidad
│   ├── piloto/                Propuesta del piloto: competencias, perfiles, electivas/cursos y qué enseña cada materia
│   ├── sinteticos/            Los 780 estudiantes simulados y su historial de notas
│   └── powerbi/               Las tablas listas para el tablero (modelo estrella: dim_ y hecho_)
├── datos_python/              PROCESAMIENTO DE DATOS (Python)
│   ├── extraer_planes.py      Lee los PDF y crea data/catalogo/
│   ├── generar_estudiantes.py Simula los estudiantes y crea data/sinteticos/
│   ├── preparar_powerbi.py    Calcula dominio, afinidad y recomendaciones y crea data/powerbi/
│   └── pruebas/               Pruebas que revisan que los datos estén bien
├── backend/                   APLICACIÓN: API en Java + Spring Boot (también sirve la web)
├── frontend/                  APLICACIÓN: la web del estudiante (HTML, CSS, JavaScript y Chart.js)
├── powerbi/                   TABLERO para el equipo de análisis (.pbix y su tema de colores)
└── Dockerfile                 Cómo se despliega la app en la nube (Render)
```

**Flujo:** PDF oficiales → `datos_python` → `data` → app web (estudiante) y Power BI (equipo de análisis).

## Cómo correrlo

### 1. Datos (Python 3.11 o superior)

```bash
pip install -r datos_python/requirements.txt
python datos_python/extraer_planes.py        # PDF → data/catalogo/
python datos_python/generar_estudiantes.py   # → data/sinteticos/
python -m pytest datos_python/pruebas        # revisa los datos
```

Los CSV ya vienen generados en el repositorio; este paso solo hace falta si se cambia algo.

### 2. Base de datos (PostgreSQL)

```sql
CREATE DATABASE trayecta;
```

Usuario y clave por defecto: `postgres` / `postgres`. Se cambian con las variables
`DB_URL`, `DB_USUARIO` y `DB_CLAVE`.

### 3. Backend y frontend (Java 21 y Maven)

```bash
cd backend
mvn spring-boot:run
```

Al arrancar, el backend crea las tablas, carga los CSV y calcula la afinidad de todos los
estudiantes. Después:

- App: http://localhost:8080
- Documentación de la API: http://localhost:8080/swagger-ui.html

Sin PostgreSQL instalado se puede usar una base en memoria:
`mvn spring-boot:run -Dspring-boot.run.profiles=h2`

### 4. Pruebas del backend

```bash
cd backend
mvn test
```

## El modelo, en tres reglas

1. **Dominio de una competencia:** cada materia aprobada suma `nivel de aporte (1 a 3) × nota / 5`.
   Doce puntos son el 100 %.
2. **Afinidad con un perfil:** por cada competencia que pide el perfil, qué parte del nivel
   pedido ya se tiene (sin pasar del 100 %), promediada según su importancia.
3. **Recomendación:** se simula que el estudiante aprueba cada opción disponible y se ordenan
   por cuánto sube su afinidad con el perfil que escogió.

La lógica vive en `backend/src/main/java/com/keisymachado/trayecta/motor/MotorCompetencias.java`.

## Datos y privacidad

- Los planes de estudio y los perfiles son públicos y reales.
- Las competencias de cada materia son una propuesta para validar con los docentes.
- Los estudiantes son inventados: no se usaron datos personales (Ley 1581 de 2012).
- Para usar datos reales basta con reemplazar `data/sinteticos/` por una exportación
  anonimizada del sistema académico con las mismas columnas.

