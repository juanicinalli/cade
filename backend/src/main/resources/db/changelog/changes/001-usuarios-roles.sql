--liquibase formatted sql

--changeset cade:001-usuarios-roles
CREATE TABLE rol (
    id          BIGSERIAL    PRIMARY KEY,
    nombre      VARCHAR(50)  NOT NULL UNIQUE,
    descripcion VARCHAR(200)
);

CREATE TABLE usuario (
    id                   BIGSERIAL    PRIMARY KEY,
    email                VARCHAR(180) NOT NULL UNIQUE,
    password_hash        VARCHAR(100) NOT NULL,
    nombre               VARCHAR(160) NOT NULL,
    activo               BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMP    NOT NULL DEFAULT now(),
    -- Ultimo cambio de clave: los JWT emitidos antes se rechazan (cierra sesiones).
    clave_actualizada_en TIMESTAMP,
    -- Clave temporal: mientras sea TRUE la API solo permite cambiarla.
    debe_cambiar_clave   BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE usuario_rol (
    usuario_id BIGINT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    rol_id     BIGINT NOT NULL REFERENCES rol(id)     ON DELETE CASCADE,
    PRIMARY KEY (usuario_id, rol_id)
);

-- Tokens de recuperacion por mail. Se guarda SOLO el hash SHA-256 del token.
CREATE TABLE password_reset_token (
    id          BIGSERIAL   PRIMARY KEY,
    usuario_id  BIGINT      NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expira_en   TIMESTAMP   NOT NULL,
    usado_en    TIMESTAMP,
    created_at  TIMESTAMP   NOT NULL DEFAULT now()
);
CREATE INDEX idx_password_reset_token_usuario ON password_reset_token(usuario_id);

--changeset cade:001-seed-roles
INSERT INTO rol (nombre, descripcion) VALUES ('ADMIN',     'Control total: usuarios, configuracion, margenes y registro de acciones');
INSERT INTO rol (nombre, descripcion) VALUES ('COSTOS',    'Materias primas, proveedores, listas de precios y costos de equipos');
INSERT INTO rol (nombre, descripcion) VALUES ('COMERCIAL', 'Clientes y presupuestos. Ve precios de venta, no costos ni margenes');
INSERT INTO rol (nombre, descripcion) VALUES ('CONSULTA',  'Solo lectura');

--changeset cade:001-seed-usuarios-demo
--comment: Usuarios de DEMOSTRACION (clave CadeDemo2026). Borrarlos antes de pasar a produccion.
INSERT INTO usuario (email, password_hash, nombre, activo) VALUES
  ('admin@cade.ar',     '$2b$10$oPIZd5XR08lEHrSUssQroO8UAMHmmr2fJKkS8f.Ul7jMAKJhRl1zu', 'Administrador (demo)', TRUE),
  ('costos@cade.ar',    '$2b$10$oPIZd5XR08lEHrSUssQroO8UAMHmmr2fJKkS8f.Ul7jMAKJhRl1zu', 'Mariana Gomez (demo)', TRUE),
  ('comercial@cade.ar', '$2b$10$oPIZd5XR08lEHrSUssQroO8UAMHmmr2fJKkS8f.Ul7jMAKJhRl1zu', 'Lucas Pereyra (demo)', TRUE),
  ('consulta@cade.ar',  '$2b$10$oPIZd5XR08lEHrSUssQroO8UAMHmmr2fJKkS8f.Ul7jMAKJhRl1zu', 'Diego Romero (demo)',  TRUE);
INSERT INTO usuario_rol (usuario_id, rol_id) SELECT u.id, r.id FROM usuario u, rol r WHERE u.email = 'admin@cade.ar'     AND r.nombre = 'ADMIN';
INSERT INTO usuario_rol (usuario_id, rol_id) SELECT u.id, r.id FROM usuario u, rol r WHERE u.email = 'costos@cade.ar'    AND r.nombre = 'COSTOS';
INSERT INTO usuario_rol (usuario_id, rol_id) SELECT u.id, r.id FROM usuario u, rol r WHERE u.email = 'comercial@cade.ar' AND r.nombre = 'COMERCIAL';
INSERT INTO usuario_rol (usuario_id, rol_id) SELECT u.id, r.id FROM usuario u, rol r WHERE u.email = 'consulta@cade.ar'  AND r.nombre = 'CONSULTA';
