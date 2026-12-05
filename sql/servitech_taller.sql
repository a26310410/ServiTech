-- =====================================================================
-- ServiTech Taller - Script de base de datos MySQL
-- Proyecto final - Programacion Orientada a Eventos
-- Equipo 4: Fabian Jared Diaz Solano / Brandon Adair Lopez Lopez
-- =====================================================================

DROP DATABASE IF EXISTS servitech_taller;
CREATE DATABASE servitech_taller CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE servitech_taller;

-- ---------------------------------------------------------------------
-- Tabla: cliente
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
    id_cliente      INT AUTO_INCREMENT PRIMARY KEY,
    nombre_completo VARCHAR(150) NOT NULL,
    telefono        VARCHAR(20)  NOT NULL,
    correo          VARCHAR(100),
    fecha_registro  DATE NOT NULL
);

-- ---------------------------------------------------------------------
-- Tabla: tecnico
-- ---------------------------------------------------------------------
CREATE TABLE tecnico (
    id_tecnico   INT AUTO_INCREMENT PRIMARY KEY,
    nombre       VARCHAR(100) NOT NULL,
    especialidad VARCHAR(100),
    telefono     VARCHAR(20),
    usuario_app  VARCHAR(50) UNIQUE
);

-- ---------------------------------------------------------------------
-- Tabla: usuario (login del sistema; perfil Recepcionista o Tecnico)
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id_usuario      INT AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario  VARCHAR(50) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    rol             ENUM('RECEPCIONISTA', 'TECNICO') NOT NULL,
    nombre_mostrar  VARCHAR(100) NOT NULL,
    id_tecnico      INT NULL,
    activo          TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT fk_usuario_tecnico FOREIGN KEY (id_tecnico) REFERENCES tecnico(id_tecnico)
);

-- ---------------------------------------------------------------------
-- Tabla: refaccion
-- ---------------------------------------------------------------------
CREATE TABLE refaccion (
    id_refaccion  INT AUTO_INCREMENT PRIMARY KEY,
    codigo        VARCHAR(20) UNIQUE,
    nombre        VARCHAR(100) NOT NULL,
    precio_venta  DECIMAL(10,2) NOT NULL DEFAULT 0,
    stock_actual  INT NOT NULL DEFAULT 0,
    stock_minimo  INT NOT NULL DEFAULT 1
);

-- ---------------------------------------------------------------------
-- Tabla: orden_servicio
-- ---------------------------------------------------------------------
CREATE TABLE orden_servicio (
    id_orden            INT AUTO_INCREMENT PRIMARY KEY,
    folio               VARCHAR(20) UNIQUE,
    id_cliente          INT NOT NULL,
    id_tecnico          INT NULL,
    tipo_equipo         VARCHAR(50),
    marca_modelo        VARCHAR(100),
    falla_reportada     VARCHAR(255),
    condiciones_iniciales VARCHAR(255),
    fecha_ingreso       DATETIME NOT NULL,
    estado              VARCHAR(30) NOT NULL DEFAULT 'Recibido',
    diagnostico_tecnico TEXT,
    costo_mano_obra     DECIMAL(10,2) NOT NULL DEFAULT 0,
    costo_total         DECIMAL(10,2) NOT NULL DEFAULT 0,
    metodo_pago         VARCHAR(20),
    fecha_entrega       DATETIME NULL,
    CONSTRAINT fk_orden_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente),
    CONSTRAINT fk_orden_tecnico FOREIGN KEY (id_tecnico) REFERENCES tecnico(id_tecnico)
);

-- ---------------------------------------------------------------------
-- Tabla: detalle_orden (refacciones usadas en cada orden)
-- ---------------------------------------------------------------------
CREATE TABLE detalle_orden (
    id_detalle       INT AUTO_INCREMENT PRIMARY KEY,
    id_orden         INT NOT NULL,
    id_refaccion     INT NOT NULL,
    cantidad         INT NOT NULL DEFAULT 1,
    precio_subtotal  DECIMAL(10,2) NOT NULL DEFAULT 0,
    mano_de_obra     DECIMAL(10,2) NOT NULL DEFAULT 0,
    observaciones    VARCHAR(255),
    CONSTRAINT fk_detalle_orden FOREIGN KEY (id_orden) REFERENCES orden_servicio(id_orden) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_refaccion FOREIGN KEY (id_refaccion) REFERENCES refaccion(id_refaccion)
);

