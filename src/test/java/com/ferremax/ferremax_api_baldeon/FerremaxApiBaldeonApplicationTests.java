package com.ferremax.ferremax_api_baldeon;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FerremaxApiBaldeonApplicationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void listaDespachosParaLaFechaSolicitada() throws Exception {
        jdbc.update("""
                INSERT INTO despachos (producto, cantidad, almacen, fecha_despacho, destinatario, estado)
                VALUES (?, ?, ?, ?, ?, ?)
                """, "Cemento", 25, "CENTRAL", "2099-12-02", "Obra de prueba", "PREPARANDO");

        mvc.perform(get("/api/despachos").param("fecha", "2099-12-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].producto").value("Cemento"))
                .andExpect(jsonPath("$.contenido[0].fecha_despacho").value("2099-12-02"))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.total").value(1));

        mvc.perform(get("/api/despachos").param("fecha", "2099-12-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido").isEmpty())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void registraEditaYEliminaUnDespacho() throws Exception {
        String solicitud = """
                {"producto":"Prueba CRUD","cantidad":25,"almacen":"CENTRAL",
                 "fecha_despacho":"2099-11-29","destinatario":"Obra de prueba"}
                """;

        mvc.perform(post("/api/despachos").contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud.replace("25", "501")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value("cantidad"));
        mvc.perform(post("/api/despachos").contentType(MediaType.APPLICATION_JSON).content(solicitud))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PREPARANDO"));

        Long id = jdbc.queryForObject("SELECT id FROM despachos WHERE producto = ?", Long.class, "Prueba CRUD");
        mvc.perform(put("/api/despachos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud.replace("25", "30")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(30));
        entityManager.flush();
        entityManager.clear();
        jdbc.update("UPDATE despachos SET estado = ? WHERE id = ?", "EN_RUTA", id);
        mvc.perform(delete("/api/despachos/{id}", id)).andExpect(status().isConflict());
        entityManager.clear();
        jdbc.update("UPDATE despachos SET estado = ? WHERE id = ?", "PREPARANDO", id);
        mvc.perform(delete("/api/despachos/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(put("/api/despachos/{id}", id).contentType(MediaType.APPLICATION_JSON).content(solicitud))
                .andExpect(status().isNotFound());
    }
}
