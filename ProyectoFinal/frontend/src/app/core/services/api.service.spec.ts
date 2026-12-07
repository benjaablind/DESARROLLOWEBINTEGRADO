import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { ErrorApi } from '../models/comun.model';
import { ApiService } from './api.service';

/** Contrato de errores entre backend y frontend (semana 16). */
describe('ApiService: traduccion de errores', () => {
  let api: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function fallar(cuerpo: object | null, estado: number, texto = 'Error'): ErrorApi | undefined {
    let recibido: ErrorApi | undefined;
    api.post('/pacientes', {}).subscribe({ error: (e: ErrorApi) => (recibido = e) });
    http.expectOne(`${environment.apiUrl}/pacientes`).flush(cuerpo, { status: estado, statusText: texto });
    return recibido;
  }

  it('conserva el codigo y el mensaje del ErrorResponse del backend', () => {
    const fallo = fallar(
      {
        estado: 400,
        codigo: 'JSON_INVALIDO',
        mensaje: 'Una fecha no tiene el formato esperado: use yyyy-MM-dd (por ejemplo 2026-10-01)',
        ruta: '/api/pacientes',
        fechaHora: '2026-12-06T18:00:00',
      },
      400,
    );

    expect(fallo?.codigo).toBe('JSON_INVALIDO');
    expect(fallo?.mensaje).toContain('yyyy-MM-dd');
    expect(fallo?.ruta).toBe('/api/pacientes');
  });

  it('sin respuesta del servidor devuelve estado 0 y codigo SIN_CONEXION', () => {
    let fallo: ErrorApi | undefined;
    api.get('/pacientes').subscribe({ error: (e: ErrorApi) => (fallo = e) });
    http.expectOne(`${environment.apiUrl}/pacientes`).error(new ProgressEvent('error'));

    expect(fallo?.estado).toBe(0);
    expect(fallo?.codigo).toBe('SIN_CONEXION');
    expect(fallo?.mensaje).toBe('No se pudo conectar con el servidor');
  });

  it('un error sin cuerpo JSON recibe un mensaje segun su codigo HTTP', () => {
    expect(fallar(null, 404, 'Not Found')?.mensaje).toBe('El recurso solicitado no existe');
    expect(fallar(null, 403, 'Forbidden')?.mensaje).toBe(
      'No tiene permisos para realizar esta accion',
    );
  });

  it('no envia parametros vacios en la URL', () => {
    api.get('/pacientes', { texto: '', estado: null, pagina: 2 }).subscribe();
    const req = http.expectOne((r) => r.url === `${environment.apiUrl}/pacientes`);
    expect(req.request.params.keys()).toEqual(['pagina']);
    req.flush([]);
  });
});
