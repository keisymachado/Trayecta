// Trayecta: lógica de la página. El cálculo lo hace el backend; aquí solo se piden los datos y se pintan.

const TIPOS = { ELECTIVA: 'Electiva', CURSO_COMPLEMENTARIO: 'Curso complementario', CERTIFICACION: 'Certificación' };
const TIPOS_PLURAL = { ELECTIVA: 'Electivas', CURSO_COMPLEMENTARIO: 'Cursos complementarios', CERTIFICACION: 'Certificaciones' };
const ESTADOS = { REPETIR: 'repetir', REZAGADA: 'atrasada' };
const COLOR = { azul: '#04688a', naranja: '#ef7a0b', tinta: '#14212b', linea: '#ebe3d6', suave: '#56636c' };

// Los estudiantes son inventados; el nombre sale del número del id para que la demo se sienta real.
const NOMBRES = ['Valentina', 'Santiago', 'Mariana', 'Juan José', 'Sara', 'Samuel', 'Isabella', 'Matías', 'Daniela',
    'Sebastián', 'Laura', 'Alejandro', 'Manuela', 'Tomás', 'Salomé', 'Nicolás', 'Camila', 'David', 'Valeria', 'Andrés',
    'Luciana', 'Miguel Ángel', 'Antonella', 'Felipe', 'Juliana', 'Esteban', 'Paula', 'Emmanuel', 'Natalia', 'Julián'];
const APELLIDOS = ['Restrepo', 'Gómez', 'Zapata', 'Arango', 'Mosquera', 'Cardona', 'Montoya', 'Palacios', 'Ospina',
    'Henao', 'Rivas', 'Giraldo', 'Valencia', 'Córdoba', 'Londoño', 'Mejía', 'Asprilla', 'Correa'];

const estado = { ruta: null, meta: null, perfilMeta: null, radar: null, catalogoCargado: false };

const $ = (id) => document.getElementById(id);
const pct = (x) => `${Math.round(x * 100)} %`;
const puntos = (x) => (x * 100).toFixed(1).replace('.', ',');
const escapar = (t) => String(t ?? '').replace(/[&<>"']/g, (c) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
}[c]));

Chart.defaults.font.family = "'Figtree', system-ui, sans-serif";
Chart.defaults.color = COLOR.suave;

// ---------------- navegación ----------------
document.querySelectorAll('[data-vista]').forEach((b) => b.addEventListener('click', () => mostrarVista(b.dataset.vista)));
document.querySelectorAll('[data-ir]').forEach((b) => b.addEventListener('click', () => mostrarVista(b.dataset.ir)));

function mostrarVista(nombre) {
    document.querySelectorAll('.pestana').forEach((b) => b.classList.toggle('activa', b.dataset.vista === nombre));
    document.querySelectorAll('.vista').forEach((v) => { v.hidden = v.id !== `vista-${nombre}`; });
    window.scrollTo({ top: 0 });
    if (nombre === 'explorar' && !estado.catalogoCargado) cargarOferta();
    if (nombre === 'articulacion') cargarArticulacion();
}

function mostrarError(error) {
    const caja = document.createElement('div');
    caja.className = 'error';
    caja.textContent = `No se pudo cargar: ${error.message}`;
    document.querySelector('main').prepend(caja);
    setTimeout(() => caja.remove(), 6000);
}

// ---------------- selector de la demo ----------------
const selPrograma = $('sel-programa');
const selSemestre = $('sel-semestre');
const selEstudiante = $('sel-estudiante');

function llenarSemestres() {
    const semestresPorPrograma = { tecnologia: 6, psicologia: 9 };
    const maximo = semestresPorPrograma[selPrograma.value.split('-')[0]] ?? 10;
    const anterior = Number(selSemestre.value) || 6;
    selSemestre.innerHTML = '';
    for (let s = 2; s <= maximo; s++) selSemestre.add(new Option(`${s}.º`, s));
    selSemestre.value = Math.min(anterior, maximo);
}

