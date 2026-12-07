import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ApiService } from './api.service';
import {
  EstadoDiagnostico,
  RespuestaDiagnostico,
  SolicitudDiagnostico,
} from '../models/diagnostico.model';

/**
 * Consume /api/diagnostico (semana 16). Solo el administrador puede usarlo.
 */
@Injectable({ providedIn: 'root' })
export class DiagnosticoService {
  private readonly api = inject(ApiService);
  private readonly ruta = '/diagnostico';

  /** GET /api/diagnostico/estado : estado de la API y de la base de datos. */
  estado(): Observable<EstadoDiagnostico> {
    return this.api.get<EstadoDiagnostico>(`${this.ruta}/estado`);
  }

  /** POST /api/diagnostico/validar : el backend valida el DTO y lo devuelve. */
  validar(datos: SolicitudDiagnostico): Observable<RespuestaDiagnostico> {
    return this.api.post<RespuestaDiagnostico>(`${this.ruta}/validar`, datos);
  }

  /**
   * Envia un cuerpo arbitrario, sin pasar por el tipo SolicitudDiagnostico.
   * Existe para reproducir a proposito errores de contrato (fecha dd/MM/yyyy,
   * campos faltantes) y ver como responde el backend.
   */
  enviarCrudo(cuerpo: Record<string, unknown>): Observable<RespuestaDiagnostico> {
    return this.api.post<RespuestaDiagnostico>(`${this.ruta}/validar`, cuerpo);
  }

  /** GET a una ruta mal escrita (plural), para ver un 404 del backend. */
  rutaInexistente(): Observable<unknown> {
    return this.api.get<unknown>('/diagnosticos/estado');
  }
}
