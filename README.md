# CADE · Sistema de costos y presupuestos

Primer avance (demo) para Metalúrgica CADE SRL. Snap Solutions.
Misma arquitectura que el sistema de Tecnofrig:

| Capa | Tecnología |
|---|---|
| Base de datos | PostgreSQL 16, migraciones con Liquibase (`backend/src/main/resources/db/changelog`) |
| Backend | Spring Boot 3.3 · Java 17 · JPA · Spring Security con JWT · Apache POI (listas Excel) · OpenPDF (PDF) |
| Frontend | Angular 17 (componentes standalone) servido por nginx |
| Despliegue | docker compose (db + backend + frontend) |

## Levantarlo

```bash
cp .env.example .env          # completar JWT_SECRET (openssl rand -base64 48)
docker compose up --build
```

Abrir **http://localhost:8190**.

Puertos: frontend 8190, backend 127.0.0.1:8183, Postgres 127.0.0.1:5440. Si alguno está ocupado, cambialo en `.env` (`FRONTEND_PORT`, `BACKEND_PORT`, `DB_PORT`).

Para desarrollo del frontend con recarga: `cd frontend && npm install && npm start` (usa `proxy.conf.json` contra el backend en 8183).

## Usuarios de demo

Clave de todos: **`CadeDemo2026`**

| Usuario | Rol | Qué ve |
|---|---|---|
| admin@cade.ar | ADMIN | Todo, incluidos usuarios, auditoría y configuración |
| costos@cade.ar | COSTOS | Materias primas, proveedores, importación de listas, costos de equipos |
| comercial@cade.ar | COMERCIAL | Clientes y presupuestos; ve precio de venta, **no** costos ni márgenes |
| consulta@cade.ar | CONSULTA | Solo lectura |

> Los usuarios, clientes, proveedores, materias primas, equipos y presupuestos de ejemplo son **ficticios** (changesets 001, 003, 004 y 005). Se borran antes de pasar a producción.

## Recorrido sugerido para la demo

1. Entrar como `admin@cade.ar` → **Inicio**: KPIs del mes, últimos presupuestos, alertas.
2. **Materias primas** → editar el precio de una chapa: avisa cuántos equipos la usan y al guardar los recalcula.
3. **Equipamiento** → *Peladora de cerdos*: formación del precio (materiales + mano de obra + GG + margen), detalle de materiales e historial de costo.
4. **Importar lista** (carpeta `demo/`), en este orden:
   - `01-Aceros-del-Litoral-diciembre-2026.xlsx` → proveedor *Aceros del Litoral*: 22 filas, 6 coinciden (chapas y caños +8 %, chapa 430 −2,9 %, uno sin cambio), 16 códigos que no son materias primas de CADE. Afecta a 4 equipos.
   - `02-Inox-Rosario-diciembre-2026.xlsx` → *Inox Rosario*: otro formato de planilla (precio en columna C, sin título). Planchuela +9 %, ángulo +4,8 %.
   - `03-Transmisiones-Rosario-diciembre-2026.csv` → *Transmisiones Rosario*: CSV con punto y coma y precios tipo `USD 1.302,00`. Motorreductor +5 %, afecta a 4 equipos.
5. **Presupuestos → Nuevo** → cliente, equipos, moneda USD/ARS, descuento → *Guardar y ver PDF*.
6. Selector **USD / ARS** del encabezado: todo el sistema se ve en pesos a la cotización configurada.
7. **Auditoría** (quién hizo qué) y **Usuarios** (roles). Entrar como `comercial@cade.ar` para ver que no aparecen costos.

## Cálculo del precio de un equipo (USD)

```
materiales  = Σ cantidad × precio de la materia prima (las cargadas en ARS se pasan a USD con la cotización)
directo     = materiales + horas de mano de obra × valor hora + otros costos
costo total = directo × (1 + gastos generales %)
precio      = costo total × (1 + margen %)
```

GG y margen salen de la categoría del equipo, salvo que el equipo tenga uno propio.
Cambiar un precio (a mano o por lista), la cotización, el valor hora o los % de una categoría recalcula en cascada y deja historial.

## Pendiente de definir con CADE

- Formato real del PDF (hoy es un modelo provisorio con la identidad de CADE) y sus términos y condiciones.
- Formato de las listas de cada proveedor (columnas, moneda, si traen IVA).
- Estructura real de costos: qué entra en "otros costos", cómo calculan hoy GG y margen.
- Carga inicial: materias primas, equipos con su detalle, clientes.

## Estructura

```
backend/   Spring Boot (com.snap.cade): domain, repo, service, web, security, config
frontend/  Angular: inicio, presupuestos, equipos, materias-primas, importar, proveedores, clientes, auditoria, configuracion, usuarios
demo/      Listas de precios de ejemplo para la importación y planilla modelo para la carga inicial (04-Planilla-carga-inicial-CADE.xlsx)
```
