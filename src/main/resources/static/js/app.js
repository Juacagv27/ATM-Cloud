const nombreUsuario = document.getElementById("nombreUsuario");
const saludoUsuario = document.getElementById("saludoUsuario");
const saldoUsuario = document.getElementById("saldoUsuario");
const userAvatar = document.getElementById("userAvatar");
const btnCerrarSesion = document.getElementById("btnCerrarSesion");

const TIEMPO_INACTIVIDAD = 180000;
const INTERVALO_VERIFICACION = 60000;

let temporizadorInactividad;
let intervaloVerificacion;
let cerrandoSesion = false;

function formatearMoneda(valor) {

    return new Intl.NumberFormat("es-CO", {
        style: "currency",
        currency: "COP",
        maximumFractionDigits: 0
    }).format(Number(valor));

}

function cargarInformacion(cliente) {

    const nombre = cliente.nombre || "Usuario";

    nombreUsuario.textContent = nombre;
    saludoUsuario.textContent = `¡Bienvenido, ${nombre}!`;

    userAvatar.textContent = nombre.charAt(0).toUpperCase();

    saldoUsuario.textContent = formatearMoneda(cliente.saldo);

}

async function validarSesion() {

    if (!sessionStorage.getItem("sessionId")) {
        window.location.replace("/");
        return false;
    }

    try {

        const sesion = await API.get("/api/auth/sesion");

        if (!sesion.activa) {
            finalizarSesion("Tu sesión ha expirado.");
            return false;
        }

        const clienteGuardado = {
            nombre: sessionStorage.getItem("nombre"),
            saldo: sessionStorage.getItem("saldo")
        };

        cargarInformacion(clienteGuardado);

        return true;

    } catch (error) {

        finalizarSesion("Tu sesión no está disponible. Ingresa nuevamente.");
        return false;

    }

}

function reiniciarTemporizador() {

    if (cerrandoSesion) return;

    clearTimeout(temporizadorInactividad);

    temporizadorInactividad = setTimeout(() => {

        finalizarSesion(
            "Tu sesión se cerró por 180 segundos de inactividad."
        );

    }, TIEMPO_INACTIVIDAD);

}

async function verificarSesionPeriodicamente() {

    if (cerrandoSesion) return;

    try {

        const sesion = await API.get("/api/auth/sesion");

        if (!sesion.activa) {
            finalizarSesion("Tu sesión ha expirado.");
        }

    } catch (error) {

        finalizarSesion("Tu sesión ha expirado o ya no está disponible.");

    }

}

async function cerrarSesionManual() {

    if (cerrandoSesion) return;

    await finalizarSesion("Has cerrado tu sesión correctamente.", true);

}

async function finalizarSesion(mensaje, manual = false) {

    if (cerrandoSesion) return;

    cerrandoSesion = true;

    clearTimeout(temporizadorInactividad);
    clearInterval(intervaloVerificacion);

    if (manual) {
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

// Cerrar sesión manualmente.
btnCerrarSesion.addEventListener("click", cerrarSesionManual);

// Inicializar el panel.
async function iniciarDashboard() {

    const sesionValida = await validarSesion();

    if (!sesionValida) return;

    reiniciarTemporizador();

    intervaloVerificacion = setInterval(
        verificarSesionPeriodicamente,
        INTERVALO_VERIFICACION
    );

}

iniciarDashboard();