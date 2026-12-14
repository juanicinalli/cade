--liquibase formatted sql

--changeset cade:003-configuracion
INSERT INTO configuracion (id, cotizacion_dolar, fuente_cotizacion, valor_hora_mo, gg_defecto_pct, margen_minimo_pct,
                           iva_pct, punto_venta, proximo_numero, validez_dias, terminos)
VALUES (1, 1575, 'BNA vendedor', 18, 12, 25, 10.5, '0001', 1, 15,
'[Texto de terminos y condiciones provisto por CADE]
1. Validez de la oferta: segun lo indicado en el presupuesto.
2. Forma de pago: segun lo indicado en el presupuesto.
3. Garantia, flete, instalacion y puesta en marcha: [a completar por CADE].');

--changeset cade:003-datos-ejemplo
--comment: Datos de EJEMPLO para la demo (nombres y precios inventados). Se reemplazan por los reales de CADE.
INSERT INTO categoria (nombre, gg_pct, margen_pct) VALUES
  ('Playa de faena bovinos', 12, 30),
  ('Playa de faena porcinos', 12, 35),
  ('Filtro sanitario', 10, 35),
  ('Subproductos', 12, 32),
  ('Productos varios', 10, 28);

INSERT INTO proveedor (razon_social, rubro, contacto, email, moneda_lista, col_codigo, col_descripcion, col_precio, fila_inicio) VALUES
  ('Aceros del Litoral S.R.L.', 'Aceros y chapas',      'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'D', 3),
  ('Inox Rosario',              'Caños y perfiles',     'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2),
  ('Metalurgica Funes',         'Mallas',               'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2),
  ('Transmisiones Rosario',     'Motores y transmision','Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2),
  ('Rulemanes Centro',          'Rodamientos',          'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2),
  ('Gomas Industriales S.A.',   'Gomas y plasticos',    'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2),
  ('Electro Carcarana',         'Electricos',           'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2),
  ('Bulonera del Sur',          'Buloneria',            'Ventas', 'ventas@ejemplo.com', 'USD', 'A', 'B', 'C', 2);

INSERT INTO materia_prima (codigo, descripcion, rubro, unidad, proveedor_id, codigo_proveedor, precio, moneda)
SELECT v.codigo, v.descripcion, v.rubro, v.unidad, p.id, v.cod_prov, v.precio, 'USD'
FROM (VALUES
  ('MP-0101', 'Chapa inox AISI 304 2 mm',              'Aceros y chapas',       'm2',  'Aceros del Litoral S.R.L.', 'AL-CH304-20',  98.50),
  ('MP-0102', 'Chapa inox AISI 304 1,5 mm',            'Aceros y chapas',       'm2',  'Aceros del Litoral S.R.L.', 'AL-CH304-15',  76.10),
  ('MP-0103', 'Chapa inox AISI 304 3 mm',              'Aceros y chapas',       'm2',  'Aceros del Litoral S.R.L.', 'AL-CH304-30', 142.80),
  ('MP-0140', 'Chapa inox AISI 430 1 mm',              'Aceros y chapas',       'm2',  'Aceros del Litoral S.R.L.', 'AL-CH430-10',  41.30),
  ('MP-0115', 'Caño AISI 304 50,8 x 1,5 mm',           'Caños y perfiles',      'm',   'Aceros del Litoral S.R.L.', 'AL-TB304-508', 21.40),
  ('MP-0116', 'Caño AISI 304 38,1 x 1,5 mm',           'Caños y perfiles',      'm',   'Aceros del Litoral S.R.L.', 'AL-TB304-381', 16.90),
  ('MP-0120', 'Planchuela AISI 304 50 x 6 mm',         'Caños y perfiles',      'm',   'Inox Rosario',              'PL-50x6-304',  18.25),
  ('MP-0124', 'Perfil angulo AISI 304 1 1/2"',         'Caños y perfiles',      'm',   'Inox Rosario',              'AN-112-304',   14.60),
  ('MP-0131', 'Malla inox AISI 304 10 x 10 mm',        'Mallas',                'm2',  'Metalurgica Funes',         'MALLA-1010',   52.30),
  ('MP-0230', 'Motorreductor 3 HP',                    'Motores y transmision', 'u',   'Transmisiones Rosario',     'TR-MR3HP',   1240.00),
  ('MP-0312', 'Rodamiento UCF 207',                    'Rodamientos',           'u',   'Rulemanes Centro',          'UCF207',       38.90),
  ('MP-0418', 'Paleta de goma para peladora',          'Gomas y plasticos',     'u',   'Gomas Industriales S.A.',   'GI-PAL-01',     6.80),
  ('MP-0520', 'Tablero electrico con variador',        'Electricos',            'u',   'Electro Carcarana',         'EC-TV-3HP',   890.00),
  ('MP-0611', 'Kit buloneria inoxidable',              'Buloneria',             'kit', 'Bulonera del Sur',          'BS-KIT-INOX', 145.00)
) AS v(codigo, descripcion, rubro, unidad, proveedor, cod_prov, precio)
JOIN proveedor p ON p.razon_social = v.proveedor;

INSERT INTO equipo (codigo, nombre, categoria_id, descripcion, horas_mo, otros_costos)
SELECT v.codigo, v.nombre, c.id, v.descripcion, v.horas, v.otros
FROM (VALUES
  ('EQ-PP-012', 'Peladora de cerdos',          'Playa de faena porcinos', 'Peladora en acero inoxidable AISI 304 con tablero electrico y variador de velocidad.', 60, 120),
  ('EQ-PP-003', 'Restrainer',                  'Playa de faena porcinos', 'Restrainer para insensibilizacion, estructura en acero inoxidable.',                   90, 300),
  ('EQ-FS-004', 'Lavasuelas - paso obligado',  'Filtro sanitario',        'Lavasuelas de paso obligado en acero inoxidable.',                                      12,  40),
  ('EQ-PB-021', 'Guinche de izaje',            'Playa de faena bovinos',  'Guinche de izaje para playa de faena bovina.',                                          40, 150),
  ('EQ-SP-007', 'Lavadora de lenguas',         'Subproductos',            'Lavadora de lenguas en acero inoxidable.',                                              35,  80)
) AS v(codigo, nombre, categoria, descripcion, horas, otros)
JOIN categoria c ON c.nombre = v.categoria;

INSERT INTO equipo_componente (equipo_id, materia_prima_id, cantidad)
SELECT e.id, m.id, v.cantidad
FROM (VALUES
  ('EQ-PP-012','MP-0101',14), ('EQ-PP-012','MP-0115',36), ('EQ-PP-012','MP-0230',1), ('EQ-PP-012','MP-0312',4),
  ('EQ-PP-012','MP-0418',48), ('EQ-PP-012','MP-0520',1), ('EQ-PP-012','MP-0611',1),
  ('EQ-PP-003','MP-0101',18), ('EQ-PP-003','MP-0120',24), ('EQ-PP-003','MP-0124',30), ('EQ-PP-003','MP-0230',2),
  ('EQ-PP-003','MP-0312',8),  ('EQ-PP-003','MP-0520',1), ('EQ-PP-003','MP-0611',2),
  ('EQ-FS-004','MP-0102',3.5),('EQ-FS-004','MP-0115',8), ('EQ-FS-004','MP-0131',0.5), ('EQ-FS-004','MP-0611',1),
  ('EQ-PB-021','MP-0120',12), ('EQ-PB-021','MP-0124',20), ('EQ-PB-021','MP-0230',1), ('EQ-PB-021','MP-0312',4), ('EQ-PB-021','MP-0611',1),
  ('EQ-SP-007','MP-0102',4),  ('EQ-SP-007','MP-0115',10), ('EQ-SP-007','MP-0131',1), ('EQ-SP-007','MP-0230',1),
  ('EQ-SP-007','MP-0520',1),  ('EQ-SP-007','MP-0611',1)
) AS v(equipo, mp, cantidad)
JOIN equipo e ON e.codigo = v.equipo
JOIN materia_prima m ON m.codigo = v.mp;

INSERT INTO cliente (razon_social, nombre_fantasia, cuit, condicion_iva, contacto, cargo, email, localidad, provincia, condicion_pago, descuento_pct) VALUES
  ('Frigorifico Las Lomas S.A.',   'Las Lomas',  '30-00000000-0', 'Responsable inscripto', 'Ing. Pablo Ferrero',  'Jefe de planta', 'contacto@ejemplo.com', 'Rosario',  'Santa Fe',     '50% anticipo - 50% contra entrega', 5),
  ('Frigorifico El Ombu S.A.',     'El Ombu',    '30-00000000-0', 'Responsable inscripto', 'Ing. Martin Ferraro', 'Jefe de planta', 'contacto@ejemplo.com', 'Roldan',   'Santa Fe',     '50% anticipo - 50% contra entrega', 0),
  ('Faenadora Los Alamos',         'Los Alamos', '30-00000000-0', 'Responsable inscripto', 'Sofia Rivas',         'Compras',        'contacto@ejemplo.com', 'Marcos Juarez', 'Cordoba', '30% anticipo - saldo a 30 dias',    0),
  ('Coop. Frigorifica Santa Rita', 'Santa Rita', '30-00000000-0', 'Responsable inscripto', 'Jorge Benitez',       'Gerente',        'contacto@ejemplo.com', 'Venado Tuerto', 'Santa Fe', '50% anticipo - 50% contra entrega', 3);
