package com.app.servicio_autos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Controlador REST que expone los endpoints del catálogo de autos.
 * 
 * Proporciona operaciones CRUD  y dos endpoints adicionales que demuestran el uso de Resilience4j
 * 
 */
@RestController
public class AutoController {

    private static final Logger log = LoggerFactory.getLogger(AutoController.class);

    @Autowired
    private AutoRepository autoRepository;

    @Autowired
    private AutoService autoService;   // Servicio con los métodos de Resilience4j

    /**
     * Obtiene la lista completa de todos los autos almacenados.
     *
     * @return Lista de objetos {@link Auto}
     */
    @GetMapping("/listar")
    public List<Auto> listar() {
        log.info("GET /listar");
        return autoRepository.findAll();
    }

    /**
     * Busca y retorna un auto por su identificador.
     *
     * @param id Identificador único del auto.
     * @return {@code ResponseEntity} con el auto encontrado y código 200 OK,
     *         o 404 Not Found si no existe.
     */
    @GetMapping("/ver/{id}")
    public ResponseEntity<Auto> ver(@PathVariable Long id) {
        log.info("GET /ver/{}", id);
        Optional<Auto> auto = autoRepository.findById(id);
        return auto.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    /**
     * Crea un nuevo auto en el catálogo.
     * El ID se asigna automáticamente.
     *
     * @param auto Objeto Auto recibido en el cuerpo de la petición.
     * @return {@code ResponseEntity} con el auto creado y 201 Created.
     */
    @PostMapping("/crear")
    public ResponseEntity<Auto> crear(@RequestBody Auto auto) {
        log.info("POST /crear");
        Auto nuevo = autoRepository.save(auto);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
    }

    /**
     * Actualiza los datos de un auto existente.
     *
     * @param id             Identificador del auto a actualizar.
     * @param autoActualizado Objeto con los nuevos datos (el ID del path prevalece).
     * @return {@code ResponseEntity} con el auto actualizado y código 200 OK,
     *         o 404 Not Found si el ID no existe.
     */
    @PutMapping("/actualizar/{id}")
    public ResponseEntity<Auto> actualizar(@PathVariable Long id, @RequestBody Auto autoActualizado) {
        log.info("PUT /actualizar/{}", id);
        autoActualizado.setId(id);
        Optional<Auto> existente = autoRepository.findById(id);
        if (existente.isPresent()) {
            Auto actualizado = autoRepository.save(autoActualizado);
            return ResponseEntity.ok(actualizado);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Elimina un auto del catálogo por su ID.
     *
     * @param id Identificador del auto a eliminar.
     * @return {@code ResponseEntity} con mensaje de éxito y código 200 OK,
     *         o 404 Not Found con mensaje de error si el ID no existe.
     */
    @DeleteMapping("/eliminar/{id}")
    public ResponseEntity<String> eliminar(@PathVariable Long id) {
        log.info("DELETE /eliminar/{}", id);
        if (autoRepository.deleteById(id)) {
            return ResponseEntity.ok("Auto con ID " + id + " eliminado correctamente.");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("No se encontró un auto con ID: " + id);
        }
    }

    /**
     * Endpoint de prueba que simula una respuesta lenta (2 segundos de espera).
     * Útil para probar timeouts y tolerancia a fallos.
     *
     * @return Mensaje indicando que la respuesta fue retardada.
     * @throws InterruptedException Si el hilo es interrumpido durante la pausa.
     */
    @GetMapping("/lento")
    public ResponseEntity<String> lento() throws InterruptedException {
        log.info("GET /lento - iniciando");
        Thread.sleep(2000);
        return ResponseEntity.ok("Respuesta lenta después de 2 segundos");
    }

    /**
     * Endpoint que utiliza Circuit Breaker con Resilience4j.
     * Si el ID es inválido (0 o negativo), se activa el fallback y se retorna
     * un auto por defecto (marca "FALLBACK").
     *
     * @param id Identificador del auto.
     * @return {@code ResponseEntity} con el auto encontrado o el fallback.
     */
    @GetMapping("/con-falla/{id}")
    public ResponseEntity<Auto> obtenerAutoConCircuitBreaker(@PathVariable Long id) {
        log.info("GET /con-falla/{}", id);
        Auto resultado = autoService.buscarAutoConCircuitBreaker(id);
        return ResponseEntity.ok(resultado);
    }

    /**
     * Endpoint que utiliza TimeLimiter con Resilience4j.
     * La operación simula una latencia de 5 segundos, pero el timeout está
     * configurado a 2 segundos, por lo que siempre se activa el fallback,
     * retornando un auto por defecto (marca "LATENCY").
     *
     * @param id Identificador del auto.
     * @return {@code CompletableFuture} que emitirá un {@code ResponseEntity}
     *         con el auto encontrado o el fallback.
     */
    @GetMapping("/con-latencia/{id}")
    public CompletableFuture<ResponseEntity<Auto>> obtenerAutoConTimeLimiter(@PathVariable Long id) {
        log.info("GET /con-latencia/{}", id);
        return autoService.buscarAutoConTimeLimiter(id)
                .thenApply(ResponseEntity::ok);
    }

    /**
     * Método de utilidad para reiniciar el catálogo a su estado inicial.
     * Usado en pruebas unitarias.
     */
    public void resetCatalogo() {
        autoRepository.reset();
    }
}