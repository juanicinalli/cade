import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = '/api';

// ---------------------------------------------------------------- usuarios
export interface Rol { id: number; nombre: string; descripcion: string | null; }
export interface Usuario { id: number; email: string; nombre: string; activo: boolean; roles: string[]; }
export interface NuevoUsuario { email: string; password: string; nombre: string; roles: string[]; }

// ---------------------------------------------------------------- dominio
export interface Configuracion {
  id: number;
  cotizacionDolar: number;
  fuenteCotizacion: string;
  valorHoraMo: number;
  ggDefectoPct: number;
  margenMinimoPct: number;
  ivaPct: number;
  puntoVenta: string;
  proximoNumero: number;
  validezDias: number;
  terminos: string;
  actualizadoEn: string | null;
}

export interface Categoria { id: number; nombre: string; ggPct: number; margenPct: number; }

export interface Cliente {
  id?: number;
  razonSocial: string;
  nombreFantasia?: string | null;
  cuit?: string | null;
  condicionIva?: string | null;
  contacto?: string | null;
  cargo?: string | null;
  email?: string | null;
  telefono?: string | null;
  direccion?: string | null;
  localidad?: string | null;
  provincia?: string | null;
  moneda: string;
  condicionPago?: string | null;
  descuentoPct: number;
  notas?: string | null;
  activo: boolean;
}

export interface Proveedor {
  id?: number;
  razonSocial: string;
  cuit?: string | null;
  rubro?: string | null;
  contacto?: string | null;
  email?: string | null;
  telefono?: string | null;
  monedaLista: string;
  colCodigo: string;
  colDescripcion?: string | null;
  colPrecio: string;
  filaInicio: number;
  preciosConIva: boolean;
  activo: boolean;
}

export interface MateriaPrima {
  id: number; codigo: string; descripcion: string; rubro: string | null; unidad: string;
  proveedorId: number | null; proveedor: string | null; codigoProveedor: string | null;
  precio: number; moneda: string; precioUsd: number; ivaPct: number;
  actualizadoEn: string; equiposQueLaUsan: number; ultimaVariacionPct: number | null; activo: boolean;
}
export interface MateriaPrimaRequest {
  codigo: string; descripcion: string; rubro: string | null; unidad: string;
  proveedorId: number | null; codigoProveedor: string | null; precio: number;
  moneda: string; ivaPct: number; activo: boolean;
}
export interface PrecioHist {
  fecha: string; precioAnterior: number | null; precioNuevo: number; moneda: string; origen: string; usuario: string;
}

export interface Componente {
  id: number; materiaPrimaId: number; codigo: string; descripcion: string; unidad: string; proveedor: string | null;
  cantidad: number; precioUnitUsd: number; subtotalUsd: number; precioActualizadoEn: string;
}
export interface Equipo {
  id: number; codigo: string; nombre: string; categoriaId: number; categoria: string; descripcion: string | null;
  horasMo: number | null; otrosCostos: number | null; ggPct: number | null; margenPct: number | null; tieneFoto: boolean;
  costoMateriales: number | null; manoObra: number | null; gg: number | null; ggPctEfectivo: number | null;
  costoTotal: number | null; margenPctEfectivo: number | null; precioVenta: number;
  recalculadoEn: string | null; activo: boolean; componentes: Componente[];
}
export interface EquipoRequest {
  codigo: string; nombre: string; categoriaId: number | null; descripcion: string | null;
  horasMo: number; otrosCostos: number; ggPct: number | null; margenPct: number | null; activo: boolean;
  componentes: { materiaPrimaId: number; cantidad: number }[];
}
export interface CostoHist { fecha: string; costoAnterior: number | null; costoNuevo: number; motivo: string; }

export interface CambioPrecio {
  codigoProveedor: string; materiaPrimaId: number; codigo: string; descripcion: string;
  precioAnterior: number; precioNuevo: number; variacionPct: number;
}
export interface NoEncontrado { fila: number; codigoProveedor: string; descripcion: string | null; precio: number; }
export interface EquipoAfectado {
  id: number; codigo: string; nombre: string; categoria: string; costoActual: number; costoNuevo: number; variacionPct: number;
}
export interface PreviewImportacion {
  proveedorId: number; proveedor: string; archivo: string; filasLeidas: number; coincidencias: number;
  suben: number; bajan: number; sinCambio: number; noEncontrados: number;
  cambios: CambioPrecio[]; sinCoincidencia: NoEncontrado[]; equiposAfectados: EquipoAfectado[];
}
export interface ResultadoImportacion { importacionId: number; actualizadas: number; equiposRecalculados: number; }
export interface ImportacionLista {
  id: number; proveedorId: number; archivo: string; filasLeidas: number; coincidencias: number;
  suben: number; bajan: number; noEncontrados: number; equiposRecalculados: number; usuario: string; fecha: string;
}

