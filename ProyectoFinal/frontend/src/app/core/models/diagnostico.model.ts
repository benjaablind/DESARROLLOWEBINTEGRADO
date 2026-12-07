/**
 * Contrato del diagnostico de integracion (semana 16).
 * Refleja los record EstadoDiagnostico, SolicitudDiagnostico y
 * RespuestaDiagnostico del backend. Las fechas viajan como texto ISO
 * yyyy-MM-dd y el monto como numero JSON (BigDecimal en Java).
 */
export interface BaseDeDatosDiagnostico {
  estado: 'CONECTADA' | 'SIN_CONEXION';
  motor: string | null;
  version: string | null;
  latenciaMs: number;
}

export interface EstadoDiagnostico {
  estado: 'OPERATIVO' | 'DEGRADADO';
  servicio: string;
  /** ISO yyyy-MM-dd */
  fecha: string;
  zonaHoraria: string;
  perfiles: string[];
  baseDeDatos: BaseDeDatosDiagnostico;
}

export interface SolicitudDiagnostico {
  nombre: string;
  monto: number;
  /** ISO yyyy-MM-dd, el valor de un <input type="date"> */
  fecha: string;
  correo?: string | null;
}

export interface RespuestaDiagnostico {
  mensaje: string;
  nombre: string;
  monto: number;
  fecha: string;
  correo: string | null;
}
