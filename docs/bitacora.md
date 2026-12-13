
## 10 de diciembre — Entender el problema

[Qué entendí del reto, qué preguntas me hice, por qué decidí que el problema central es que
el estudiante no ve la relación entre sus materias, las electivas y los perfiles.]

## 10 de diciembre — Usar los planes reales

[Descargué los PDF de la página de la Universidad. Al revisar el de Sistemas vi que las 6
electivas no tienen nombre y que no hay materias de desarrollo web, seguridad ni nube.]

## 10 de diciembre — Extraer los 37 planes

[Primero probé con pdfplumber y los encabezados salían revueltos ("(150 créditos)" ilegible).
Cambié a PyMuPDF. Los PDF están hechos en Illustrator y el texto no sale en orden: tocó leer
por posición. Problemas: nombres partidos, viñetas separadas, ligaduras "ﬁ", notas que
parecían materias. Resultado: 35 de 37 cuadran; Contaduría (156 vs 158) y Arquitectura
(155 vs 159) quedaron reportados sin "arreglarlos" a ojo.]

## 10 de diciembre — Piloto con dos programas

[Por qué Sistemas y la Tecnología en Desarrollo de Software: son de mi campo y puedo
defender qué competencia desarrolla cada materia. Por qué no los 37: hace falta un experto
de cada facultad.]

## 10 de diciembre — Perfiles oficiales

[Usé los perfiles ocupacionales que publica cada plan en vez de inventar perfiles.]

## 10 de diciembre — Cómo medir la afinidad

[Cobertura ponderada en vez de similitud coseno o machine learning, y por qué.
Calibración: con 9 puntos para el 100 % de dominio casi todos los de último semestre salían
por encima del 90 %; con 12 los perfiles se separan desde 6.º. Comprobación: desde 6.º
semestre el perfil más afín coincide con la inclinación simulada en 7 de cada 10 estudiantes.]

## 10 de diciembre — Datos sintéticos

[Por qué no datos reales (Ley 1581). Qué reglas tiene el generador.]

## 10 de diciembre — Arquitectura

[Python para los datos, Java + Spring Boot para la lógica, PostgreSQL, frontend sin
framework, Power BI para directivos. Por qué el backend guarda los resultados para que
Power BI no repita la lógica.]

## Retos

1.
2.
3.

## Qué haría con más tiempo

- Prerrequisitos entre materias.
- Validar la matriz de competencias con docentes.
- Probar con estudiantes reales.
