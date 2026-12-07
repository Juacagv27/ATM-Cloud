const API = {

    async solicitar(url, opciones = {}) {

        const encabezados = {
            "Content-Type": "application/json",
            ...(opciones.headers || {})
        };

        const sessionId = sessionStorage.getItem("sessionId");

        if (sessionId) {
            encabezados["X-Session-Id"] = sessionId;
        }

        const respuesta = await fetch(url, {
            ...opciones,
            headers: encabezados
        });

        const datos = await respuesta.json().catch(() => ({}));

        if (!respuesta.ok) {
            const error = new Error(
                datos.mensaje || "No fue posible completar la solicitud"
            );

            error.status = respuesta.status;
            error.datos = datos;

            throw error;
        }

        return datos;
    },

    post(url, datos) {
        return this.solicitar(url, {
            method: "POST",
            body: JSON.stringify(datos)
        });
    },

    get(url) {
        return this.solicitar(url, {
            method: "GET"
        });
    }

};