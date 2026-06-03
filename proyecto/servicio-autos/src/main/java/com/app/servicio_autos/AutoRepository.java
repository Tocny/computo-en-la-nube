package com.app.servicio_autos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Repositorio en memoria para la entidad {@link Auto}.
 * Para el acceso a los datos.
 * Proporciona operaciones de CRUD sobre la colección de autos.
 * 
 */
@Repository
public class AutoRepository {

    private static final Logger log = LoggerFactory.getLogger(AutoRepository.class);

    /** Almacenamiento principal de los autos. */
    private final List<Auto> autos = new ArrayList<>();
    
    /** Generador de IDs atómicos para nuevos autos. Se inicializa en 6 porque ya existen 6 autos de ejemplo. */
    private final AtomicLong idGenerator = new AtomicLong(6);

    /**
     * Método de inicialización ejecutado automáticamente después de construir el bean.
     * Carga el catálogo con seis autos de ejemplo.
     */
    @PostConstruct
    public void init() {
        autos.add(new Auto(1L, "GMC", "Acadia", "2026", 1352900.00));
        autos.add(new Auto(2L, "GMC", "Terrain", "2026", 802900.00));
        autos.add(new Auto(3L, "Ford", "Escape Híbrida", "2025", 801100.00));
        autos.add(new Auto(4L, "Ford", "Territory Híbrida", "2025", 719900.00));
        autos.add(new Auto(5L, "Toyota", "Corolla Cross HEV", "2024", 625900.00));
        autos.add(new Auto(6L, "Toyota", "Highlander HEV", "2024", 950900.00));
        log.info("Catálogo inicializado con {} autos", autos.size());
    }

    /**
     * Retorna todos los autos almacenados en el repositorio.
     *
     * @return Lista completa de autos (puede estar vacía, pero nunca nula).
     */
    public List<Auto> findAll() {
        return autos;
    }

    /**
     * Busca un auto por su identificador.
     *
     * @param id Identificador único del auto.
     * @return Un {@code Optional} que contiene el auto si existe, o vacío si no.
     */
    public Optional<Auto> findById(Long id) {
        return autos.stream().filter(a -> a.getId().equals(id)).findFirst();
    }

    /**
     * Guarda un auto en el repositorio.
     *   - Si el auto no tiene ID, se le asigna uno nuevo y se agrega a la lista.
     *   - Si el auto tiene ID y existe en la lista, se actualizan sus campos.
     *   - Si el auto tiene ID pero no existe, no se agrega.
     *
     * @param auto El auto a guardar (puede tener ID nulo para creación).
     * @return El auto guardado, con el ID asignado si era nuevo.
     */
    public Auto save(Auto auto) {
        if (auto.getId() == null) {
            // Creación: asignar nuevo ID y agregar
            auto.setId(idGenerator.incrementAndGet());
            autos.add(auto);
        } else {
            // Actualización: buscar existente y modificar sus atributos
            findById(auto.getId()).ifPresent(existing -> {
                existing.setMarca(auto.getMarca());
                existing.setModelo(auto.getModelo());
                existing.setAnio(auto.getAnio());
                existing.setPrecio(auto.getPrecio());
            });
        }
        return auto;
    }

    /**
     * Elimina un auto del repositorio por su ID.
     *
     * @param id Identificador del auto a eliminar.
     * @return {@code true} si se eliminó algún auto, {@code false} si no existía.
     */
    public boolean deleteById(Long id) {
        return autos.removeIf(a -> a.getId().equals(id));
    }

    /**
     * Reinicia el catálogo a su estado inicial, eliminando todos los autos
     * y volviendo a cargar los seis vehículos de ejemplo.
     * Útil para pruebas unitarias o para restaurar el estado por defecto.
     */
    public void reset() {
        autos.clear();
        idGenerator.set(6);
        init();
    }
}