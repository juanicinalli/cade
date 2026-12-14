import { Routes } from '@angular/router';
import { LoginComponent } from './login/login.component';
import { RecuperarComponent } from './recuperar/recuperar.component';
import { RestablecerComponent } from './restablecer/restablecer.component';
import { CambiarClaveComponent } from './cambiar-clave/cambiar-clave.component';
import { UsuariosComponent } from './usuarios/usuarios.component';
import { InicioComponent } from './inicio/inicio.component';
import { ClientesComponent } from './clientes/clientes.component';
import { ProveedoresComponent } from './proveedores/proveedores.component';
import { MateriasPrimasComponent } from './materias-primas/materias-primas.component';
import { ImportarComponent } from './importar/importar.component';
import { EquiposComponent } from './equipos/equipos.component';
import { EquipoDetalleComponent } from './equipos/equipo-detalle.component';
import { PresupuestosComponent } from './presupuestos/presupuestos.component';
import { PresupuestoNuevoComponent } from './presupuestos/presupuesto-nuevo.component';
import { PresupuestoDetalleComponent } from './presupuestos/presupuesto-detalle.component';
import { AuditoriaComponent } from './auditoria/auditoria.component';
import { ConfiguracionComponent } from './configuracion/configuracion.component';
import { adminGuard, authGuard, rolGuard, sesionGuard } from './auth.guard';

const COSTOS = { roles: ['ADMIN', 'COSTOS'] };
const COMERCIAL = { roles: ['ADMIN', 'COMERCIAL'] };

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },
  { path: 'login', component: LoginComponent },
  { path: 'recuperar', component: RecuperarComponent },
  { path: 'restablecer', component: RestablecerComponent },
  { path: 'cambiar-clave', component: CambiarClaveComponent, canActivate: [sesionGuard] },

  { path: 'inicio', component: InicioComponent, canActivate: [authGuard] },
  { path: 'presupuestos', component: PresupuestosComponent, canActivate: [authGuard] },
  { path: 'presupuestos/nuevo', component: PresupuestoNuevoComponent, canActivate: [rolGuard], data: COMERCIAL },
  { path: 'presupuestos/:id', component: PresupuestoDetalleComponent, canActivate: [authGuard] },
  { path: 'equipos', component: EquiposComponent, canActivate: [authGuard] },
  { path: 'equipos/nuevo', component: EquipoDetalleComponent, canActivate: [rolGuard], data: COSTOS },
  { path: 'equipos/:id', component: EquipoDetalleComponent, canActivate: [authGuard] },
  { path: 'materias-primas', component: MateriasPrimasComponent, canActivate: [rolGuard], data: COSTOS },
  { path: 'importar', component: ImportarComponent, canActivate: [rolGuard], data: COSTOS },
  { path: 'proveedores', component: ProveedoresComponent, canActivate: [rolGuard], data: COSTOS },
  { path: 'clientes', component: ClientesComponent, canActivate: [authGuard] },
  { path: 'auditoria', component: AuditoriaComponent, canActivate: [adminGuard] },
  { path: 'configuracion', component: ConfiguracionComponent, canActivate: [authGuard] },
  { path: 'usuarios', component: UsuariosComponent, canActivate: [adminGuard] },
  { path: '**', redirectTo: 'inicio' },
];