async function llenarEstudiantes() {
    const lista = await Api.estudiantes(selPrograma.value, selSemestre.value);
    selEstudiante.innerHTML = '';
    lista.forEach((e) => selEstudiante.add(new Option(`${nombreDe(e.id)} (${e.id})`, e.id)));
    if (lista.length) await cargarRuta(lista[0].id);
}

selPrograma.addEventListener('change', async () => { llenarSemestres(); await llenarEstudiantes().catch(mostrarError); });
selSemestre.addEventListener('change', () => llenarEstudiantes().catch(mostrarError));
selEstudiante.addEventListener('change', () => cargarRuta(selEstudiante.value).catch(mostrarError));

function nombreDe(id) {
    const n = Number(String(id).replace(/\D/g, '')) || 0;
    return `${NOMBRES[n % NOMBRES.length]} ${APELLIDOS[(n * 7) % APELLIDOS.length]}`;
}

// ---------------- carga del estudiante ----------------
async function cargarRuta(id) {
    document.querySelector('main').classList.add('cargando');
    const ruta = await Api.ruta(id);
    estado.ruta = ruta;

    const nombre = nombreDe(ruta.estudianteId);
    $('u-nombre').textContent = nombre;
    $('u-avatar').textContent = nombre.split(' ').filter((_, i, a) => i === 0 || i === a.length - 1).map((p) => p[0]).join('');
    $('pestana-articulacion').hidden = !ruta.tieneArticulacion;

    pintarInicio(ruta);
    pintarPendientes(ruta);
    await cambiarMeta(ruta.perfilInteres || ruta.perfilMasAfin);
    await cargarOpciones();
    document.querySelector('main').classList.remove('cargando');
}

const perfilDe = (id) => estado.ruta.perfiles.find((p) => p.perfilId === id);

async function cambiarMeta(perfilId) {
    estado.perfilMeta = perfilId;
    pintarPerfiles(estado.ruta);
    const meta = await Api.meta(estado.ruta.estudianteId, perfilId);
    estado.meta = meta;
    pintarMeta(meta);
    pintarSugerencias(meta);
    pintarRadar(meta);
    pintarBrechas(meta);
    pintarRecomendaciones(meta);
    marcarGananciasEnOpciones();
}

// ---------------- mi inicio ----------------
function pintarInicio(ruta) {
    const nombre = nombreDe(ruta.estudianteId).split(' ')[0];
    $('i-saludo').innerHTML = `¡Hola, ${escapar(nombre)}!&nbsp;<span class="saludo-mano" aria-hidden="true">👋</span>`;
    $('i-contexto').textContent = `${ruta.programa} · ${ruta.semestreActual}.º de ${ruta.semestresDelPrograma} semestres`;

    const avance = ruta.progreso;
    $('k-avance').textContent = pct(avance.porcentaje);
    $('k-avance-barra').style.width = `${Math.min(100, avance.porcentaje * 100)}%`;
    $('k-avance-detalle').textContent = `${avance.creditosAprobados} de ${avance.creditosTotales} créditos`;
    $('k-promedio').textContent = ruta.promedio == null ? '—' : ruta.promedio.toFixed(1).replace('.', ',');
    $('k-promedio-detalle').textContent = ruta.asignaturasReprobadas
        ? `${ruta.asignaturasReprobadas} ${ruta.asignaturasReprobadas === 1 ? 'materia perdida' : 'materias perdidas'} en el camino`
        : 'sin materias perdidas';
    $('k-pendientes').textContent = Math.max(0, avance.creditosTotales - avance.creditosAprobados);
    $('k-pendientes-detalle').textContent = `${ruta.pendientes.length} asignaturas`;
    $('k-extra').textContent = ruta.formacionComplementaria;

    $('aviso').hidden = !ruta.aviso;
    $('aviso').textContent = ruta.aviso ?? '';
    pintarRecorrido(ruta);
}

