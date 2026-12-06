import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { EstadoDiagnostico } from '../models/diagnostico.model';
import { DiagnosticoService } from './diagnostico.service';

const URL = `${environment.apiUrl}/diagnostico`;

describe('DiagnosticoService', () => {
  let servicio: DiagnosticoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    servicio = TestBed.inject(DiagnosticoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('estado() hace GET /diagnostico/estado y entrega el contrato tipado', () => {
    let recibido: EstadoDiagnostico | undefined;
    servicio.estado().subscribe((e) => (recibido = e));

    const req = http.expectOne(`${URL}/estado`);
    expect(req.request.method).toBe('GET');
    req.flush({
      estado: 'OPERATIVO',
      servicio: 'Sistema de Gestion Odontologica API',
      fecha: '2026-12-06',
      zonaHoraria: 'America/Lima',
      perfiles: ['lab'],
      baseDeDatos: { estado: 'CONECTADA', motor: 'MySQL', version: '8.4.0', latenciaMs: 3 },
    });

    expect(recibido?.estado).toBe('OPERATIVO');
    expect(recibido?.baseDeDatos.estado).toBe('CONECTADA');
  });

  it('validar() hace POST con la fecha ISO como texto y el monto como numero', () => {
    servicio.validar({ nombre: 'Prueba integral', monto: 125.5, fecha: '2026-10-01' }).subscribe();

    const req = http.expectOne(`${URL}/validar`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ nombre: 'Prueba integral', monto: 125.5, fecha: '2026-10-01' });
    expect(typeof req.request.body.monto).toBe('number');
    req.flush({});
  });

  it('enviarCrudo() permite reproducir una fecha dd/MM/yyyy', () => {
    servicio.enviarCrudo({ nombre: 'Prueba', monto: 50, fecha: '01/10/2026' }).subscribe({ error: () => {} });

    const req = http.expectOne(`${URL}/validar`);
    expect(req.request.body.fecha).toBe('01/10/2026');
    req.flush(
      { estado: 400, codigo: 'JSON_INVALIDO', mensaje: 'Una fecha no tiene el formato esperado' },
      { status: 400, statusText: 'Bad Request' },
    );
  });

  it('rutaInexistente() pide la ruta en plural para provocar un 404', () => {
    servicio.rutaInexistente().subscribe({ error: () => {} });
    http
      .expectOne(`${environment.apiUrl}/diagnosticos/estado`)
      .flush({ estado: 404, codigo: 'NO_ENCONTRADO', mensaje: 'No existe el endpoint' }, { status: 404, statusText: 'Not Found' });
  });
});
