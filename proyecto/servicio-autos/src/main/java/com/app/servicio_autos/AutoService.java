package com.app.servicio_autos;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Capa de servicio que implementa el patrón Circuit Breaker y TimeLimiter
 * utilizando Resilience4j. Proporciona métodos para buscar autos con
 * tolerancia a fallos (excepciones o latencia).
 */
@Service
public class AutoService {

    private static final Logger log = LoggerFactory.getLogger(AutoService.class);

    @Autowired
    private AutoRepository autoRepository;

    /**
     * Busca un auto por su ID aplicando un Circuit Breaker.
     * Si el ID es nulo o menor/igual a cero, lanza una excepción simulando una falla.
     * Si el ID no existe, también lanza excepción. Ante cualquier falla, se ejecuta
     * el método alternativo {@link #fallbackBuscarPorId(Long, Throwable)}.
     *
     * @param id Identificador del auto a buscar (debe ser mayor a 0)
     * @return Auto encontrado en el repositorio
     * @throws IllegalArgumentException si el ID es inválido o el auto no existe
     */
    @CircuitBreaker(name = "autoCircuitBreaker", fallbackMethod = "fallbackBuscarPorId")
    public Auto buscarAutoConCircuitBreaker(Long id) {
        log.info("Ejecutando buscarAutoConCircuitBreaker para id={}", id);
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("ID inválido (menor o igual a 0) para simular falla del microservicio");
        }
        Optional<Auto> autoOptional = autoRepository.findById(id);
        return autoOptional.orElseThrow(() -> 
            new IllegalArgumentException("Auto no encontrado con ID: " + id));
    }

    /**
     * Método fallback para {@link #buscarAutoConCircuitBreaker(Long)}.
     * Se ejecuta cuando ocurre una excepción en el método principal.
     * Registra el error en el log y retorna un objeto Auto con valores por defecto.
     *
     * @param id ID que se intentó buscar
     * @param t  Excepción que provocó la falla
     * @return Auto fallback con marca "FALLBACK" y datos vacíos
     */
    public Auto fallbackBuscarPorId(Long id, Throwable t) {
        log.error("FALLBACK por excepción en CircuitBreaker. ID={}, Causa: {}", id, t.getMessage());
        return new Auto(0L, "FALLBACK", "Auto no encontrado", "0000", 0.0);
    }

    /**
     * Busca un auto por su ID aplicando un TimeLimiter.
     * Simula una latencia de 5 segundos antes de responder, lo que supera
     * el timeout configurado (2 segundos), activando el fallback.
     *
     * @param id Identificador del auto a buscar
     * @return CompletableFuture que eventualmente entregará el Auto encontrado
     *         o null si no existe (el fallback se activará por timeout)
     */
    @TimeLimiter(name = "autoTimeLimiter", fallbackMethod = "fallbackConLatencia")
    public CompletableFuture<Auto> buscarAutoConTimeLimiter(Long id) {
        log.info("Ejecutando buscarAutoConTimeLimiter para id={} – simulando latencia de 5s", id);
        return CompletableFuture.supplyAsync(() -> {
            try {
                TimeUnit.SECONDS.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Hilo interrumpido durante la latencia simulada");
            }
            Optional<Auto> autoOptional = autoRepository.findById(id);
            return autoOptional.orElse(null);
        });
    }

    /**
     * Método fallback para {@link #buscarAutoConTimeLimiter(Long)}.
     * Se ejecuta cuando el TimeLimiter alcanza el timeout (2 segundos).
     * Registra el error y retorna un Auto por defecto indicando latencia.
     *
     * @param id ID que se intentó buscar
     * @param t  Excepción de timeout u otra causa
     * @return CompletableFuture con un Auto fallback con marca "LATENCY"
     */
    public CompletableFuture<Auto> fallbackConLatencia(Long id, Throwable t) {
        log.error("FALLBACK por latencia (TimeLimiter). ID={}, Causa: {}", id, t.getMessage());
        Auto autoFallback = new Auto(0L, "LATENCY", "Fallback por timeout", "9999", 0.0);
        return CompletableFuture.completedFuture(autoFallback);
    }
}