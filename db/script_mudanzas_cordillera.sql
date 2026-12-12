-- =====================================================================
--  Mudanzas y Fletes Cordillera - Script de base de datos (MySQL 8)
--  DSY1102 Programación Orientada a Objetos - Evaluación Final Transversal
--
--  Modelo normalizado (3FN). La herencia Servicio -> Mudanza / Flete
--  se representa como "tabla por subclase": la tabla servicio guarda los
--  datos comunes y mudanza / flete guardan los propios, unidas por el código.
--  El costo NO se guarda: es un dato derivado que calcula la aplicación.
-- =====================================================================

SET NAMES utf8mb4;  -- asegura que tildes y ñ se guarden bien

DROP DATABASE IF EXISTS mudanzas_cordillera;
CREATE DATABASE mudanzas_cordillera
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_spanish_ci;

USE mudanzas_cordillera;

-- ---------------------------------------------------------------------
-- Catálogo de estados del servicio (C6), en orden
-- ---------------------------------------------------------------------
CREATE TABLE estado_servicio (
    id_estado   TINYINT UNSIGNED NOT NULL,
    nombre      VARCHAR(20)      NOT NULL,
    CONSTRAINT pk_estado_servicio PRIMARY KEY (id_estado),
    CONSTRAINT uq_estado_nombre UNIQUE (nombre)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Catálogo de tipos de carga de un flete
-- ---------------------------------------------------------------------
CREATE TABLE tipo_carga (
    id_tipo_carga TINYINT UNSIGNED NOT NULL,
    nombre        VARCHAR(20)      NOT NULL,
    CONSTRAINT pk_tipo_carga PRIMARY KEY (id_tipo_carga),
    CONSTRAINT uq_tipo_carga_nombre UNIQUE (nombre)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Cliente (C4): RUT sin puntos y con guion, no se repite
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
    rut             VARCHAR(10)  NOT NULL,
    nombre_completo VARCHAR(100) NOT NULL,
    telefono        CHAR(9)      NOT NULL,
    CONSTRAINT pk_cliente PRIMARY KEY (rut),
    CONSTRAINT chk_cliente_telefono CHECK (telefono REGEXP '^9[0-9]{8}$')
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Servicio (C1): datos comunes. Un cliente tiene muchos servicios (1:N)
-- ---------------------------------------------------------------------
CREATE TABLE servicio (
    codigo       CHAR(8)           NOT NULL,
    rut_cliente  VARCHAR(10)       NOT NULL,
    distancia_km SMALLINT UNSIGNED NOT NULL,
    id_estado    TINYINT UNSIGNED  NOT NULL DEFAULT 1,
    CONSTRAINT pk_servicio PRIMARY KEY (codigo),
    CONSTRAINT fk_servicio_cliente FOREIGN KEY (rut_cliente)
        REFERENCES cliente (rut) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_servicio_estado FOREIGN KEY (id_estado)
        REFERENCES estado_servicio (id_estado),
    CONSTRAINT chk_servicio_codigo CHECK (codigo REGEXP '^(MUD|FLE)-[0-9]{4}$'),
    CONSTRAINT chk_servicio_distancia CHECK (distancia_km BETWEEN 1 AND 500)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Mudanza: subtipo de servicio (relación 1:1 con servicio)
-- ---------------------------------------------------------------------
CREATE TABLE mudanza (
    codigo             CHAR(8)          NOT NULL,
    cantidad_ambientes TINYINT UNSIGNED NOT NULL,
    incluye_embalaje   BOOLEAN          NOT NULL DEFAULT FALSE,
    con_seguro         BOOLEAN          NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_mudanza PRIMARY KEY (codigo),
    CONSTRAINT fk_mudanza_servicio FOREIGN KEY (codigo)
        REFERENCES servicio (codigo) ON DELETE CASCADE,
    CONSTRAINT chk_mudanza_prefijo CHECK (codigo LIKE 'MUD-%'),
    CONSTRAINT chk_mudanza_ambientes CHECK (cantidad_ambientes BETWEEN 1 AND 6)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Flete: subtipo de servicio (relación 1:1 con servicio)
-- ---------------------------------------------------------------------
CREATE TABLE flete (
    codigo        CHAR(8)           NOT NULL,
    peso_kg       SMALLINT UNSIGNED NOT NULL,
    id_tipo_carga TINYINT UNSIGNED  NOT NULL,
    con_seguro    BOOLEAN           NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_flete PRIMARY KEY (codigo),
    CONSTRAINT fk_flete_servicio FOREIGN KEY (codigo)
        REFERENCES servicio (codigo) ON DELETE CASCADE,
    CONSTRAINT fk_flete_tipo_carga FOREIGN KEY (id_tipo_carga)
        REFERENCES tipo_carga (id_tipo_carga),
    CONSTRAINT chk_flete_prefijo CHECK (codigo LIKE 'FLE-%'),
    CONSTRAINT chk_flete_peso CHECK (peso_kg BETWEEN 1 AND 3000)
) ENGINE = InnoDB;

-- =====================================================================
-- Datos de catálogo (los id coinciden con los enum de Java)
-- =====================================================================
INSERT INTO estado_servicio (id_estado, nombre) VALUES
    (1, 'Solicitado'),
    (2, 'Programado'),
    (3, 'En ruta'),
    (4, 'Completado');

INSERT INTO tipo_carga (id_tipo_carga, nombre) VALUES
    (1, 'General'),
    (2, 'Frágil'),
    (3, 'Refrigerada');

-- =====================================================================
-- Datos de prueba (respetan R2: máx. 3 por cliente; R3: máx. 5 mudanzas
-- y 10 fletes no completados)
-- =====================================================================
INSERT INTO cliente (rut, nombre_completo, telefono) VALUES
    ('12345678-9', 'Camila Rojas Fuentes',   '912345678'),
    ('15678432-1', 'Matías González Soto',   '987654321'),
    ('18234567-K', 'Valentina Muñoz Díaz',   '956781234'),
    ('9876543-2',  'Jorge Pérez Contreras',  '934567812'),
    ('20111222-3', 'Fernanda Castillo Vera', '998877665');

INSERT INTO servicio (codigo, rut_cliente, distancia_km, id_estado) VALUES
    ('MUD-0001', '12345678-9', 20, 1),  -- ejemplo de la ficha: $148.000
    ('MUD-0002', '15678432-1', 45, 2),
    ('MUD-0003', '18234567-K', 12, 4),
    ('FLE-0001', '12345678-9', 15, 2),  -- ejemplo de la ficha: $64.600
    ('FLE-0002', '9876543-2',  80, 3),
    ('FLE-0003', '20111222-3', 150, 1),
    ('FLE-0004', '15678432-1', 30, 4);

INSERT INTO mudanza (codigo, cantidad_ambientes, incluye_embalaje, con_seguro) VALUES
    ('MUD-0001', 3, TRUE,  FALSE),
    ('MUD-0002', 5, FALSE, TRUE),
    ('MUD-0003', 2, TRUE,  TRUE);

INSERT INTO flete (codigo, peso_kg, id_tipo_carga, con_seguro) VALUES
    ('FLE-0001', 800,  2, TRUE),
    ('FLE-0002', 1500, 1, FALSE),
    ('FLE-0003', 400,  3, TRUE),
    ('FLE-0004', 2500, 1, FALSE);

-- =====================================================================
-- Consultas de verificación (opcionales)
-- =====================================================================
-- Servicios con su cliente, estado y detalle:
-- SELECT s.codigo, c.nombre_completo, s.distancia_km, e.nombre AS estado,
--        m.cantidad_ambientes, m.incluye_embalaje, f.peso_kg, t.nombre AS carga
-- FROM servicio s
-- JOIN cliente c ON c.rut = s.rut_cliente
-- JOIN estado_servicio e ON e.id_estado = s.id_estado
-- LEFT JOIN mudanza m ON m.codigo = s.codigo
-- LEFT JOIN flete f ON f.codigo = s.codigo
-- LEFT JOIN tipo_carga t ON t.id_tipo_carga = f.id_tipo_carga;
--
-- Cantidad de servicios por cliente (regla R2):
-- SELECT rut_cliente, COUNT(*) FROM servicio GROUP BY rut_cliente;
