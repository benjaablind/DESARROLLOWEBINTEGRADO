import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { DiagnosticoComponent } from './diagnostico';

const URL = `${environment.apiUrl}/diagnostico`;

describe('DiagnosticoComponent', () => {
  let fixture: ComponentFixture<DiagnosticoComponent>;
  let c: any;
  let html: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DiagnosticoComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(DiagnosticoComponent);
    c = fixture.componentInstance;
    html = fixture.nativeElement;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('muestra el estado de la API y de la base al consultarlo', async () => {
    c.consultarEstado();
    expect(c.consultando()).toBe(true);
    http.expectOne(`${URL}/estado`).flush({
      estado: 'OPERATIVO',
      servicio: 'Sistema de Gestion Odontologica API',
      fecha: '2026-12-06',
      zonaHoraria: 'America/Lima',
      perfiles: ['lab'],
      baseDeDatos: { estado: 'CONECTADA', motor: 'MySQL', version: '8.4.0', latenciaMs: 4 },
    });
    fixture.detectChanges();
    await fixture.whenStable();

    expect(c.consultando()).toBe(false);
    expect(html.textContent).toContain('OPERATIVO');
    expect(html.textContent).toContain('CONECTADA');
    expect(html.textContent).toContain('MySQL 8.4.0');
  });

  it('un 403 del backend se muestra con su codigo y apaga la carga', async () => {
    c.consultarEstado();
    http
      .expectOne(`${URL}/estado`)
      .flush(
        { estado: 403, codigo: 'SIN_PERMISO', mensaje: 'No tiene permisos para realizar esta accion' },
        { status: 403, statusText: 'Forbidden' },
      );
    fixture.detectChanges();
    await fixture.whenStable();

    expect(c.consultando()).toBe(false);
    expect(html.querySelector('.alerta-error')?.textContent).toContain('403 SIN_PERMISO');
  });

  it('no envia el formulario si es invalido', () => {
    c.enviar();
    expect(c.formulario.touched).toBe(true);
    http.expectNone(`${URL}/validar`);
  });

  it('envia el formulario valido con la fecha ISO y muestra la respuesta', () => {
    c.formulario.setValue({ nombre: ' Prueba integral ', monto: 125.5, fecha: '2026-10-01', correo: '' });
    c.enviar();

    const req = http.expectOne(`${URL}/validar`);
    expect(req.request.body).toEqual({
      nombre: 'Prueba integral',
      monto: 125.5,
      fecha: '2026-10-01',
      correo: null,
    });
    req.flush({
      mensaje: 'Datos recibidos y validados',
      nombre: 'Prueba integral',
      monto: 125.5,
      fecha: '2026-10-01',
      correo: null,
    });

    expect(c.enviando()).toBe(false);
    expect(c.respuesta()?.fecha).toBe('2026-10-01');
  });

  it('T08: compara el resultado obtenido con el esperado', () => {
    const caso = c.casos.find((x: { id: string }) => x.id === 'T08');
    c.ejecutarCaso(caso);
    http
      .expectOne(`${URL}/validar`)
      .flush(
        { estado: 400, codigo: 'JSON_INVALIDO', mensaje: 'Una fecha no tiene el formato esperado' },
        { status: 400, statusText: 'Bad Request' },
      );

    expect(c.resultados()['T08']).toEqual(
      expect.objectContaining({ estado: 400, codigo: 'JSON_INVALIDO', coincide: true }),
    );
  });

  it('marca como "no coincide" un resultado inesperado', () => {
    const caso = c.casos.find((x: { id: string }) => x.id === 'T10');
    c.ejecutarCaso(caso);
    http
      .expectOne(`${environment.apiUrl}/diagnosticos/estado`)
      .flush({ estado: 401, codigo: 'NO_AUTENTICADO', mensaje: 'Token invalido' }, { status: 401, statusText: 'Unauthorized' });

    expect(c.resultados()['T10'].coincide).toBe(false);
  });
});