export interface PresupuestoItem {
  id: number; equipoId: number; codigo: string; descripcion: string; cantidad: number;
  precioUnit: number; subtotal: number; tieneFoto: boolean;
}
export interface Presupuesto {
  id: number; numero: string; clienteId: number; cliente: string; fecha: string; estado: string;
  moneda: string; cotizacion: number; descuentoPct: number; ivaPct: number; validezDias: number;
  plazoEntrega: string | null; condicionPago: string | null; observaciones: string | null;
  subtotal: number; descuento: number; iva: number; total: number; usuario: string;
  cantidadEquipos: number; items: PresupuestoItem[];
}
export interface PresupuestoRequest {
  clienteId: number | null; moneda: string; descuentoPct: number; validezDias: number;
  plazoEntrega: string; condicionPago: string; observaciones: string;
  items: { equipoId: number; cantidad: number }[];
}

export interface Dashboard {
  presupuestosMes: number; montoCotizadoMesUsd: number; aceptadosMes: number;
  materiasPrimasDesactualizadas: number; cotizacionDolar: number; fuenteCotizacion: string;
  ultimosPresupuestos: Presupuesto[]; alertas: string[];
}

export interface Auditoria { id: number; fecha: string; usuario: string; accion: string; entidad: string; entidadId: number | null; detalle: string; }
export interface Pagina<T> { content: T[]; totalElements: number; totalPages: number; number: number; }

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  // ---- Usuarios y roles ----
  listarUsuarios(): Observable<Usuario[]> { return this.http.get<Usuario[]>(`${API}/usuarios`); }
  listarRoles(): Observable<Rol[]> { return this.http.get<Rol[]>(`${API}/usuarios/roles`); }
  crearUsuario(u: NuevoUsuario): Observable<Usuario> { return this.http.post<Usuario>(`${API}/auth/register`, u); }
  actualizarRolesUsuario(id: number, roles: string[]): Observable<Usuario> {
    return this.http.put<Usuario>(`${API}/usuarios/${id}/roles`, roles);
  }
  cambiarEstadoUsuario(id: number, activo: boolean): Observable<Usuario> {
    return this.http.put<Usuario>(`${API}/usuarios/${id}/estado?activo=${activo}`, null);
  }
  restablecerClaveUsuario(id: number, password: string): Observable<void> {
    return this.http.put<void>(`${API}/usuarios/${id}/clave`, { password });
  }
  eliminarUsuario(id: number): Observable<void> { return this.http.delete<void>(`${API}/usuarios/${id}`); }

  // ---- Inicio y configuración ----
  dashboard(): Observable<Dashboard> { return this.http.get<Dashboard>(`${API}/dashboard`); }
  configuracion(): Observable<Configuracion> { return this.http.get<Configuracion>(`${API}/configuracion`); }
  guardarConfiguracion(c: Configuracion): Observable<Configuracion> { return this.http.put<Configuracion>(`${API}/configuracion`, c); }
  categorias(): Observable<Categoria[]> { return this.http.get<Categoria[]>(`${API}/categorias`); }
  crearCategoria(c: Partial<Categoria>): Observable<Categoria> { return this.http.post<Categoria>(`${API}/categorias`, c); }
  guardarCategoria(c: Categoria): Observable<Categoria> { return this.http.put<Categoria>(`${API}/categorias/${c.id}`, c); }

  // ---- Clientes ----
  clientes(): Observable<Cliente[]> { return this.http.get<Cliente[]>(`${API}/clientes`); }
  guardarCliente(c: Cliente): Observable<Cliente> {
    return c.id ? this.http.put<Cliente>(`${API}/clientes/${c.id}`, c) : this.http.post<Cliente>(`${API}/clientes`, c);
  }

  // ---- Proveedores ----
  proveedores(): Observable<Proveedor[]> { return this.http.get<Proveedor[]>(`${API}/proveedores`); }
  guardarProveedor(p: Proveedor): Observable<Proveedor> {
    return p.id ? this.http.put<Proveedor>(`${API}/proveedores/${p.id}`, p) : this.http.post<Proveedor>(`${API}/proveedores`, p);
  }

  // ---- Materias primas ----
  materiasPrimas(): Observable<MateriaPrima[]> { return this.http.get<MateriaPrima[]>(`${API}/materias-primas`); }
  historialPrecio(id: number): Observable<PrecioHist[]> { return this.http.get<PrecioHist[]>(`${API}/materias-primas/${id}/historial`); }
  guardarMateriaPrima(id: number | null, m: MateriaPrimaRequest): Observable<MateriaPrima> {
    return id ? this.http.put<MateriaPrima>(`${API}/materias-primas/${id}`, m) : this.http.post<MateriaPrima>(`${API}/materias-primas`, m);
  }

  // ---- Importación de listas ----
  importaciones(): Observable<ImportacionLista[]> { return this.http.get<ImportacionLista[]>(`${API}/importaciones`); }
  previewImportacion(proveedorId: number, archivo: File): Observable<PreviewImportacion> {
    return this.http.post<PreviewImportacion>(`${API}/importaciones/preview`, this.formArchivo(proveedorId, archivo));
  }
  confirmarImportacion(proveedorId: number, archivo: File): Observable<ResultadoImportacion> {
    return this.http.post<ResultadoImportacion>(`${API}/importaciones/confirmar`, this.formArchivo(proveedorId, archivo));
  }
  private formArchivo(proveedorId: number, archivo: File): FormData {
    const fd = new FormData();
    fd.append('proveedorId', String(proveedorId));
    fd.append('archivo', archivo);
    return fd;
  }

  // ---- Equipos ----
  equipos(): Observable<Equipo[]> { return this.http.get<Equipo[]>(`${API}/equipos`); }
  equipo(id: number): Observable<Equipo> { return this.http.get<Equipo>(`${API}/equipos/${id}`); }
  historialCosto(id: number): Observable<CostoHist[]> { return this.http.get<CostoHist[]>(`${API}/equipos/${id}/historial`); }
  guardarEquipo(id: number | null, e: EquipoRequest): Observable<Equipo> {
    return id ? this.http.put<Equipo>(`${API}/equipos/${id}`, e) : this.http.post<Equipo>(`${API}/equipos`, e);
  }
  duplicarEquipo(id: number): Observable<Equipo> { return this.http.post<Equipo>(`${API}/equipos/${id}/duplicar`, null); }
  fotoEquipo(id: number): Observable<Blob> { return this.http.get(`${API}/equipos/${id}/foto`, { responseType: 'blob' }); }
  subirFoto(id: number, archivo: File): Observable<void> {
    const fd = new FormData();
    fd.append('archivo', archivo);
    return this.http.put<void>(`${API}/equipos/${id}/foto`, fd);
  }

  // ---- Presupuestos ----
  presupuestos(): Observable<Presupuesto[]> { return this.http.get<Presupuesto[]>(`${API}/presupuestos`); }
  presupuesto(id: number): Observable<Presupuesto> { return this.http.get<Presupuesto>(`${API}/presupuestos/${id}`); }
  crearPresupuesto(p: PresupuestoRequest): Observable<Presupuesto> { return this.http.post<Presupuesto>(`${API}/presupuestos`, p); }
  cambiarEstado(id: number, estado: string): Observable<Presupuesto> {
    return this.http.put<Presupuesto>(`${API}/presupuestos/${id}/estado`, { estado });
  }
  pdf(id: number): Observable<Blob> { return this.http.get(`${API}/presupuestos/${id}/pdf`, { responseType: 'blob' }); }

  // ---- Auditoría ----
  auditoria(usuario: string, accion: string, pagina: number): Observable<Pagina<Auditoria>> {
    let p = new HttpParams().set('pagina', pagina).set('tamanio', 50);
    if (usuario) p = p.set('usuario', usuario);
    if (accion) p = p.set('accion', accion);
    return this.http.get<Pagina<Auditoria>>(`${API}/auditoria`, { params: p });
  }
  accionesAuditoria(): Observable<string[]> { return this.http.get<string[]>(`${API}/auditoria/acciones`); }

  /** Descarga un blob como archivo. */
  static descargar(blob: Blob, nombre: string) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = nombre;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
}