function pintarMeta(meta) {
    const ruta = estado.ruta;
    $('i-meta').textContent = meta.nombre;
    let texto = `Hoy cubres el ${pct(meta.afinidad)} de lo que pide este perfil.`;
    if (!ruta.perfilInteres && meta.perfilId === ruta.perfilMasAfin) {
        texto = `Todavía no has escogido un perfil. Por lo que llevas, este es el que más se parece: cubres el ${pct(meta.afinidad)} de lo que pide.`;
    }
    $('i-meta-texto').textContent = texto;
}

// Dibuja los semestres como fichas redondeadas, una por semestre. Lo cursado en blanco, el actual en naranja
// con una chapa amarilla encima. Los colores y las letras los pone la hoja de estilos (clases rc-*).
function pintarRecorrido(ruta) {
    const svg = $('i-recorrido');
    const n = ruta.semestresDelPrograma;
    const actual = ruta.semestreActual;
    // El ancho del dibujo sigue al de la pantalla para que los números no queden diminutos en el celular.
    const W = Math.round(Math.max(300, svg.clientWidth || 1000));
    svg.setAttribute('viewBox', `0 0 ${W} 118`);
    const hueco = W < 500 ? 4 : 6, y = 50, alto = 24;
    const ancho = (W - hueco * (n - 1)) / n;
    const x = (s) => (s - 1) * (ancho + hueco);

    let html = '';
    for (let s = 1; s <= n; s++) {
        const clase = s < actual ? 'hecho' : s === actual ? 'actual' : 'pendiente';
        html += `<rect class="rc-${clase}" x="${x(s)}" y="${y}" width="${ancho}" height="${alto}" rx="${alto / 2}"/>
            <text class="rc-num ${s < actual ? 'rc-num--hecho' : s === actual ? 'rc-num--actual' : ''}" x="${x(s) + ancho / 2}" y="${y + alto + 20}" text-anchor="middle">${s}</text>`;
    }

    // Chapa "¡Vas aquí!" sobre el semestre actual, inclinada y recostada al borde para no salirse.
    const chapa = 96;
    const centro = Math.min(Math.max(x(actual) + ancho / 2, chapa / 2 + 4), W - chapa / 2 - 4);
    html += `<g transform="translate(${centro} 22) rotate(-4)">
            <rect class="rc-chapa" x="${-chapa / 2}" y="-15" width="${chapa}" height="30" rx="15"/>
            <text class="rc-hoy" y="5" text-anchor="middle">¡Vas aquí!</text></g>
        <text class="rc-extremo" x="0" y="${y + alto + 44}">INGRESO</text>
        <text class="rc-extremo" x="${W}" y="${y + alto + 44}" text-anchor="end">GRADO</text>`;
    svg.innerHTML = html;
}

function pintarSugerencias(meta) {
    const caja = $('i-sugerencias');
    const top = meta.recomendaciones.slice(0, 3);
    if (!top.length) {
        caja.innerHTML = '<p class="ayuda">Por ahora no hay opciones disponibles en tu semestre que sumen a este perfil.</p>';
        return;
    }
    caja.innerHTML = top.map((r) => `
        <article class="sugerencia">
            <span class="sugerencia__tipo">${TIPOS[r.tipo]}${r.creditos ? ` · ${r.creditos} créditos` : ''}</span>
            <span class="sugerencia__nombre">${escapar(r.nombre)}</span>
            <span class="sugerencia__dato">Te llevaría del <strong>${pct(meta.afinidad)}</strong> al <strong>${pct(Math.min(1, meta.afinidad + r.ganancia))}</strong> de este perfil${r.fortalece.length ? `, porque fortalece ${escapar(r.fortalece.join(', ').toLowerCase())}` : ''}.</span>
            <button class="boton boton--suave" data-simular="${escapar(r.oportunidadId)}">Probarla en ¿Y si…?</button>
        </article>`).join('');
}

$('i-sugerencias').addEventListener('click', (e) => {
    const id = e.target.dataset?.simular;
    if (!id) return;
    document.querySelectorAll('#opciones-sim input').forEach((i) => { i.checked = i.value === id; });
    actualizarBotonSimular();
    mostrarVista('ysi');
    simular();
});

