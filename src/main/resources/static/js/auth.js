const formulario = document.getElementById("loginForm");
const mensaje = document.getElementById("mensaje");
const botonIngresar = document.getElementById("btnIngresar");

formulario.addEventListener("submit", async function (evento) {

    evento.preventDefault();

    const documento = document.getElementById("documento").value.trim();
    const clave = document.getElementById("clave").value.trim();

    mensaje.className = "alert";
    mensaje.textContent = "";

    if (!documento || !/^\d{4}$/.test(clave)) {
        mostrarMensaje(
            "Ingresa un documento y un PIN válido de cuatro dígitos.",
            "error"
        );
        return;
    }

    botonIngresar.disabled = true;
    botonIngresar.textContent = "Validando información...";

    try {

        const resultado = await API.post("/api/auth/login", {
            documento: documento,
            clave: clave
        });

        if (!resultado.autenticado) {
            mostrarMensaje(resultado.mensaje, "error");
            return;
        }

        // Guardamos los datos de la sesión en esta pestaña.
        sessionStorage.setItem("sessionId", resultado.sessionId);
        sessionStorage.setItem("clienteId", resultado.clienteId);
        sessionStorage.setItem("documento", resultado.documento);
        sessionStorage.setItem("nombre", resultado.nombre);
        sessionStorage.setItem("saldo", resultado.saldo);

        mostrarMensaje("Inicio de sesión exitoso. Redirigiendo...", "success");

        window.location.href = "/dashboard.html";

    } catch (error) {

        let texto = error.message;

        if (error.status === 401) {
            const restantes = error.datos?.intentosRestantes;

            if (restantes !== undefined) {
                texto += ` Te quedan ${restantes} intentos.`;
            }
        }

        if (error.status === 423) {
            texto = error.message;
        }

        mostrarMensaje(texto, "error");

    } finally {

        botonIngresar.disabled = false;
        botonIngresar.textContent = "Ingresar a mi cuenta";

    }

});

function mostrarMensaje(texto, tipo) {

    mensaje.textContent = texto;
    mensaje.className = `alert ${tipo}`;

}