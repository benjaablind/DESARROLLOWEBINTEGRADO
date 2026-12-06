import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';

import { routes } from './app.routes';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { registroErroresInterceptor } from './core/interceptors/registro-errores.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    // withFetch() usa la API fetch del navegador y es la opcion recomendada con SSR.
    // authInterceptor adjunta el JWT a cada peticion a la API.
    // registroErroresInterceptor (semana 16) reintenta una vez los GET por falla
    // de red y registra metodo, ruta y estado de cada error, sin datos sensibles.
    provideHttpClient(withFetch(), withInterceptors([authInterceptor, registroErroresInterceptor])),
    provideClientHydration(withEventReplay()),
  ],
};
