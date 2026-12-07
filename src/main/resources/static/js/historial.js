const nombreUsuario = document.getElementById("nombreUsuario");
const userAvatar = document.getElementById("userAvatar");

const cuerpoHistorial = document.getElementById("cuerpoHistorial");
const tablaHistorial = document.getElementById("tablaHistorial");
const cargando = document.getElementById("cargando");
const historialVacio = document.getElementById("historialVacio");

const mensajeError = document.getElementById("mensajeError");
const filtroTipo = document.getElementById("filtroTipo");

const btnActualizar = document.getElementById("btnActualizar");
const btnCerrarSesion = document.getElementById("btnCerrarSesion");

const TIEMPO_INACTIVIDAD = 180000;

let movimientos = [];
let temporizadorInactividad;
let cerrandoSesion = false;

function formatearMoneda(valor) {

    return new Intl.NumberFormat("es-CO", {
        style: "currency",
        currency: "COP",
        maximumFractionDigits: 0
    }).format(Number(valor));

}

function formatearFecha(fecha) {

    if (!fecha) return "Fecha no disponible";

    const fechaConvertida = new Date(fecha);

    if (Number.isNaN(fechaConvertida.getTime())) {
        return "Fecha no disponible";
    }

    return fechaConvertida.toLocaleString("es-CO", {
        dateStyle: "short",
        timeStyle: "short"
    });

}

function obtenerDocumento(cliente) {

    if (!cliente) return "No aplica";

    if (typeof cliente === "string") {
        return cliente;
    }

    return cliente.documento || cliente.nombre || "No disponible";

}

function normalizarMovimiento(transaccion, direccion) {

    const tipo = String(transaccion.tipo || "").toUpperCase();

    return {
        id: transaccion.id,
        tipo: tipo,
        direccion: direccion,
        valor: Number(transaccion.valor || 0),
        fecha: transaccion.fecha,
        origen: obtenerDocumento(transaccion.clienteOrigen),
        destino: obtenerDocumento(transaccion.clienteDestino)
    };

}

function obtenerEtiqueta(movimiento) {

    if (movimiento.tipo === "TRANSFERENCIA") {
        return movimiento.direccion === "RECIBIDA"
            ? "TRANSFERENCIA RECIBIDA"
            : "TRANSFERENCIA ENVIADA";
    }

    return movimiento.tipo;

}

function crearCelda(texto, clase = "") {

    const celda = document.createElement("td");

    celda.textContent = texto;

    if (clase) {
        celda.className = clase;
    }

    return celda;

}

function renderizarHistorial() {

    const filtro = filtroTipo.value;

    const filtrados = movimientos.filter(movimiento => {

        if (filtro === "TODOS") return true;

        return movimiento.tipo === filtro;

    });

    cuerpoHistorial.replaceChildren();

    document.getElementById("totalMovimientos").textContent =
        movimientos.length;

    document.getElementById("totalRetiros").textContent =
        movimientos.filter(m => m.tipo === "RETIRO").length;

    document.getElementById("totalRecibidas").textContent =
        movimientos.filter(m =>
            m.tipo === "TRANSFERENCIA" &&
            m.direccion === "RECIBIDA"
        ).length;

    if (filtrados.length === 0) {

        tablaHistorial.style.display = "none";
        historialVacio.style.display = "block";

        return;

    }

    historialVacio.style.display = "none";
    tablaHistorial.style.display = "table";

    filtrados.forEach(movimiento => {

        const fila = document.createElement("tr");

        fila.appendChild(
            crearCelda(formatearFecha(movimiento.fecha))
        );

        const celdaTipo = document.createElement("td");
        const etiqueta = document.createElement("span");

        etiqueta.className = "history-type " +
            movimiento.tipo.toLowerCase();

        etiqueta.textContent = obtenerEtiqueta(movimiento);

        celdaTipo.appendChild(etiqueta);
        fila.appendChild(celdaTipo);

        fila.appendChild(crearCelda(movimiento.origen));
        fila.appendChild(crearCelda(movimiento.destino));

        fila.appendChild(
            crearCelda(
                formatearMoneda(movimiento.valor),
                "history-amount"
            )
        );

        cuerpoHistorial.appendChild(fila);

    });

}