// ---------------- mi camino ----------------
function pintarPerfiles(ruta) {
    const caja = $('chips-perfil');
    caja.innerHTML = ruta.perfiles.map((p) => `
        <button class="perfil" role="radio" aria-checked="${p.perfilId === estado.perfilMeta}" data-perfil="${escapar(p.perfilId)}">
            <span class="perfil__marca"></span>
            <span class="perfil__nombre">${escapar(p.nombre)}${p.perfilId === ruta.perfilMasAfin ? '<span class="perfil__mas-afin">el más cercano</span>' : ''}</span>
            <span class="perfil__barra"><div style="width:${p.afinidad * 100}%"></div></span>
            <span class="perfil__valor">${pct(p.afinidad)}</span>
        </button>`).join('');
}

$('chips-perfil').addEventListener('click', (e) => {
    const boton = e.target.closest('[data-perfil]');
    if (boton && boton.dataset.perfil !== estado.perfilMeta) cambiarMeta(boton.dataset.perfil).catch(mostrarError);
});

function partirEtiqueta(texto, ancho = 16) {
    const lineas = [];
    let actual = '';
    texto.split(' ').forEach((palabra) => {
        if (actual && (actual + ' ' + palabra).length > ancho) { lineas.push(actual); actual = palabra; }
        else actual = actual ? `${actual} ${palabra}` : palabra;
    });
    lineas.push(actual);
    return lineas;
}

function pintarRadar(meta) {
    $('titulo-radar').textContent = `Tus competencias frente a ${meta.nombre}`;
    estado.radar?.destroy();
    estado.radar = new Chart($('g-radar'), {
        type: 'radar',
        data: {
            labels: meta.brechas.map((b) => partirEtiqueta(b.nombre)),
            datasets: [
                {
                    label: 'Lo que pide el perfil',
                    data: meta.brechas.map((b) => b.requerido),
                    borderColor: COLOR.naranja, borderDash: [5, 4], borderWidth: 2,
                    backgroundColor: 'transparent', pointRadius: 0,
                },
                {
                    label: 'Lo que tienes',
                    data: meta.brechas.map((b) => b.actual),
                    borderColor: COLOR.azul, backgroundColor: 'rgba(4, 104, 138, 0.12)', borderWidth: 2,
                    pointRadius: 2.5, pointBackgroundColor: COLOR.azul,
                },
            ],
        },
        options: {
            maintainAspectRatio: false,
            plugins: {
                legend: { position: 'bottom', labels: { boxWidth: 18, boxHeight: 3, font: { weight: 600, size: 12 } } },
                tooltip: { backgroundColor: COLOR.tinta, cornerRadius: 10, callbacks: { label: (c) => `${c.dataset.label}: ${pct(c.raw)}` } },
            },
            scales: {
                r: {
                    min: 0, max: 1,
                    ticks: { stepSize: 0.5, display: false },
                    pointLabels: { font: { size: 12, weight: 600 }, color: COLOR.tinta },
                    grid: { color: COLOR.linea }, angleLines: { color: COLOR.linea },
                },
            },
            animation: { duration: 250 },
        },
    });
}

function pintarBrechas(meta) {
    $('lista-brechas').innerHTML = meta.brechas.map((b) => {
        const cubierta = b.falta < 0.01;
        return `
        <li>
            <div class="brecha__fila">
                <span>${escapar(b.nombre)}</span>
                <span class="brecha__cifras">${cubierta ? '<span class="brecha__ok">cubierta</span>' : `${pct(b.actual)} de ${pct(b.requerido)}`}</span>
            </div>
            <div class="brecha__barra" role="img" aria-label="${escapar(b.nombre)}: tienes ${pct(b.actual)}, el perfil pide ${pct(b.requerido)}">
                <div class="brecha__actual" style="width:${Math.min(100, b.actual * 100)}%"></div>
                <div class="brecha__meta" style="left:calc(${b.requerido * 100}% - 1px)"></div>
            </div>
        </li>`;
    }).join('');
}

