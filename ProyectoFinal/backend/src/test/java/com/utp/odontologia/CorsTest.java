package com.utp.odontologia;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

/**
 * CORS por entorno (semana 16, Integrante 1).
 *
 * Reproduce el preflight OPTIONS que envia el navegador antes de un POST con
 * JSON y Authorization. Postman no aplica la politica de mismo origen, asi que
 * esta es la prueba que demuestra que la configuracion es correcta.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CorsTest {

    private static final String ORIGEN_ANGULAR = "http://localhost:4200";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("El preflight desde el origen de Angular se autoriza sin token")
    void preflightDelOrigenPermitido() throws Exception {
        mockMvc.perform(options("/api/pacientes")
                        .header(HttpHeaders.ORIGIN, ORIGEN_ANGULAR)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEN_ANGULAR))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        Matchers.containsString("POST")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                        Matchers.containsStringIgnoringCase("authorization")));
    }

    @Test
    @DisplayName("127.0.0.1:4200 es otro origen y no se autoriza")
    void otroOrigenSeRechaza() throws Exception {
        mockMvc.perform(options("/api/pacientes")
                        .header(HttpHeaders.ORIGIN, "http://127.0.0.1:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("Solo se admiten las cabeceras que el frontend envia")
    void cabeceraNoPermitida() throws Exception {
        mockMvc.perform(options("/api/pacientes")
                        .header(HttpHeaders.ORIGIN, ORIGEN_ANGULAR)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "x-cabecera-inventada"))
                .andExpect(status().isForbidden());
    }
}