function mostrarError(texto) {

    mensajeError.textContent = texto;
    mensajeError.className = "alert error history-error";

}

function ocultarError() {

    mensajeError.textContent = "";
    mensajeError.className = "alert history-error";

}

async function cargarHistorial() {

    cargando.style.display = "block";
    tablaHistorial.style.display = "none";
    historialVacio.style.display = "none";
    btnActualizar.disabled = true;

    ocultarError();

    try {

        const clienteId = sessionStorage.getItem("clienteId");

        if (!clienteId) {
            throw new Error("No se encontró la información del cliente.");
        }

        const [realizadas, recibidas] = await Promise.all([

            API.get(`/api/transacciones/historial/${clienteId}`),

            API.get(`/api/transacciones/recibidas/${clienteId}`)

        ]);

        movimientos = [

            ...realizadas.map(transaccion =>
                normalizarMovimiento(transaccion, "REALIZADA")
            ),

            ...recibidas.map(transaccion =>
                normalizarMovimiento(transaccion, "RECIBIDA")
            )

        ];

        movimientos.sort((a, b) =>
            new Date(b.fecha).getTime() -
            new Date(a.fecha).getTime()
        );

        renderizarHistorial();

    } catch (error) {

        if (error.status === 401) {

            await finalizarSesion(
                "Tu sesión ha expirado. Ingresa nuevamente.",
                false
            );

            return;

        }

        mostrarError(
            error.message || "No fue posible consultar el historial."
        );

    } finally {

        cargando.style.display = "none";
        btnActualizar.disabled = false;

    }

}

async function validarSesion() {

    if (!sessionStorage.getItem("sessionId")) {
        window.location.replace("/");
        return false;
    }

    try {

        const sesion = await API.get("/api/auth/sesion");

        if (!sesion.activa) {

            await finalizarSesion(
                "Tu sesión ha expirado.",
                false
            );

            return false;

        }

        const nombre = sessionStorage.getItem("nombre") || "Usuario";

        nombreUsuario.textContent = nombre;
        userAvatar.textContent = nombre.charAt(0).toUpperCase();

        return true;

    } catch (error) {

        await finalizarSesion(
            "Tu sesión ya no está disponible.",
            false
        );

        return false;

    }

}

function reiniciarTemporizador() {

    if (cerrandoSesion) return;

    clearTimeout(temporizadorInactividad);

    temporizadorInactividad = setTimeout(() => {

        finalizarSesion(
            "Tu sesión se cerró por 180 segundos de inactividad.",
            true
        );

    }, TIEMPO_INACTIVIDAD);

}

async function finalizarSesion(mensaje, solicitarCierre = true) {

    if (cerrandoSesion) return;

    cerrandoSesion = true;

    clearTimeout(temporizadorInactividad);

    if (solicitarCierre && sessionStorage.getItem("sessionId")) {

        try {
            await API.post("/api/auth/logout", {});
        } catch (error) {
            // Se limpian los datos locales aunque el servidor no responda.
        }

    }

    sessionStorage.clear();

    alert(mensaje);

    window.location.replace("/");

}

async function cerrarSesionManual() {

    await finalizarSesion(
        "Has cerrado tu sesión correctamente.",
        true
    );

}

filtroTipo.addEventListener("change", renderizarHistorial);

btnActualizar.addEventListener("click", cargarHistorial);

btnCerrarSesion.addEventListener("click", cerrarSesionManual);

[
    "click",
    "mousemove",
    "keydown",
    "scroll",
    "touchstart"
].forEach(evento => {

    document.addEventListener(evento, reiniciarTemporizador, {
        passive: true
    });

});

async function iniciarHistorial() {

    const sesionValida = await validarSesion();

    if (!sesionValida) return;

    reiniciarTemporizador();

    await cargarHistorial();

}

iniciarHistorial();