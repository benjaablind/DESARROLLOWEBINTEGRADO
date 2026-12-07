import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { throwError, timer } from 'rxjs';
import { catchError, retry } from 'rxjs/operators';

import { environment } from '../../../environments/environment';

/** Fallas de transporte en las que tiene sentido volver a intentar. */
const ESTADOS_REINTENTABLES = [0, 502, 503, 504];

/** Espera antes del unico reintento, en milisegundos. */
export const ESPERA_REINTENTO_MS = 500;

/**
 * Registro de errores y reintento acotado (semana 16, Integrante 5).
 *
 * 1. Reintenta UNA vez solo los GET que fallaron por red o por un backend
 *    momentaneamente caido (0, 502, 503, 504). Un GET no modifica nada, asi que
 *    repetirlo es seguro. Un POST de pagos NUNCA se reintenta: si el primero
 *    llego al servidor pero se perdio la respuesta, se cobraria dos veces.
 * 2. Si aun falla, deja en la consola el metodo, la ruta sin parametros y el
 *    estado. Nunca registra tokens, cabeceras Authorization, contrasenas ni
 *    cuerpos JSON: son datos que no deben quedar en un log.
 *
 * El error sigue su camino hacia ApiService y la pantalla: este interceptor
 * no reemplaza el manejo de cada componente.
 */
export const registroErroresInterceptor: HttpInterceptorFn = (peticion, siguiente) => {
  const esApi = peticion.url.startsWith(environment.apiUrl);
  const reintentable = esApi && peticion.method === 'GET';

  return siguiente(peticion).pipe(
    retry({
      count: reintentable ? 1 : 0,
      delay: (fallo: unknown) =>
        fallo instanceof HttpErrorResponse && ESTADOS_REINTENTABLES.includes(fallo.status)
          ? timer(ESPERA_REINTENTO_MS)
          : throwError(() => fallo),
    }),
    catchError((fallo: unknown) => {
      if (esApi && fallo instanceof HttpErrorResponse) {
        console.warn('API:', peticion.method, peticion.url.split('?')[0], 'estado:', fallo.status);
      }
      return throwError(() => fallo);
    }),
  );
};