-- ---------------------------------------------------------------------
-- Tabla: historial_estado_orden (bitacora para reconstruir la Pila)
-- ---------------------------------------------------------------------
CREATE TABLE historial_estado_orden (
    id_historial  INT AUTO_INCREMENT PRIMARY KEY,
    id_orden      INT NOT NULL,
    estado        VARCHAR(30) NOT NULL,
    fecha_cambio  DATETIME NOT NULL,
    CONSTRAINT fk_historial_orden FOREIGN KEY (id_orden) REFERENCES orden_servicio(id_orden) ON DELETE CASCADE
);

-- =====================================================================
-- Datos de ejemplo para poder probar la aplicacion de inmediato
-- =====================================================================

INSERT INTO tecnico (nombre, especialidad, telefono, usuario_app) VALUES
('Luis Hernandez', 'Computadoras', '3312345678', 'tecnico1'),
('Carlos Ruiz', 'Telefonia movil', '3398765432', 'tecnico2');

-- Usuarios de acceso. Password en texto plano antes de cifrar: "1234"
-- Hash SHA-256 de "1234": 03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4
INSERT INTO usuario (nombre_usuario, password_hash, rol, nombre_mostrar, id_tecnico) VALUES
('recepcion1', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'RECEPCIONISTA', 'Ana Torres', NULL),
('tecnico1',   '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'TECNICO', 'Luis Hernandez', 1),
('tecnico2',   '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'TECNICO', 'Carlos Ruiz', 2);

INSERT INTO cliente (nombre_completo, telefono, correo, fecha_registro) VALUES
('Maria Lopez Garcia', '3311223344', 'maria.lopez@mail.com', '2026-10-02'),
('Jorge Perez Nava', '3322445566', 'jorge.perez@mail.com', '2026-10-15'),
('Ana Gomez Ruiz', '3366778899', 'ana.gomez@mail.com', '2026-11-01'),
('Luis Medina Soto', '3344889900', 'luis.medina@mail.com', '2026-11-10'),
('Sofia Reyes Campos', '3355112233', 'sofia.reyes@mail.com', '2026-11-20');

INSERT INTO refaccion (codigo, nombre, precio_venta, stock_actual, stock_minimo) VALUES
('R-001', 'Pantalla LCD 6.1"', 620.00, 2, 5),
('R-002', 'Bateria generica tipo C', 280.00, 0, 4),
('R-003', 'Flex de carga USB-C', 180.00, 1, 3),
('R-004', 'Fuente de poder ATX', 450.00, 12, 4),
('R-005', 'Teclado laptop HP', 390.00, 7, 3),
('R-006', 'Disco SSD 240GB', 520.00, 9, 3);

INSERT INTO orden_servicio (folio, id_cliente, id_tecnico, tipo_equipo, marca_modelo, falla_reportada, condiciones_iniciales, fecha_ingreso, estado, costo_mano_obra, costo_total) VALUES
('OS-0001', 3, 2, 'Smartphone', 'Samsung A34', 'No carga la bateria', 'Con cargador', '2026-11-28 09:15:00', 'En reparacion', 350.00, 810.00),
('OS-0002', 5, 1, 'Impresora', 'HP Deskjet', 'No imprime, atasco de papel', 'Sin accesorios', '2026-12-01 10:40:00', 'Listo', 350.00, 810.00);

UPDATE orden_servicio SET id_orden = 1 WHERE folio = 'OS-0001';

INSERT INTO historial_estado_orden (id_orden, estado, fecha_cambio) VALUES
(1, 'Recibido', '2026-11-28 09:15:00'),
(1, 'En diagnostico', '2026-11-28 11:00:00'),
(1, 'Esperando autorizacion', '2026-11-28 15:00:00'),
(1, 'En reparacion', '2026-11-29 09:00:00');
