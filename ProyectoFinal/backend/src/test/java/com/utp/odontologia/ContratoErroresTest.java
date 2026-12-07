package com.utp.odontologia;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Contrato uniforme de errores (semana 16, Integrante 2).
 *
 * Cada falla de integracion debe llegar al frontend con el mismo JSON
 * (estado, codigo, mensaje, ruta, fechaHora) y un codigo HTTP distinto,
 * porque no se diagnostican igual: un 400 es un problema del contrato, un 404
 * de la URL, un 405 del metodo y un 415 del tipo de contenido.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMINISTRADOR")
class ContratoErroresTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LimpiadorBaseDatos baseDeDatos;

    @BeforeEach
    void limpiar() {
        baseDeDatos.limpiar();
    }

    @Test
    @DisplayName("400 VALIDACION: el DTO incumple sus restricciones")
    void validacion() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"123\",\"nombres\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.mensaje", containsString("dni")))
                .andExpect(jsonPath("$.ruta").value("/api/pacientes"))
                .andExpect(jsonPath("$.fechaHora", notNullValue()));
    }

    @Test
    @DisplayName("400 JSON_INVALIDO: una fecha dd/MM/yyyy no es ISO yyyy-MM-dd")
    void fechaConFormatoIncorrecto() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"12345678\",\"fechaNacimiento\":\"01/10/1990\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("JSON_INVALIDO"))
                .andExpect(jsonPath("$.mensaje", containsString("yyyy-MM-dd")));
    }

    @Test
    @DisplayName("400 JSON_INVALIDO: el cuerpo no es JSON")
    void cuerpoQueNoEsJson() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("JSON_INVALIDO"));
    }

    @Test
    @DisplayName("404 NO_ENCONTRADO: ruta mal escrita (plural en vez de singular)")
    void rutaInexistente() throws Exception {
        mockMvc.perform(get("/api/pacientess"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"))
                .andExpect(jsonPath("$.mensaje").value("No existe el endpoint GET /api/pacientess"));
    }

    @Test
    @DisplayName("405 METODO_NO_PERMITIDO: GET donde corresponde POST")
    void metodoIncorrecto() throws Exception {
        mockMvc.perform(get("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value("METODO_NO_PERMITIDO"));
    }

    @Test
    @DisplayName("415: el cuerpo se envio como texto plano y no como JSON")
    void tipoDeContenidoIncorrecto() throws Exception {
        mockMvc.perform(post("/api/pacientes")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("dni=12345678"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.codigo").value("TIPO_DE_CONTENIDO_NO_SOPORTADO"));
    }

    @Test
    @DisplayName("400 REGLA_NEGOCIO conserva su propio codigo")
    void reglaDeNegocio() throws Exception {
        mockMvc.perform(get("/api/reportes/citas").param("desde", "2026-04-01").param("hasta", "2026-03-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REGLA_NEGOCIO"))
                .andExpect(jsonPath("$.mensaje")
                        .value("La fecha inicial no puede ser posterior a la fecha final"));
    }
}
