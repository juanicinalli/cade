--liquibase formatted sql

--changeset cade:005-presupuestos-ejemplo
--comment: Presupuestos de DEMO para que el inicio y el historial no esten vacios. Borrar antes de produccion.

INSERT INTO presupuesto (numero, cliente_id, fecha, estado, moneda, cotizacion, descuento_pct, iva_pct, validez_dias,
    plazo_entrega, condicion_pago, subtotal, descuento, iva, total, usuario, created_at)
VALUES ('0001-00001', 2, CURRENT_DATE - 24, 'RECHAZADO', 'USD', 1575, 0, 10.5, 15, '45 dias habiles',
    '50% anticipo, saldo contra entrega', 8507.7, 0.0, 893.31, 9401.01, 'comercial@cade.ar', now() - interval '24 days');
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 2, 4253.85, 8507.7, 0 FROM presupuesto p, equipo e WHERE p.numero = '0001-00001' AND e.codigo = 'EQ-PB-021';
INSERT INTO presupuesto (numero, cliente_id, fecha, estado, moneda, cotizacion, descuento_pct, iva_pct, validez_dias,
    plazo_entrega, condicion_pago, subtotal, descuento, iva, total, usuario, created_at)
VALUES ('0001-00002', 3, CURRENT_DATE - 9, 'ACEPTADO', 'USD', 1575, 5, 10.5, 15, '45 dias habiles',
    '50% anticipo, saldo contra entrega', 10393.07, 519.65, 1036.71, 10910.13, 'comercial@cade.ar', now() - interval '9 days');
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 4, 1284.08, 5136.32, 0 FROM presupuesto p, equipo e WHERE p.numero = '0001-00002' AND e.codigo = 'EQ-FS-004';
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 1, 5256.75, 5256.75, 1 FROM presupuesto p, equipo e WHERE p.numero = '0001-00002' AND e.codigo = 'EQ-SP-007';
INSERT INTO presupuesto (numero, cliente_id, fecha, estado, moneda, cotizacion, descuento_pct, iva_pct, validez_dias,
    plazo_entrega, condicion_pago, subtotal, descuento, iva, total, usuario, created_at)
VALUES ('0001-00003', 1, CURRENT_DATE - 4, 'ENVIADO', 'USD', 1575, 0, 10.5, 15, '45 dias habiles',
    '50% anticipo, saldo contra entrega', 24713.82, 0.0, 2594.95, 27308.77, 'comercial@cade.ar', now() - interval '4 days');
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 1, 9232.88, 9232.88, 0 FROM presupuesto p, equipo e WHERE p.numero = '0001-00003' AND e.codigo = 'EQ-PP-012';
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 1, 12912.78, 12912.78, 1 FROM presupuesto p, equipo e WHERE p.numero = '0001-00003' AND e.codigo = 'EQ-PP-003';
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 2, 1284.08, 2568.16, 2 FROM presupuesto p, equipo e WHERE p.numero = '0001-00003' AND e.codigo = 'EQ-FS-004';
INSERT INTO presupuesto (numero, cliente_id, fecha, estado, moneda, cotizacion, descuento_pct, iva_pct, validez_dias,
    plazo_entrega, condicion_pago, subtotal, descuento, iva, total, usuario, created_at)
VALUES ('0001-00004', 4, CURRENT_DATE - 1, 'BORRADOR', 'USD', 1575, 3, 10.5, 15, '45 dias habiles',
    '50% anticipo, saldo contra entrega', 9232.88, 276.99, 940.37, 9896.26, 'comercial@cade.ar', now() - interval '1 days');
INSERT INTO presupuesto_item (presupuesto_id, equipo_id, codigo, descripcion, cantidad, precio_unit, subtotal, orden)
SELECT p.id, e.id, e.codigo, e.nombre, 1, 9232.88, 9232.88, 0 FROM presupuesto p, equipo e WHERE p.numero = '0001-00004' AND e.codigo = 'EQ-PP-012';

UPDATE configuracion SET proximo_numero = 5 WHERE id = 1;
