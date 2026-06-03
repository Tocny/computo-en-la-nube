/**
 * Para la gestión del catálogo de autos.
 * Proporciona CRUD (listar, crear, editar, eliminar) 
 * e integración con los endpoints de Resilience4j (Circuit Breaker y TimeLimiter).
 * 
 */

/**
 * Almacena el objeto Auto que se está editando actualmente en el modal.
 * @type {Object|null}
 */
let autoEnEdicion = null;

/**
 * Carga la lista de autos desde GET /listar y la muestra en la tabla.
 * 
 * @async
 * @function cargarAutos
 * @returns {void}
 * @throws {Error} Si la petición falla (error de red o respuesta no válida), se registra en consola.
 */
function cargarAutos() {
    fetch('/listar')
        .then(response => response.json())
        .then(autos => {
            const tbody = document.getElementById('tablaAutos');
            tbody.innerHTML = ''; // Limpia el cuerpo de la tabla

            autos.forEach(auto => {
                const row = tbody.insertRow();
                row.className = 'hover:bg-gray-50 transition';

                // Columna ID
                let cell = row.insertCell(0);
                cell.className = 'px-4 py-2 text-sm text-gray-700';
                cell.innerText = auto.id;

                // Columna Marca
                cell = row.insertCell(1);
                cell.className = 'px-4 py-2 text-sm font-medium text-gray-900';
                cell.innerText = auto.marca;

                // Columna Modelo
                cell = row.insertCell(2);
                cell.className = 'px-4 py-2 text-sm text-gray-700';
                cell.innerText = auto.modelo;

                // Columna Año
                cell = row.insertCell(3);
                cell.className = 'px-4 py-2 text-sm text-gray-700';
                cell.innerText = auto.anio;

                // Columna Precio (formato moneda mexicana)
                cell = row.insertCell(4);
                cell.className = 'px-4 py-2 text-sm font-mono text-gray-800';
                cell.innerText = '$' + auto.precio.toLocaleString('es-MX', { minimumFractionDigits: 2 });

                // Columna de acciones (botones Editar / Eliminar)
                const cellAcciones = row.insertCell(5);
                cellAcciones.className = 'px-4 py-2 whitespace-nowrap';

                const btnEditar = document.createElement('button');
                btnEditar.innerText = 'Editar';
                btnEditar.className = 'bg-amber-500 hover:bg-amber-600 text-white text-xs font-medium py-1 px-3 rounded-full mr-2 transition';
                btnEditar.onclick = () => abrirModalEditar(auto);

                const btnEliminar = document.createElement('button');
                btnEliminar.innerText = 'Eliminar';
                btnEliminar.className = 'bg-red-500 hover:bg-red-600 text-white text-xs font-medium py-1 px-3 rounded-full transition';
                btnEliminar.onclick = () => eliminarAuto(auto.id);

                cellAcciones.appendChild(btnEditar);
                cellAcciones.appendChild(btnEliminar);
            });
        })
        .catch(err => console.error('Error al cargar autos:', err));
}

/**
 * Abre el modal de edición y carga los datos del auto seleccionado.
 * Asigna los valores actuales a los campos del formulario y muestra el modal.
 * 
 * @function abrirModalEditar
 * @param {Object} auto - Objeto Auto con los datos a editar.
 * @param {number|string} auto.id   - Identificador único.
 * @param {string} auto.marca       - Marca del vehículo.
 * @param {string} auto.modelo      - Modelo del vehículo.
 * @param {string} auto.anio        - Año del vehiculo.
 * @param {number} auto.precio      - Precio del vehiculo.
 * @returns {void}
 */
function abrirModalEditar(auto) {
    autoEnEdicion = auto;
    document.getElementById('editId').value = auto.id;
    document.getElementById('editMarca').value = auto.marca;
    document.getElementById('editModelo').value = auto.modelo;
    document.getElementById('editAnio').value = auto.anio;
    document.getElementById('editPrecio').value = auto.precio;
    document.getElementById('modalEditar').classList.remove('hidden');
}

/**
 * Cierra el modal de edición y limpia la variable global autoEnEdicion.
 * 
 * @function cerrarModal
 * @returns {void}
 */
function cerrarModal() {
    document.getElementById('modalEditar').classList.add('hidden');
    autoEnEdicion = null;
}

/**
 * Envía los datos editados al servidor mediante PUT /actualizar/{id}.
 * Valida que todos los campos estén completos, muestra un alert si hay error
 * y refresca la tabla al finalizar correctamente.
 * 
 * @async
 * @function guardarEdicion
 * @returns {void}
 * @throws {Error} Si la petición falla (error de red), se muestra un alert.
 */
