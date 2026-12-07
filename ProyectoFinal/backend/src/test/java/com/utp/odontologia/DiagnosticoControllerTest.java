package com.utp.odontologia;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Diagnostico de integracion (semana 16, Integrante 3).
 * Cubre los casos T02 a T11 de la matriz de la guia sobre el endpoint real.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DiagnosticoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions validar(String json) throws Exception {
        return mockMvc.perform(post("/api/diagnostico/validar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    @Nested
    @DisplayName("Como administrador")
    @WithMockUser(username = "admin", roles = "ADMINISTRADOR")
    class ComoAdministrador {

        @Test
        @DisplayName("T02 GET /estado: API operativa y base de datos conectada")
        void estadoOperativo() throws Exception {
            mockMvc.perform(get("/api/diagnostico/estado"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("OPERATIVO"))
                    .andExpect(jsonPath("$.servicio").value("Sistema de Gestion Odontologica API"))
                    .andExpect(jsonPath("$.fecha").value(LocalDate.now().toString()))
                    .andExpect(jsonPath("$.baseDeDatos.estado").value("CONECTADA"))
                    .andExpect(jsonPath("$.baseDeDatos.motor").value("H2"));
        }

        @Test
        @DisplayName("T05 POST valido: la fecha vuelve ISO y el monto como numero")
        void postValido() throws Exception {
            validar("{\"nombre\":\"Prueba integral\",\"monto\":125.50,\"fecha\":\"2026-10-01\"}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mensaje").value("Datos recibidos y validados"))
                    .andExpect(jsonPath("$.nombre").value("Prueba integral"))
                    .andExpect(jsonPath("$.monto").value(125.50))
                    .andExpect(jsonPath("$.fecha").value("2026-10-01"));
        }

        @Test
        @DisplayName("T06 nombre de 1 caracter: 400 VALIDACION")
        void nombreCorto() throws Exception {
            validar("{\"nombre\":\"A\",\"monto\":10,\"fecha\":\"2026-10-01\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                    .andExpect(jsonPath("$.mensaje", containsString("nombre")));
        }

        @Test
        @DisplayName("T07 monto negativo: 400 VALIDACION")
        void montoNegativo() throws Exception {
            validar("{\"nombre\":\"Prueba\",\"monto\":-10,\"fecha\":\"2026-10-01\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                    .andExpect(jsonPath("$.mensaje", containsString("monto")));
        }

        @Test
        @DisplayName("T08 fecha dd/MM/yyyy: 400 JSON_INVALIDO")
        void fechaNoIso() throws Exception {
            validar("{\"nombre\":\"Prueba de fecha\",\"monto\":50,\"fecha\":\"01/10/2026\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("JSON_INVALIDO"))
                    .andExpect(jsonPath("$.mensaje", containsString("yyyy-MM-dd")));
        }

        @Test
        @DisplayName("T09 sin monto: 400 VALIDACION")
        void sinMonto() throws Exception {
            validar("{\"nombre\":\"Prueba\",\"fecha\":\"2026-10-01\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                    .andExpect(jsonPath("$.mensaje", containsString("El monto es obligatorio")));
        }

        @Test
        @DisplayName("Fecha futura: @PastOrPresent la rechaza")
        void fechaFutura() throws Exception {
            String manana = LocalDate.now().plusDays(1).toString();
            validar("{\"nombre\":\"Prueba\",\"monto\":10,\"fecha\":\"" + manana + "\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje", containsString("La fecha no puede ser futura")));
        }

        @Test
        @DisplayName("Reto 13.2: el correo es opcional, pero si viene se valida")
        void correoOpcional() throws Exception {
            validar("{\"nombre\":\"Prueba\",\"monto\":10,\"fecha\":\"2026-10-01\",\"correo\":\"sin-arroba\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje", containsString("correo")));
            validar("{\"nombre\":\"Prueba\",\"monto\":10,\"fecha\":\"2026-10-01\",\"correo\":\"a@clinica.pe\"}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.correo").value("a@clinica.pe"));
        }

        @Test
        @DisplayName("T10 ruta en plural: 404 NO_ENCONTRADO")
        void rutaIncorrecta() throws Exception {
            mockMvc.perform(get("/api/diagnosticos/estado"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
        }
    }

    @Test
    @DisplayName("T03 sin token: 401")
    void sinToken() throws Exception {
        mockMvc.perform(get("/api/diagnostico/estado"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    @DisplayName("T11 recepcionista: 403, el diagnostico es solo del administrador")
    @WithMockUser(username = "rdiaz", roles = "RECEPCIONISTA")
    void sinPermiso() throws Exception {
        mockMvc.perform(get("/api/diagnostico/estado"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
    }
}