function pintarRecomendaciones(meta) {
    const caja = $('lista-recomendaciones');
    if (!meta.recomendaciones.length) {
        caja.innerHTML = '<p class="ayuda">No hay opciones disponibles que sumen a este perfil en tu semestre.</p>';
        return;
    }
    caja.innerHTML = meta.recomendaciones.map((r) => `
        <div class="fila-opcion">
            <div class="fila-opcion__cuerpo">
                <div class="fila-opcion__nombre">${escapar(r.nombre)}</div>
                <div class="fila-opcion__detalle">${TIPOS[r.tipo]}${r.fortalece.length ? ` · fortalece ${escapar(r.fortalece.join(', ').toLowerCase())}` : ''}</div>
            </div>
            <div class="fila-opcion__puntos"><strong>${pct(Math.min(1, meta.afinidad + r.ganancia))}</strong><span>te llevaría a</span></div>
        </div>`).join('');
}

function pintarPendientes(ruta) {
    const caja = $('pendientes');
    if (!ruta.pendientes.length) {
        caja.innerHTML = '<p class="ayuda">Ya aprobaste todas las asignaturas del plan.</p>';
        return;
    }
    pintarSemestres(caja, ruta.pendientes, (a) => `
        <span>${escapar(a.nombre)}${ESTADOS[a.estado] ? `<span class="marca-estado marca-estado--${a.estado}">${ESTADOS[a.estado]}</span>` : ''}</span>
        <small>${a.creditos} cr.</small>`);
}

function pintarSemestres(caja, asignaturas, fila) {
    const porNivel = {};
    asignaturas.forEach((a) => { (porNivel[a.nivel] ??= []).push(a); });
    caja.innerHTML = Object.keys(porNivel).sort((a, b) => a - b).map((nivel) => `
        <div class="semestre">
            <h3>Semestre ${nivel}</h3>
            <ul>${porNivel[nivel].map((a) => `<li class="${a.espacioGenerico ? 'generica' : ''}">${fila(a)}</li>`).join('')}</ul>
        </div>`).join('');
}

// ---------------- ¿y si…? ----------------
async function cargarOpciones() {
    const opciones = await Api.opciones(estado.ruta.estudianteId);
    const caja = $('opciones-sim');
    $('caja-sim').hidden = true;
    if (!opciones.length) {
        caja.innerHTML = '<p class="ayuda">Ya no te quedan opciones por tomar.</p>';
    } else {
        caja.innerHTML = Object.keys(TIPOS).map((tipo) => {
            const deEsteTipo = opciones.filter((o) => o.tipo === tipo);
            if (!deEsteTipo.length) return '';
            return `
            <div class="grupo-opciones">
                <h2>${TIPOS_PLURAL[tipo]}</h2>
                <div class="grupo-opciones__lista">${deEsteTipo.map((o) => `
                    <label class="opcion">
                        <input type="checkbox" value="${escapar(o.oportunidadId)}">
                        <span>
                            <span class="opcion__nombre">${escapar(o.nombre)}</span><br>
                            <span class="opcion__detalle" data-detalle="${escapar(o.oportunidadId)}">${o.creditos ? `${o.creditos} créditos` : 'sin créditos'}</span>
                        </span>
                    </label>`).join('')}
                </div>
            </div>`;
        }).join('');
    }
    marcarGananciasEnOpciones();
    actualizarBotonSimular();
}

// Al lado de cada opción muestra cuánto suma al perfil meta, si suma algo.
function marcarGananciasEnOpciones() {
    if (!estado.meta) return;
    const ganancias = Object.fromEntries(estado.meta.recomendaciones.map((r) => [r.oportunidadId, r.ganancia]));
    document.querySelectorAll('#opciones-sim [data-detalle]').forEach((span) => {
        const base = span.textContent.split(' · ')[0];
        const g = ganancias[span.dataset.detalle];
        span.innerHTML = g ? `${escapar(base)} · te llevaría al <b>${pct(Math.min(1, estado.meta.afinidad + g))}</b> de tu meta` : escapar(base);
    });
}

