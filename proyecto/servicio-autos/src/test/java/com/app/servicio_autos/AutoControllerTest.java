package com.app.servicio_autos;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

/**
 * Clase de pruebas unitarias para el controlador {@link AutoController}.

* Verifica el correcto funcionamiento de las operaciones CRUD (listar, ver, crear,
 * actualizar, eliminar) así como los casos de error
 * Ademśa, se prueban los  endpoints de Resilience4j (circuit breaker y time limiter).
 * 
 */
@SpringBootTest
@AutoConfigureMockMvc
class AutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AutoRepository autoRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Reinicia el catálogo de autos a su estado inicial (6 autos con IDs 1-6)
     * antes de cada prueba. Garantiza un estado predecible y aísla las pruebas entre sí.
     */
    @BeforeEach
    void setUp() {
        autoRepository.reset();
    }

    // ------------------- Pruebas CRUD originales -------------------

    /**
     * Prueba el endpoint GET /listar.
     * Verifica que devuelva código 200 OK y que la cantidad de autos sea 6.
     */
    @Test
    void testListar() throws Exception {
        mockMvc.perform(get("/listar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));
    }

    /**
     * Prueba GET /ver/{id} con un ID existente (1).
     * Espera código 200 y que la marca sea "GMC".
     */
    @Test
    void testVerExistente() throws Exception {
        mockMvc.perform(get("/ver/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marca").value("GMC"));
    }

    /**
     * Prueba GET /ver/{id} con un ID inexistente (99).
     * Espera código 404 Not Found.
     */
    @Test
    void testVerNoExistente() throws Exception {
        mockMvc.perform(get("/ver/99"))
                .andExpect(status().isNotFound());
    }

    /**
     * Prueba la creación de un nuevo auto mediante POST /crear.
     * Se espera código 201 Created, que se genere el ID 7 y que la marca sea "Tesla".
     */
    @Test
    void testCrear() throws Exception {
        Auto nuevoAuto = new Auto(null, "Tesla", "Model 3", "2025", 550000.0);
        String nuevoAutoJson = objectMapper.writeValueAsString(nuevoAuto);
        mockMvc.perform(post("/crear")
                .contentType(MediaType.APPLICATION_JSON)
                .content(nuevoAutoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.marca").value("Tesla"));
    }

    /**
     * Prueba la actualización de un auto existente (ID 1) mediante PUT /actualizar/1.
     * Espera código 200 y que el modelo se actualice a "test".
     */
    @Test
    void testActualizarExistente() throws Exception {
        Auto autoActualizado = new Auto(null, "GMC", "test", "2026", 1500000.0);
        String autoActualizadoJson = objectMapper.writeValueAsString(autoActualizado);
        mockMvc.perform(put("/actualizar/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(autoActualizadoJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelo").value("test"));
    }

    /**
     * Prueba intentar actualizar un auto con ID inexistente (99).
     * Espera código 404 Not Found.
     */
    @Test
    void testActualizarNoExistente() throws Exception {
        Auto autoActualizado = new Auto(null, "Nissan", "Versa", "2024", 300000.0);
        String autoActualizadoJson = objectMapper.writeValueAsString(autoActualizado);
        mockMvc.perform(put("/actualizar/99")
                .contentType(MediaType.APPLICATION_JSON)
                .content(autoActualizadoJson))
                .andExpect(status().isNotFound());
    }

    /**
     * Prueba la eliminación de un auto existente (ID 1) mediante DELETE /eliminar/1.
     * Verifica el mensaje de éxito y que posteriormente el auto ya no existe (404).
     */
    @Test
    void testEliminarExistente() throws Exception {
        mockMvc.perform(delete("/eliminar/1"))
                .andExpect(status().isOk())
                .andExpect(content().string("Auto con ID 1 eliminado correctamente."));
        mockMvc.perform(get("/ver/1"))
                .andExpect(status().isNotFound());
    }

    /**
     * Prueba intentar eliminar un auto con ID inexistente (99).
     * Espera código 404 Not Found.
     */
    @Test
    void testEliminarNoExistente() throws Exception {
        mockMvc.perform(delete("/eliminar/99"))
                .andExpect(status().isNotFound());
    }


    /**
     * Prueba del endpoint /con-falla/0 que debe activar el fallback por excepción
     * del Circuit Breaker. Se espera un Auto con id=0 y marca "FALLBACK".
     */
    @Test
    void testCircuitBreakerConFalla() throws Exception {
        mockMvc.perform(get("/con-falla/0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(0))
                .andExpect(jsonPath("$.marca").value("FALLBACK"));
    }

    /**
     * Prueba del endpoint /con-falla/2 con ID válido. Debe comportarse normalmente
     * y devolver el auto real
     */
    @Test
    void testCircuitBreakerNormal() throws Exception {
        mockMvc.perform(get("/con-falla/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.marca").value("GMC"));
    }

    /**
     * Prueba del endpoint /con-latencia/3 que utiliza TimeLimiter.
     */
    @Test
    void testTimeLimiterConLatencia() throws Exception {
        MvcResult result = mockMvc.perform(get("/con-latencia/3"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(MockMvcRequestBuilders.asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(0))
                .andExpect(jsonPath("$.marca").value("LATENCY"));
    }
}