package com.utp.odontologia.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Permite que el frontend Angular consuma la API desde otro origen.
 * Desde la semana 8, SecurityConfig la aplica con http.cors(): asi las
 * peticiones de verificacion previa (OPTIONS) del navegador se responden antes
 * de exigir el token.
 *
 * Semana 16: los origenes vienen de app.cors.origenes, que se puede cambiar por
 * entorno con la variable CORS_ORIGENES (separados por comas). Nunca se usa el
 * comodin "*". Las cabeceras admitidas son solo las que el frontend envia.
 * Sin cookies de sesion (el JWT va en Authorization), no se habilitan
 * credenciales.
 *
 * Semana 17: detras de Nginx el frontend y la API comparten origen, asi que el
 * navegador ya no hace peticiones cross-origin y esta configuracion solo se usa
 * en desarrollo (ng serve en el puerto 4200).
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] origenes;

    public CorsConfig(@Value("${app.cors.origenes}") String origenes) {
        this.origenes = origenes.split(",");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(origenes)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type")
                .exposedHeaders("Location")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