$('opciones-sim').addEventListener('change', actualizarBotonSimular);

function seleccionadas() {
    return [...document.querySelectorAll('#opciones-sim input:checked')].map((i) => i.value);
}

function actualizarBotonSimular() {
    const n = seleccionadas().length;
    $('btn-simular').disabled = n === 0 || n > 10;
    $('sim-nota').textContent = n > 10 ? 'Máximo 10 a la vez.'
        : n === 0 ? 'Escoge al menos una opción.'
        : n === 1 ? '1 opción escogida' : `${n} opciones escogidas`;
}

$('btn-simular').addEventListener('click', () => simular());

async function simular() {
    try {
        const sim = await Api.simular(estado.ruta.estudianteId, seleccionadas());
        $('caja-sim').hidden = false;
        $('sim-aviso').textContent = sim.superaElectivasPendientes
            ? `Ojo: solo te quedan ${sim.electivasPendientes} espacio(s) de electiva. La simulación las incluye igual para que puedas comparar.`
            : 'En gris, cómo estás hoy. En azul, cómo quedarías si apruebas lo que escogiste.';
        const despues = Object.fromEntries(sim.despues.map((p) => [p.perfilId, p.afinidad]));
        $('resultado-sim').innerHTML = `
            <div class="leyenda"><span class="l-antes">Hoy</span><span class="l-despues">Con lo que escogiste</span></div>` +
            sim.antes.map((p) => {
                const d = despues[p.perfilId] ?? p.afinidad;
                const sube = Math.round((d - p.afinidad) * 100);
                return `
                <div class="comparacion__fila ${p.perfilId === estado.perfilMeta ? 'es-meta' : ''}">
                    <span class="comparacion__nombre">${escapar(p.nombre)}</span>
                    <div class="comparacion__barra comparacion__barra--antes"><div style="width:${p.afinidad * 100}%"></div></div>
                    <span class="comparacion__valor">${pct(p.afinidad)}</span>
                    <div class="comparacion__barra comparacion__barra--despues"><div style="width:${d * 100}%"></div></div>
                    <span class="comparacion__valor comparacion__valor--despues">${pct(d)}${sube > 0 ? `<em>+${sube}</em>` : ''}</span>
                </div>`;
            }).join('');
        $('caja-sim').scrollIntoView({ behavior: 'smooth', block: 'start' });
    } catch (e) { mostrarError(e); }
}

// ---------------- paso a ingeniería ----------------
async function cargarArticulacion() {
    if (!estado.ruta?.tieneArticulacion) return;
    try {
        const art = await Api.articulacion(estado.ruta.estudianteId);
        $('art-aviso').textContent = art.aviso;
        $('art-creditos').textContent = art.creditosCoincidentesAprobados;
        $('art-creditos-detalle').textContent = `de los ${art.creditosDestino} que tiene la Ingeniería`;
        $('art-coinciden').textContent = art.coincidencias.length;
        $('art-faltan').textContent = art.faltarian.length;
        $('art-faltan-detalle').textContent = `${art.faltarian.reduce((s, a) => s + a.creditos, 0)} créditos`;

        $('tabla-coincidencias').querySelector('tbody').innerHTML = art.coincidencias.map((c) => `
            <tr>
                <td>${escapar(c.origen)}</td><td>${escapar(c.destino)}</td>
                <td class="num">${c.nivelDestino}</td><td class="num">${c.creditosDestino}</td>
                <td>${escapar(c.tipo)}</td>
                <td>${c.aprobadaPorElEstudiante ? '<span class="si">Sí</span>' : '<span class="no">Aún no</span>'}</td>
            </tr>`).join('');
        pintarSemestres($('lista-faltantes'), art.faltarian,
            (a) => `<span>${escapar(a.nombre)}</span><small>${a.creditos} cr.</small>`);
    } catch (e) { mostrarError(e); }
}

