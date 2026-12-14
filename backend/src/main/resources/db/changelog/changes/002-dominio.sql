--liquibase formatted sql

--changeset cade:002-dominio
-- Configuracion general (una sola fila, id = 1)
CREATE TABLE configuracion (
    id                 BIGINT        PRIMARY KEY,
    cotizacion_dolar   NUMERIC(14,4) NOT NULL,
    fuente_cotizacion  VARCHAR(60)   NOT NULL DEFAULT 'Manual',
    valor_hora_mo      NUMERIC(14,4) NOT NULL,
    gg_defecto_pct     NUMERIC(6,2)  NOT NULL,
    margen_minimo_pct  NUMERIC(6,2)  NOT NULL,
    iva_pct            NUMERIC(6,2)  NOT NULL,
    punto_venta        VARCHAR(4)    NOT NULL,
    proximo_numero     INTEGER       NOT NULL,
    validez_dias       INTEGER       NOT NULL,
    terminos           TEXT,
    actualizado_en     TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE categoria (
    id          BIGSERIAL    PRIMARY KEY,
    nombre      VARCHAR(120) NOT NULL UNIQUE,
    gg_pct      NUMERIC(6,2) NOT NULL,
    margen_pct  NUMERIC(6,2) NOT NULL
);

CREATE TABLE cliente (
    id               BIGSERIAL    PRIMARY KEY,
    razon_social     VARCHAR(200) NOT NULL,
    nombre_fantasia  VARCHAR(200),
    cuit             VARCHAR(20),
    condicion_iva    VARCHAR(60),
    contacto         VARCHAR(160),
    cargo            VARCHAR(120),
    email            VARCHAR(180),
    telefono         VARCHAR(60),
    direccion        VARCHAR(200),
    localidad        VARCHAR(120),
    provincia        VARCHAR(80),
    moneda           VARCHAR(3)   NOT NULL DEFAULT 'USD',
    condicion_pago   VARCHAR(160),
    descuento_pct    NUMERIC(6,2) NOT NULL DEFAULT 0,
    notas            TEXT,
    activo           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE proveedor (
    id                BIGSERIAL    PRIMARY KEY,
    razon_social      VARCHAR(200) NOT NULL,
    cuit              VARCHAR(20),
    rubro             VARCHAR(120),
    contacto          VARCHAR(160),
    email             VARCHAR(180),
    telefono          VARCHAR(60),
    -- Formato de su lista de precios (columnas de Excel: A, B, C...)
    moneda_lista      VARCHAR(3)   NOT NULL DEFAULT 'USD',
    col_codigo        VARCHAR(3)   NOT NULL DEFAULT 'A',
    col_descripcion   VARCHAR(3),
    col_precio        VARCHAR(3)   NOT NULL DEFAULT 'B',
    fila_inicio       INTEGER      NOT NULL DEFAULT 2,
    precios_con_iva   BOOLEAN      NOT NULL DEFAULT FALSE,
    activo            BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE materia_prima (
    id                BIGSERIAL     PRIMARY KEY,
    codigo            VARCHAR(40)   NOT NULL UNIQUE,
    descripcion       VARCHAR(250)  NOT NULL,
    rubro             VARCHAR(120),
    unidad            VARCHAR(20)   NOT NULL,
    proveedor_id      BIGINT        REFERENCES proveedor(id),
    codigo_proveedor  VARCHAR(60),
    precio            NUMERIC(14,4) NOT NULL DEFAULT 0,
    moneda            VARCHAR(3)    NOT NULL DEFAULT 'USD',
    iva_pct           NUMERIC(6,2)  NOT NULL DEFAULT 21,
    actualizado_en    TIMESTAMP     NOT NULL DEFAULT now(),
    activo            BOOLEAN       NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX ux_mp_proveedor_codigo ON materia_prima(proveedor_id, codigo_proveedor);

CREATE TABLE precio_historial (
    id                BIGSERIAL     PRIMARY KEY,
    materia_prima_id  BIGINT        NOT NULL REFERENCES materia_prima(id) ON DELETE CASCADE,
    precio_anterior   NUMERIC(14,4),
    precio_nuevo      NUMERIC(14,4) NOT NULL,
    moneda            VARCHAR(3)    NOT NULL,
    origen            VARCHAR(20)   NOT NULL,
    importacion_id    BIGINT,
    usuario           VARCHAR(180),
    fecha             TIMESTAMP     NOT NULL DEFAULT now()
);
CREATE INDEX idx_precio_hist_mp ON precio_historial(materia_prima_id);

CREATE TABLE equipo (
    id                 BIGSERIAL     PRIMARY KEY,
    codigo             VARCHAR(40)   NOT NULL UNIQUE,
    nombre             VARCHAR(200)  NOT NULL,
    categoria_id       BIGINT        NOT NULL REFERENCES categoria(id),
    descripcion        TEXT,
    horas_mo           NUMERIC(10,2) NOT NULL DEFAULT 0,
    otros_costos       NUMERIC(14,4) NOT NULL DEFAULT 0,
    -- NULL = se usan los de la categoria
    gg_pct             NUMERIC(6,2),
    margen_pct         NUMERIC(6,2),
    foto               BYTEA,
    foto_tipo          VARCHAR(60),
    -- Costos calculados (USD). Se recalculan solos al cambiar una materia prima.
    costo_materiales   NUMERIC(14,4) NOT NULL DEFAULT 0,
    costo_total        NUMERIC(14,4) NOT NULL DEFAULT 0,
    precio_venta       NUMERIC(14,4) NOT NULL DEFAULT 0,
    recalculado_en     TIMESTAMP,
    activo             BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE equipo_componente (
    id                BIGSERIAL     PRIMARY KEY,
    equipo_id         BIGINT        NOT NULL REFERENCES equipo(id) ON DELETE CASCADE,
    materia_prima_id  BIGINT        NOT NULL REFERENCES materia_prima(id),
    cantidad          NUMERIC(14,4) NOT NULL
);
CREATE INDEX idx_componente_equipo ON equipo_componente(equipo_id);
CREATE INDEX idx_componente_mp ON equipo_componente(materia_prima_id);

CREATE TABLE costo_historial (
    id             BIGSERIAL     PRIMARY KEY,
    equipo_id      BIGINT        NOT NULL REFERENCES equipo(id) ON DELETE CASCADE,
    costo_anterior NUMERIC(14,4),
    costo_nuevo    NUMERIC(14,4) NOT NULL,
    motivo         VARCHAR(250),
    fecha          TIMESTAMP     NOT NULL DEFAULT now()
);
CREATE INDEX idx_costo_hist_equipo ON costo_historial(equipo_id);

CREATE TABLE importacion_lista (
    id                    BIGSERIAL    PRIMARY KEY,
    proveedor_id          BIGINT       NOT NULL REFERENCES proveedor(id),
    archivo               VARCHAR(250),
    filas_leidas          INTEGER      NOT NULL DEFAULT 0,
    coincidencias         INTEGER      NOT NULL DEFAULT 0,
    suben                 INTEGER      NOT NULL DEFAULT 0,
    bajan                 INTEGER      NOT NULL DEFAULT 0,
    no_encontrados        INTEGER      NOT NULL DEFAULT 0,
    equipos_recalculados  INTEGER      NOT NULL DEFAULT 0,
    usuario               VARCHAR(180),
    fecha                 TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE presupuesto (
    id               BIGSERIAL     PRIMARY KEY,
    numero           VARCHAR(20)   NOT NULL UNIQUE,
    cliente_id       BIGINT        NOT NULL REFERENCES cliente(id),
    fecha            DATE          NOT NULL,
    estado           VARCHAR(20)   NOT NULL DEFAULT 'BORRADOR',
    moneda           VARCHAR(3)    NOT NULL DEFAULT 'USD',
    cotizacion       NUMERIC(14,4) NOT NULL,
    descuento_pct    NUMERIC(6,2)  NOT NULL DEFAULT 0,
    iva_pct          NUMERIC(6,2)  NOT NULL,
    validez_dias     INTEGER       NOT NULL,
    plazo_entrega    VARCHAR(120),
    condicion_pago   VARCHAR(160),
    observaciones    TEXT,
    subtotal         NUMERIC(14,4) NOT NULL DEFAULT 0,
    descuento        NUMERIC(14,4) NOT NULL DEFAULT 0,
    iva              NUMERIC(14,4) NOT NULL DEFAULT 0,
    total            NUMERIC(14,4) NOT NULL DEFAULT 0,
    usuario          VARCHAR(180),
    created_at       TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE presupuesto_item (
    id              BIGSERIAL     PRIMARY KEY,
    presupuesto_id  BIGINT        NOT NULL REFERENCES presupuesto(id) ON DELETE CASCADE,
    equipo_id       BIGINT        REFERENCES equipo(id),
    codigo          VARCHAR(40),
    descripcion     VARCHAR(250)  NOT NULL,
    cantidad        NUMERIC(10,2) NOT NULL,
    precio_unit     NUMERIC(14,4) NOT NULL,
    subtotal        NUMERIC(14,4) NOT NULL,
    orden           INTEGER       NOT NULL DEFAULT 0
);
CREATE INDEX idx_pres_item ON presupuesto_item(presupuesto_id);

-- Registro de cada accion de cada usuario
CREATE TABLE auditoria (
    id          BIGSERIAL    PRIMARY KEY,
    fecha       TIMESTAMP    NOT NULL DEFAULT now(),
    usuario     VARCHAR(180),
    accion      VARCHAR(60)  NOT NULL,
    entidad     VARCHAR(60),
    entidad_id  BIGINT,
    detalle     TEXT
);
CREATE INDEX idx_auditoria_fecha ON auditoria(fecha DESC);
