/**
 * Configuracion de entorno para produccion (ng build).
 *
 * Semana 17: la aplicacion publicada la sirve Nginx, que tambien reenvia /api/*
 * a Spring Boot. Frontend y API comparten origen, asi que la URL es relativa:
 * el navegador pide /api/pacientes al mismo servidor que le entrego la pagina.
 * Nunca localhost:8080 ni el nombre interno del contenedor (backend:8080),
 * que solo existe dentro de la red de Docker.
 *
 * En desarrollo (ng serve) angular.json reemplaza este archivo por
 * environment.development.ts, que apunta a http://localhost:8080/api.
 */
export const environment = {
  produccion: true,
  apiUrl: '/api',
};
