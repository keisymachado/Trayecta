// Llamadas al backend. Todas devuelven el JSON o lanzan un error con el mensaje del servidor.
const Api = (() => {
    async function pedir(url, opciones) {
        const respuesta = await fetch(url, opciones);
        if (!respuesta.ok) {
            let mensaje = `Error ${respuesta.status}`;
            try {
                const cuerpo = await respuesta.json();
                mensaje = cuerpo.detail || mensaje;
            } catch (_) { /* la respuesta no era JSON */ }
            throw new Error(mensaje);
        }
        return respuesta.json();
    }

    const q = encodeURIComponent;

    return {
        estudiantes: (programa, semestre) => pedir(`/api/estudiantes?programa=${q(programa)}&semestre=${semestre}`),
        ruta: (id) => pedir(`/api/estudiantes/${q(id)}/ruta`),
        meta: (id, perfil) => pedir(`/api/estudiantes/${q(id)}/meta/${q(perfil)}`),
        opciones: (id) => pedir(`/api/estudiantes/${q(id)}/opciones`),
        simular: (id, oportunidades) => pedir(`/api/estudiantes/${q(id)}/simulacion`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ oportunidades }),
        }),
        articulacion: (id) => pedir(`/api/estudiantes/${q(id)}/articulacion`),
        resumenCatalogo: () => pedir('/api/catalogo/resumen'),
        programas: () => pedir('/api/programas'),
        plan: (programa) => pedir(`/api/programas/${q(programa)}/plan`),
        buscar: (texto) => pedir(`/api/asignaturas?q=${q(texto)}`),
    };
})();
