import { TestBed } from '@angular/core/testing';
import { HttpClient, HttpHeaders, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { ESPERA_REINTENTO_MS, registroErroresInterceptor } from './registro-errores.interceptor';

const URL = `${environment.apiUrl}/pacientes`;

describe('registroErroresInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let aviso: ReturnType<typeof vi.spyOn>;

  beforeEach(() => {
    vi.useFakeTimers();
    aviso = vi.spyOn(console, 'warn').mockImplementation(() => {});
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([registroErroresInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('reintenta una vez un GET que fallo por red y entrega la respuesta', () => {
    let lista: unknown;
    http.get(URL).subscribe((r) => (lista = r));

    backend.expectOne(URL).error(new ProgressEvent('error'));
    vi.advanceTimersByTime(ESPERA_REINTENTO_MS);
    backend.expectOne(URL).flush([{ id: 1 }]);

    expect(lista).toEqual([{ id: 1 }]);
    expect(aviso).not.toHaveBeenCalled();
  });

  it('reintenta un GET una sola vez y luego registra el error', () => {
    let estado = -1;
    http.get(`${URL}?texto=ana`).subscribe({ error: (e) => (estado = e.status) });

    backend.expectOne(`${URL}?texto=ana`).flush(null, { status: 503, statusText: 'Unavailable' });
    vi.advanceTimersByTime(ESPERA_REINTENTO_MS);
    backend.expectOne(`${URL}?texto=ana`).flush(null, { status: 503, statusText: 'Unavailable' });

    expect(estado).toBe(503);
    // Ruta sin parametros de consulta: no expone lo que el usuario busco.
    expect(aviso).toHaveBeenCalledWith('API:', 'GET', URL, 'estado:', 503);
  });

  it('no reintenta un 404: repetirlo no cambiaria el resultado', () => {
    http.get(URL).subscribe({ error: () => {} });
    backend.expectOne(URL).flush(null, { status: 404, statusText: 'Not Found' });
    vi.advanceTimersByTime(ESPERA_REINTENTO_MS);
    backend.expectNone(URL);
  });

  it('nunca reintenta un POST (un pago podria cobrarse dos veces)', () => {
    http.post(`${environment.apiUrl}/pagos`, { monto: 100 }).subscribe({ error: () => {} });
    backend.expectOne(`${environment.apiUrl}/pagos`).error(new ProgressEvent('error'));
    vi.advanceTimersByTime(ESPERA_REINTENTO_MS * 4);
    backend.expectNone(`${environment.apiUrl}/pagos`);
    expect(aviso).toHaveBeenCalledWith('API:', 'POST', `${environment.apiUrl}/pagos`, 'estado:', 0);
  });

  it('no registra el token ni el cuerpo de la peticion', () => {
    const headers = new HttpHeaders({ Authorization: 'Bearer secreto.jwt.firma' });
    http.post(`${environment.apiUrl}/auth/login`, { password: 'admin123' }, { headers }).subscribe({
      error: () => {},
    });
    backend
      .expectOne(`${environment.apiUrl}/auth/login`)
      .flush(null, { status: 401, statusText: 'Unauthorized' });

    const registrado = JSON.stringify(aviso.mock.calls);
    expect(registrado).not.toContain('secreto');
    expect(registrado).not.toContain('admin123');
  });

  it('ignora las peticiones que no son de la API', () => {
    http.get('/assets/config.json').subscribe({ error: () => {} });
    backend.expectOne('/assets/config.json').error(new ProgressEvent('error'));
    backend.expectNone('/assets/config.json');
    expect(aviso).not.toHaveBeenCalled();
  });
});