function guardarEdicion() {
    if (!autoEnEdicion) return;

    const id = autoEnEdicion.id;
    const autoActualizado = {
        marca: document.getElementById('editMarca').value.trim(),
        modelo: document.getElementById('editModelo').value.trim(),
        anio: document.getElementById('editAnio').value.trim(),
        precio: parseFloat(document.getElementById('editPrecio').value)
    };

    if (!autoActualizado.marca || !autoActualizado.modelo || !autoActualizado.anio || isNaN(autoActualizado.precio)) {
        alert('Por favor completa todos los campos correctamente.');
        return;
    }

    fetch(`/actualizar/${id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(autoActualizado)
    })
        .then(res => {
            if (res.ok) {
                cerrarModal();
                cargarAutos(); // Refresca la tabla
            } else {
                alert('Error al actualizar el auto');
            }
        })
        .catch(err => alert('Error de red: ' + err.message));
}

/**
 * Crea un nuevo auto con los datos del formulario principal (POST /crear).
 * Valida los campos, envía la petición, refresca la tabla y limpia el formulario.
 * 
 * @async
 * @function crearAuto
 * @returns {void}
 * @throws {Error} Si la respuesta no es ok, se lanza y se captura para mostrar alert.
 */
function crearAuto() {
    const marca = document.getElementById('marca').value.trim();
    const modelo = document.getElementById('modelo').value.trim();
    const anio = document.getElementById('anio').value.trim();
    const precio = parseFloat(document.getElementById('precio').value);

    if (!marca || !modelo || !anio || isNaN(precio)) {
        alert('Completa todos los campos del nuevo auto.');
        return;
    }

    const nuevoAuto = { marca, modelo, anio, precio };

    fetch('/crear', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(nuevoAuto)
    })
        .then(response => {
            if (!response.ok) throw new Error('Error al crear');
            return response.json();
        })
        .then(() => {
            cargarAutos();
            // Limpiar formulario
            document.getElementById('marca').value = '';
            document.getElementById('modelo').value = '';
            document.getElementById('anio').value = '';
            document.getElementById('precio').value = '';
        })
        .catch(err => alert('No se pudo agregar: ' + err.message));
}

/**
 * Elimina un auto por su ID, previa confirmación del usuario (DELETE /eliminar/{id}).
 * 
 * @async
 * @function eliminarAuto
 * @param {number|string} id - Identificador único del auto a eliminar.
 * @returns {void}
 * @throws {Error} Si la petición falla (error de red), se muestra un alert.
 */
function eliminarAuto(id) {
    if (confirm(`¿Eliminar el auto con ID ${id}?`)) {
        fetch(`/eliminar/${id}`, { method: 'DELETE' })
            .then(res => {
                if (res.ok) cargarAutos();
                else alert('Error al eliminar');
            })
            .catch(err => alert('Error de red'));
    }
}

/**
 * Prueba el endpoint /con-falla/{id} (Circuit Breaker con excepción).
 * Muestra el JSON de respuesta en el área de resultados, resaltando en rojo si es fallback
 * o en verde si es respuesta normal.
 * 
 * @async
 * @function probarCircuitBreaker
 * @returns {void}
 * @throws {Error} Si la petición falla, muestra el error en el área de resultados.
 */
function probarCircuitBreaker() {
    const id = document.getElementById('testId').value;
    const resultadoDiv = document.getElementById('resultadoTest');
    const pre = document.getElementById('resultadoJson');
    
    fetch(`/con-falla/${id}`)
        .then(response => response.json())
        .then(data => {
            pre.textContent = JSON.stringify(data, null, 2);
            resultadoDiv.classList.remove('hidden');
            // Resaltar visualmente si es fallback
            if (data.marca === 'FALLBACK') {
                pre.style.backgroundColor = '#fee2e2';
            } else {
                pre.style.backgroundColor = '#e6f7e6';
            }
        })
        .catch(err => {
            pre.textContent = 'Error: ' + err.message;
            resultadoDiv.classList.remove('hidden');
        });
}

/**
 * Prueba el endpoint /con-latencia/{id} (TimeLimiter con timeout).
 * Muestra primero un mensaje de espera, luego el JSON de respuesta.
 * Resalta en rojo si es fallback por latencia, en verde si es normal.
 * 
 * @async
 * @function probarTimeLimiter
 * @returns {void}
 * @throws {Error} Si la petición falla, muestra el error en el área de resultados.
 */
function probarTimeLimiter() {
    const id = document.getElementById('testId').value;
    const resultadoDiv = document.getElementById('resultadoTest');
    const pre = document.getElementById('resultadoJson');
    
    // Mostrar mensaje de espera
    pre.textContent = 'Esperando respuesta (timeout de 2 segundos)...';
    resultadoDiv.classList.remove('hidden');
    pre.style.backgroundColor = '#fff3cd';
    
    fetch(`/con-latencia/${id}`)
        .then(response => response.json())
        .then(data => {
            pre.textContent = JSON.stringify(data, null, 2);
            if (data.marca === 'LATENCY') {
                pre.style.backgroundColor = '#fee2e2';
            } else {
                pre.style.backgroundColor = '#e6f7e6';
            }
        })
        .catch(err => {
            pre.textContent = 'Error: ' + err.message;
            pre.style.backgroundColor = '#fee2e2';
        });
}

// Al cargar la página se obtiene la lista de autos.
cargarAutos();