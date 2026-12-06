import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { finalize } from 'rxjs/operators';

import { DiagnosticoService } from '../../core/services/diagnostico.service';
import { ErrorApi } from '../../core/models/comun.model';
import {
  EstadoDiagnostico,
  RespuestaDiagnostico,
} from '../../core/models/diagnostico.model';
import { importeValidator } from '../../core/validators/tratamientos.validators';

/** Un caso de la matriz de pruebas de la guia (T05 a T10). */
interface CasoDePrueba {
  id: string;
  descripcion: string;
  solicitud: string;
  estadoEsperado: number;
  codigoEsperado: string | null;
  ejecutar: () => Observable<unknown>;
}

interface ResultadoCaso {
  estado: number;
  codigo: string | null;
  mensaje: string;
  ms: number;
  coincide: boolean;
}

/** Fecha local de hoy en ISO yyyy-MM-dd, sin pasar por UTC. */
function hoyIso(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/**
 * Diagnostico de la integracion Angular - Spring Boot (semana 16).
 * Muestra el estado de la API y de la base, valida un JSON tipado y ejecuta
 * los casos de falla de la matriz de la guia contra el backend real.
 */
@Component({
  selector: 'app-diagnostico',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule],
  templateUrl: './diagnostico.html',
  styleUrl: './diagnostico.scss',
})
export class DiagnosticoComponent {
  private readonly fb = inject(FormBuilder);
  private readonly diagnostico = inject(DiagnosticoService);

  protected readonly hoy = hoyIso();

  /* ------------------------------- Estado -------------------------------- */

  protected readonly estado = signal<EstadoDiagnostico | null>(null);
  protected readonly consultando = signal(false);
  protected readonly errorEstado = signal<ErrorApi | null>(null);

  /* ------------------------------ Validacion ----------------------------- */

  protected readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120)]],
    monto: [null as number | null, [Validators.required, importeValidator()]],
    fecha: ['', [Validators.required]],
    correo: ['', [Validators.email]],
  });

  protected readonly enviando = signal(false);
  protected readonly respuesta = signal<RespuestaDiagnostico | null>(null);
  protected readonly errorEnvio = signal<ErrorApi | null>(null);

  /* --------------------------- Casos de falla ---------------------------- */

  protected readonly casos: CasoDePrueba[] = [
    {
      id: 'T05',
      descripcion: 'POST válido con fecha ISO',
      solicitud: '{ "nombre": "Prueba integral", "monto": 125.50, "fecha": "2026-10-01" }',
      estadoEsperado: 200,
      codigoEsperado: null,
      ejecutar: () =>
        this.diagnostico.validar({ nombre: 'Prueba integral', monto: 125.5, fecha: '2026-10-01' }),
    },
    {
      id: 'T06',
      descripcion: 'Nombre de 1 carácter',
      solicitud: '{ "nombre": "A", "monto": 10, "fecha": "2026-10-01" }',
      estadoEsperado: 400,
      codigoEsperado: 'VALIDACION',
      ejecutar: () => this.diagnostico.enviarCrudo({ nombre: 'A', monto: 10, fecha: '2026-10-01' }),
    },
    {
      id: 'T07',
      descripcion: 'Monto negativo',
      solicitud: '{ "nombre": "Prueba", "monto": -10, "fecha": "2026-10-01" }',
      estadoEsperado: 400,
      codigoEsperado: 'VALIDACION',
      ejecutar: () =>
        this.diagnostico.enviarCrudo({ nombre: 'Prueba', monto: -10, fecha: '2026-10-01' }),
    },
    {
      id: 'T08',
      descripcion: 'Fecha dd/MM/yyyy',
      solicitud: '{ "nombre": "Prueba de fecha", "monto": 50, "fecha": "01/10/2026" }',
      estadoEsperado: 400,
      codigoEsperado: 'JSON_INVALIDO',
      ejecutar: () =>
        this.diagnostico.enviarCrudo({ nombre: 'Prueba de fecha', monto: 50, fecha: '01/10/2026' }),
    },
    {
      id: 'T09',
      descripcion: 'Sin el campo monto',
      solicitud: '{ "nombre": "Prueba", "fecha": "2026-10-01" }',
      estadoEsperado: 400,
      codigoEsperado: 'VALIDACION',
      ejecutar: () => this.diagnostico.enviarCrudo({ nombre: 'Prueba', fecha: '2026-10-01' }),
    },
    {
      id: 'T10',
      descripcion: 'Ruta en plural',
      solicitud: 'GET /api/diagnosticos/estado',
      estadoEsperado: 404,
      codigoEsperado: 'NO_ENCONTRADO',
      ejecutar: () => this.diagnostico.rutaInexistente(),
    },
  ];

  protected readonly resultados = signal<Record<string, ResultadoCaso>>({});
  protected readonly enCurso = signal<string | null>(null);

  /* ------------------------------- Acciones ------------------------------ */

  protected consultarEstado(): void {
    this.consultando.set(true);
    this.errorEstado.set(null);
    this.diagnostico
      .estado()
      .pipe(finalize(() => this.consultando.set(false)))
      .subscribe({
        next: (e) => this.estado.set(e),
        error: (fallo: ErrorApi) => {
          this.estado.set(null);
          this.errorEstado.set(fallo);
        },
      });
  }

  protected enviar(): void {
    this.respuesta.set(null);
    this.errorEnvio.set(null);

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const v = this.formulario.getRawValue();
    this.enviando.set(true);
    this.diagnostico
      .validar({
        nombre: v.nombre.trim(),
        monto: Number(v.monto),
        fecha: v.fecha,
        correo: v.correo.trim() || null,
      })
      .pipe(finalize(() => this.enviando.set(false)))
      .subscribe({
        next: (r) => this.respuesta.set(r),
        error: (fallo: ErrorApi) => this.errorEnvio.set(fallo),
      });
  }

  protected ejecutarCaso(caso: CasoDePrueba): void {
    const inicio = performance.now();
    this.enCurso.set(caso.id);

    const registrar = (estado: number, codigo: string | null, mensaje: string) =>
      this.resultados.update((actuales) => ({
        ...actuales,
        [caso.id]: {
          estado,
          codigo,
          mensaje,
          ms: Math.round(performance.now() - inicio),
          coincide: estado === caso.estadoEsperado && codigo === caso.codigoEsperado,
        },
      }));

    caso
      .ejecutar()
      .pipe(finalize(() => this.enCurso.set(null)))
      .subscribe({
        next: () => registrar(200, null, 'Datos recibidos y validados'),
        error: (fallo: ErrorApi) =>
          registrar(fallo.estado, fallo.codigo ?? null, fallo.mensaje),
      });
  }

  protected ejecutarTodos(): void {
    for (const caso of this.casos) {
      this.ejecutarCaso(caso);
    }
  }

  protected claseEstado(codigo: number): string {
    if (codigo >= 200 && codigo < 300) return 'badge badge-exito';
    if (codigo === 0 || codigo >= 500) return 'badge badge-peligro';
    return 'badge badge-advertencia';
  }
}