// ---------------- explorar ----------------
let programas = [];

async function cargarOferta() {
    try {
        const [resumen, lista] = await Promise.all([Api.resumenCatalogo(), Api.programas()]);
        estado.catalogoCargado = true;
        programas = lista;
        $('oferta-cifras').innerHTML = [
            ['Ofertas académicas', resumen.ofertas, `${resumen.programas} programas en ${resumen.facultades} facultades`],
            ['Asignaturas', resumen.asignaturas, 'sacadas de los PDF'],
            ['Electivas sin nombre', resumen.espaciosGenericos, `${resumen.creditosEnEspaciosGenericos} créditos que se escogen sin guía`],
            ['En el piloto', lista.filter((p) => p.piloto).length, 'programas con competencias'],
        ].map(([etiqueta, valor, detalle]) => `
            <div class="cifra"><span class="cifra__etiqueta">${etiqueta}</span>
            <strong class="cifra__valor">${valor}</strong><span class="cifra__detalle">${detalle}</span></div>`).join('');

        [...new Set(lista.map((p) => p.facultad))].sort().forEach((f) => $('f-facultad').add(new Option(f, f)));
        [...new Set(lista.map((p) => p.nivelFormacion))].sort().forEach((n) => $('f-nivel').add(new Option(n, n)));
        pintarProgramas();
    } catch (e) { mostrarError(e); }
}

$('f-facultad').addEventListener('change', pintarProgramas);
$('f-nivel').addEventListener('change', pintarProgramas);

function pintarProgramas() {
    const f = $('f-facultad').value;
    const n = $('f-nivel').value;
    $('tabla-programas').querySelector('tbody').innerHTML = programas
        .filter((p) => (!f || p.facultad === f) && (!n || p.nivelFormacion === n))
        .map((p) => `
            <tr>
                <td>${escapar(p.nombre)}${p.piloto ? '<span class="piloto">piloto</span>' : ''}</td>
                <td>${escapar(p.facultad)}</td><td>${escapar(p.nivelFormacion)}</td>
                <td>${escapar(p.sede)} · ${escapar(p.modalidad)}</td>
                <td class="num">${p.semestres ?? '—'}</td>
                <td class="num">${p.creditos ?? '—'}${p.creditosCuadran ? '' : ' <span title="La suma de las asignaturas del folleto no coincide con el total que declara">*</span>'}</td>
                <td class="num">${p.espaciosGenericos}</td>
                <td><button class="enlace" data-programa="${escapar(p.id)}">Ver plan</button></td>
            </tr>`).join('');
}

$('tabla-programas').addEventListener('click', async (e) => {
    const id = e.target.dataset?.programa;
    if (!id) return;
    try {
        const plan = await Api.plan(id);
        const p = plan.programa;
        $('dlg-titulo').textContent = `${p.nombre} · ${p.sede}`;
        $('dlg-detalle').textContent = `${p.nivelFormacion} · ${p.modalidad} · SNIES ${p.snies ?? 'no aparece en el folleto'} · ${p.creditos} créditos · información a ${p.informacionActualizada ?? 'sin fecha'}. En rojo, las electivas sin nombre.`;
        pintarSemestres($('dlg-niveles'), plan.asignaturas,
            (a) => `<span>${escapar(a.nombre)}</span><small>${a.creditos} cr.</small>`);
        $('dlg-plan').showModal();
    } catch (err) { mostrarError(err); }
});
$('dlg-cerrar').addEventListener('click', () => $('dlg-plan').close());


let esperaRedibujo;
window.addEventListener('resize', () => {
    clearTimeout(esperaRedibujo);
    esperaRedibujo = setTimeout(() => { if (estado.ruta) pintarRecorrido(estado.ruta); }, 150);
});

// ---------------- arranque ----------------
llenarSemestres();
llenarEstudiantes().catch(mostrarError);
