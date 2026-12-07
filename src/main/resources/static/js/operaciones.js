const nombreUsuario = document.getElementById("nombreUsuario");
const userAvatar = document.getElementById("userAvatar");

const formulario = document.getElementById("operationForm");
const formularioOperacion = document.getElementById("formularioOperacion");
const resultadoOperacion = document.getElementById("resultadoOperacion");

const tituloOperacion = document.getElementById("tituloOperacion");
const descripcionOperacion = document.getElementById("descripcionOperacion");
const textoAyuda = document.getElementById("textoAyuda");

const grupoDestino = document.getElementById("grupoDestino");
const documentoDestino = document.getElementById("documentoDestino");
const valorInput = document.getElementById("valor");

const mensajeError = document.getElementById("mensajeError");
const btnOperar = document.getElementById("btnOperar");
const btnCerrarSesion = document.getElementById("btnCerrarSesion");
const btnVolverInicio = document.getElementById("btnVolverInicio");

const TIEMPO_INACTIVIDAD = 180000;

let temporizadorInactividad;
let cerrandoSesion = false;
let tipoOperacion = new URLSearchParams(window.location.search).get("tipo");

const configuracion = {

    retiro: {
        titulo: "Retirar dinero",
        descripcion: "Retira dinero de tu cuenta mediante el cajero.",
        ayuda: "Indica cuánto dinero deseas retirar. La operación dependerá de la disponibilidad de billetes del cajero.",
        boton: "Confirmar retiro",
        endpoint: "/api/transacciones/retiro"
    },

    consignacion: {
        titulo: "Consignar dinero",
        descripcion: "Agrega dinero al saldo de tu cuenta.",
        ayuda: "Indica el valor que deseas consignar a tu cuenta bancaria.",
        boton: "Confirmar consignación",
        endpoint: "/api/transacciones/consignacion"
    },

    transferencia: {
        titulo: "Transferir dinero",
        descripcion: "Envía dinero a otro cliente de ATM Cloud.",
        ayuda: "Ingresa el documento del destinatario y el valor que deseas transferir.",
        boton: "Confirmar transferencia",
        endpoint: "/api/transacciones/transferencia"
    }

};

function formatearMoneda(valor) {

    return new Intl.NumberFormat("es-CO", {
        style: "currency",
        currency: "COP",
        maximumFractionDigits: 0
    }).format(Number(valor));

}

function mostrarError(texto) {

    mensajeError.textContent = texto;
    mensajeError.className = "alert error operation-error";

}

function ocultarError() {

    mensajeError.textContent = "";
    mensajeError.className = "alert operation-error";

}

function configurarPantalla() {

    const configuracionActual = configuracion[tipoOperacion];

    if (!configuracionActual) {
        window.location.replace("/dashboard.html");
        return false;
    }

    tituloOperacion.textContent = configuracionActual.titulo;
    descripcionOperacion.textContent = configuracionActual.descripcion;
    textoAyuda.textContent = configuracionActual.ayuda;
    btnOperar.textContent = configuracionActual.boton;

    if (tipoOperacion === "transferencia") {
        grupoDestino.style.display = "block";
        documentoDestino.required = true;
    }

    return true;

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
            "Tu sesión no está disponible. Ingresa nuevamente.",
            false
        );

        return false;

    }

}

function reiniciarTemporizador() {

    if (cerrandoSesion || !formularioOperacion.isConnected) return;

    clearTimeout(temporizadorInactividad);

    temporizadorInactividad = setTimeout(() => {

        finalizarSesion(
            "Tu sesión se cerró por 180 segundos de inactividad.",
            false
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
            // Se continúa con la limpieza local.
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

function mostrarResultado(datos) {

    formularioOperacion.style.display = "none";
    resultadoOperacion.style.display = "block";

    document.getElementById("mensajeResultado").textContent =
        datos.mensaje || "Tu operación se realizó correctamente.";

    document.getElementById("resultadoTipo").textContent =
        datos.tipo;

    document.getElementById("resultadoValor").textContent =
        formatearMoneda(datos.valor);

    document.getElementById("resultadoSaldo").textContent =
        formatearMoneda(datos.saldoActual);

    // Guardamos el saldo actualizado para el dashboard.
    sessionStorage.setItem("saldo", datos.saldoActual);

    if (tipoOperacion === "transferencia") {

        document.getElementById("filaDestino").style.display = "flex";

        document.getElementById("resultadoDestino").textContent =
            formatearMoneda(datos.saldoDestinoActual);

    }

    // La operación terminó, pero la sesión continúa activa.
    clearTimeout(temporizadorInactividad);

    cerrandoSesion = true;

}

async function realizarOperacion(evento) {

    evento.preventDefault();

    ocultarError();

    const valor = Number(valorInput.value);

    if (!Number.isSafeInteger(valor) || valor <= 0) {
        mostrarError("Ingresa un valor entero positivo.");
        return;
    }

    const documento = sessionStorage.getItem("documento");

    let datos = {
        valor: valor
    };

    if (tipoOperacion === "retiro" || tipoOperacion === "consignacion") {

        datos.documento = documento;

    }

    if (tipoOperacion === "transferencia") {

        const destino = documentoDestino.value.trim();

        if (!destino) {
            mostrarError("Ingresa el documento del destinatario.");
            return;
        }

        if (destino === documento) {
            mostrarError("No puedes transferir dinero a tu propia cuenta.");
            return;
        }

        datos.documentoOrigen = documento;
        datos.documentoDestino = destino;

    }

    btnOperar.disabled = true;
    btnOperar.textContent = "Procesando operación...";

    try {

        const respuesta = await API.post(
            configuracion[tipoOperacion].endpoint,
            datos
        );

        if (!respuesta.operacionExitosa) {
            mostrarError(respuesta.mensaje || "No fue posible realizar la operación.");
            return;
        }

        mostrarResultado(respuesta);

    } catch (error) {

        if (error.status === 401) {

            await finalizarSesion(
                "Tu sesión ha expirado. Ingresa nuevamente.",
                false
            );

            return;

        }

        mostrarError(error.message);

    } finally {

        if (!cerrandoSesion) {

            btnOperar.disabled = false;
            btnOperar.textContent = configuracion[tipoOperacion].boton;

        }

    }

}

// Detectar actividad del usuario.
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

formulario.addEventListener("submit", realizarOperacion);

btnCerrarSesion.addEventListener("click", cerrarSesionManual);

btnVolverInicio.addEventListener("click", () => {

    window.location.href = "/dashboard.html";

});

// Inicializar módulo.
async function iniciarOperaciones() {

    if (!configurarPantalla()) return;

    const sesionValida = await validarSesion();

    if (!sesionValida) return;

    reiniciarTemporizador();

}

iniciarOperaciones();