-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 07-12-2026 a las 21:03:46
-- Versión del servidor: 10.4.32-MariaDB
-- Versión de PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de datos: `servitech_taller`
--

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `cliente`
--

CREATE TABLE `cliente` (
  `id_cliente` int(11) NOT NULL,
  `nombre_completo` varchar(150) NOT NULL,
  `telefono` varchar(20) NOT NULL,
  `correo` varchar(100) DEFAULT NULL,
  `fecha_registro` date NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `cliente`
--

INSERT INTO `cliente` (`id_cliente`, `nombre_completo`, `telefono`, `correo`, `fecha_registro`) VALUES
(1, 'Maria Lopez Garcia', '3311223344', 'maria.lopez@mail.com', '2026-10-02'),
(2, 'Jorge Perez Nava', '3322445566', 'jorge.perez@mail.com', '2026-10-15'),
(3, 'Ana Gomez Ruiz', '3366778899', 'ana.gomez@mail.com', '2026-11-01'),
(4, 'Luis Medina Soto', '3344889900', 'luis.medina@mail.com', '2026-11-10'),
(5, 'Sofia Reyes Campos', '3355112233', 'sofia.reyes@mail.com', '2026-11-20'),
(6, 'Fabian Diaz', '3311544960', 'micorreoalv@gmail.com', '2026-12-06'),
(7, 'Brandon Lopez', '3312544852', 'correobrandon@gmail.com', '2026-12-07');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `detalle_orden`
--

CREATE TABLE `detalle_orden` (
  `id_detalle` int(11) NOT NULL,
  `id_orden` int(11) NOT NULL,
  `id_refaccion` int(11) NOT NULL,
  `cantidad` int(11) NOT NULL DEFAULT 1,
  `precio_subtotal` decimal(10,2) NOT NULL DEFAULT 0.00,
  `mano_de_obra` decimal(10,2) NOT NULL DEFAULT 0.00,
  `observaciones` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `detalle_orden`
--

INSERT INTO `detalle_orden` (`id_detalle`, `id_orden`, `id_refaccion`, `cantidad`, `precio_subtotal`, `mano_de_obra`, `observaciones`) VALUES
(1, 3, 6, 1, 520.00, 0.00, ''),
(2, 4, 5, 1, 390.00, 0.00, ''),
(3, 4, 3, 1, 180.00, 0.00, ''),
(4, 5, 1, 1, 620.00, 0.00, ''),
(5, 6, 3, 1, 180.00, 0.00, ''),
(6, 7, 3, 1, 180.00, 0.00, ''),
(7, 7, 1, 1, 620.00, 0.00, ''),
(8, 8, 3, 1, 180.00, 0.00, ''),
(9, 9, 3, 1, 180.00, 0.00, '');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `historial_estado_orden`
--

CREATE TABLE `historial_estado_orden` (
  `id_historial` int(11) NOT NULL,
  `id_orden` int(11) NOT NULL,
  `estado` varchar(30) NOT NULL,
  `fecha_cambio` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `historial_estado_orden`
--

INSERT INTO `historial_estado_orden` (`id_historial`, `id_orden`, `estado`, `fecha_cambio`) VALUES
(1, 1, 'Recibido', '2026-11-28 09:15:00'),
(2, 1, 'En diagnostico', '2026-11-28 11:00:00'),
(3, 1, 'Esperando autorizacion', '2026-11-28 15:00:00'),
(4, 1, 'En reparacion', '2026-11-29 09:00:00'),
(5, 3, 'Recibido', '2026-12-05 14:18:50'),
(6, 4, 'Recibido', '2026-12-05 14:19:24'),
(7, 1, 'Listo', '2026-12-05 15:05:20'),
(8, 1, 'Entregado', '2026-12-05 15:06:20'),
(9, 1, 'En reparacion', '2026-12-05 15:06:48'),
(10, 1, 'Entregado', '2026-12-05 15:07:13'),
(11, 3, 'Rechazado', '2026-12-05 15:07:56'),
(12, 4, 'En reparacion', '2026-12-05 15:09:01'),
(13, 4, 'En reparacion', '2026-12-05 15:09:37'),
(14, 4, 'Entregado', '2026-12-05 15:10:07'),
(15, 5, 'Recibido', '2026-12-06 19:09:44'),
(17, 5, 'Entregado', '2026-12-06 19:13:12'),
(18, 6, 'Recibido', '2026-12-06 19:14:41'),
(19, 6, 'En reparacion', '2026-12-06 19:15:47'),
(21, 6, 'Listo', '2026-12-06 19:34:36'),
(22, 6, 'Entregado', '2026-12-06 19:35:11'),
(23, 7, 'Recibido', '2026-12-06 19:36:02'),
(24, 7, 'En reparacion', '2026-12-06 19:40:20'),
(26, 7, 'En diagnostico', '2026-12-06 19:43:52'),
(27, 7, 'Entregado', '2026-12-06 19:44:06'),
(28, 8, 'Recibido', '2026-12-06 20:15:17'),
(30, 8, 'En reparacion', '2026-12-07 13:02:55'),
(31, 8, 'En reparacion', '2026-12-07 13:04:19'),
(35, 8, 'Rechazado', '2026-12-07 13:07:56'),
(36, 2, 'Rechazado', '2026-12-07 13:08:18'),
(37, 9, 'Recibido', '2026-12-07 13:19:02'),
(38, 9, 'En diagnostico', '2026-12-07 13:23:12'),
(39, 9, 'Esperando pieza', '2026-12-07 13:23:41'),
(44, 9, 'En reparacion', '2026-12-07 13:29:53'),
(45, 9, 'Listo', '2026-12-07 13:30:37'),
(46, 9, 'Entregado', '2026-12-07 13:30:53'),
(47, 10, 'Recibido', '2026-12-07 13:46:52'),
(48, 10, 'Esperando autorizacion', '2026-12-07 13:47:42'),
(49, 10, 'En reparacion', '2026-12-07 13:48:48'),
(50, 10, 'Listo', '2026-12-07 13:49:11'),
(51, 10, 'Entregado', '2026-12-07 13:49:50');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `orden_servicio`
--

CREATE TABLE `orden_servicio` (
  `id_orden` int(11) NOT NULL,
  `folio` varchar(20) DEFAULT NULL,
  `id_cliente` int(11) NOT NULL,
  `id_tecnico` int(11) DEFAULT NULL,
  `tipo_equipo` varchar(50) DEFAULT NULL,
  `marca_modelo` varchar(100) DEFAULT NULL,
  `falla_reportada` varchar(255) DEFAULT NULL,
  `condiciones_iniciales` varchar(255) DEFAULT NULL,
  `fecha_ingreso` datetime NOT NULL,
  `estado` varchar(30) NOT NULL DEFAULT 'Recibido',
  `diagnostico_tecnico` text DEFAULT NULL,
  `costo_mano_obra` decimal(10,2) NOT NULL DEFAULT 0.00,
  `costo_total` decimal(10,2) NOT NULL DEFAULT 0.00,
  `metodo_pago` varchar(20) DEFAULT NULL,
  `fecha_entrega` datetime DEFAULT NULL,
  `cuota_revision` double NOT NULL DEFAULT 150
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `orden_servicio`
--

INSERT INTO `orden_servicio` (`id_orden`, `folio`, `id_cliente`, `id_tecnico`, `tipo_equipo`, `marca_modelo`, `falla_reportada`, `condiciones_iniciales`, `fecha_ingreso`, `estado`, `diagnostico_tecnico`, `costo_mano_obra`, `costo_total`, `metodo_pago`, `fecha_entrega`, `cuota_revision`) VALUES
(1, 'OS-0001', 3, 4, 'Smartphone', 'Samsung A34', 'No carga la bateria', 'Con cargador', '2026-11-28 09:15:00', 'Entregado', '', 350.00, 350.00, 'Tarjeta', '2026-12-05 15:07:13', 150),
(2, 'OS-0002', 5, 1, 'Impresora', 'HP Deskjet', 'No imprime, atasco de papel', 'Sin accesorios', '2026-12-01 10:40:00', 'Rechazado', NULL, 350.00, 150.00, NULL, '2026-12-07 13:08:18', 150),
(3, 'OS-0003', 2, NULL, 'Computadora de escritorio', 'Lenovo', 'no jala', 'Con cargador; Pantalla rayada; ', '2026-12-05 14:18:50', 'Rechazado', NULL, 0.00, 150.00, NULL, '2026-12-05 15:07:56', 150),
(4, 'OS-0004', 2, 4, 'Computadora de escritorio', 'Lenovo', 'no jala', 'Con cargador; Pantalla rayada; ', '2026-12-05 14:19:24', 'Entregado', 'PIDE COSAS', 100.00, 670.00, 'Efectivo', '2026-12-05 15:10:07', 150),
(5, 'OS-0005', 4, 4, 'Tablet', 'No me la se (N/S: 1111111)', 'es una mierda', 'Con cargador; Pantalla rayada; Sin bateria; ', '2026-12-06 19:09:44', 'Entregado', 'no funciona la tablet de mierda', 5000.00, 5620.00, 'Transferencia', '2026-12-06 19:13:12', 150),
(6, 'OS-0006', 3, 4, 'Otro', 'si me lo se (N/S: 0001)', 'es una mierda muy buena', 'Con cargador; ', '2026-12-06 19:14:41', 'Entregado', 'ya jala', 1000.00, 1180.00, 'Tarjeta', '2026-12-06 19:35:11', 150),
(7, 'OS-0007', 5, 4, 'Smartphone', 'apple (N/S: 1212)', 'pantalla rayada', 'Pantalla rayada; ', '2026-12-06 19:36:02', 'Entregado', 'pantalla rayada y puerto no jala pero ahora si jalara', 180.00, 980.00, 'Tarjeta', '2026-12-06 19:44:06', 150),
(8, 'OS-0008', 6, 4, 'Impresora', 'hp (hijodeputa) (N/S: 67)', 'no imprime byn', '', '2026-12-06 20:15:17', 'Rechazado', 'no imprimia pero ya lo hara', 200.00, 200.00, NULL, '2026-12-07 13:07:56', 200),
(9, 'OS-0009', 7, 4, 'Tablet', 'Apple chip a16 (N/S: 13570001)', 'no carga por mas que muevo el cable tipo c', 'Con cargador; ', '2026-12-07 13:19:02', 'Entregado', 'falla el conector tipo c, hay que cambiarlo', 100.00, 280.00, 'Efectivo', '2026-12-07 13:30:53', 300),
(10, 'OS-0010', 1, 4, 'Computadora de escritorio', 'Armada por ella', 'no enciende la computadora', '', '2026-12-07 13:46:52', 'Entregado', 'el cable de la fuente de poder no funciona', 100.00, 100.00, 'Transferencia', '2026-12-07 13:49:50', 100);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `refaccion`
--

CREATE TABLE `refaccion` (
  `id_refaccion` int(11) NOT NULL,
  `codigo` varchar(20) DEFAULT NULL,
  `nombre` varchar(100) NOT NULL,
  `precio_venta` decimal(10,2) NOT NULL DEFAULT 0.00,
  `stock_actual` int(11) NOT NULL DEFAULT 0,
  `stock_minimo` int(11) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `refaccion`
--

INSERT INTO `refaccion` (`id_refaccion`, `codigo`, `nombre`, `precio_venta`, `stock_actual`, `stock_minimo`) VALUES
(1, 'R-001', 'Pantalla LCD 6.1\"', 620.00, 5, 1),
(2, 'R-002', 'Bateria generica tipo C', 280.00, 10, 4),
(3, 'R-003', 'Flex de carga USB-C', 180.00, 1, 3),
(4, 'R-004', 'Fuente de poder ATX', 450.00, 12, 4),
(5, 'R-005', 'Teclado laptop HP', 390.00, 6, 3),
(6, 'R-006', 'Disco SSD 240GB', 520.00, 8, 3);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `tecnico`
--

CREATE TABLE `tecnico` (
  `id_tecnico` int(11) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `especialidad` varchar(100) DEFAULT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `usuario_app` varchar(50) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `tecnico`
--

INSERT INTO `tecnico` (`id_tecnico`, `nombre`, `especialidad`, `telefono`, `usuario_app`) VALUES
(1, 'Luis Hernandez', 'Computadoras', '3312345678', 'tecnico1'),
(2, 'Carlos Ruiz', 'Telefonia movil', '3398765432', 'tecnico2'),
(4, 'Fabian Diaz', 'Tecnico en Desarollo de Software', '3311544960', 'Fanite');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `usuario`
--

CREATE TABLE `usuario` (
  `id_usuario` int(11) NOT NULL,
  `nombre_usuario` varchar(50) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `rol` enum('RECEPCIONISTA','TECNICO') NOT NULL,
  `nombre_mostrar` varchar(100) NOT NULL,
  `id_tecnico` int(11) DEFAULT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Volcado de datos para la tabla `usuario`
--

INSERT INTO `usuario` (`id_usuario`, `nombre_usuario`, `password_hash`, `rol`, `nombre_mostrar`, `id_tecnico`, `activo`) VALUES
(1, 'recepcion1', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'RECEPCIONISTA', 'Ana Torres', NULL, 1),
(2, 'tecnico1', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'TECNICO', 'Luis Hernandez', 1, 1),
(3, 'tecnico2', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'TECNICO', 'Carlos Ruiz', 2, 1),
(5, 'fanite', 'b33117c6d78484a2e9759e9692bb0ea9b5cc979864da1a5ad26931aa25859a6f', 'TECNICO', 'Fabian Diaz', 4, 1);

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `cliente`
--
ALTER TABLE `cliente`
  ADD PRIMARY KEY (`id_cliente`);

--
-- Indices de la tabla `detalle_orden`
--
ALTER TABLE `detalle_orden`
  ADD PRIMARY KEY (`id_detalle`),
  ADD KEY `fk_detalle_orden` (`id_orden`),
  ADD KEY `fk_detalle_refaccion` (`id_refaccion`);

--
-- Indices de la tabla `historial_estado_orden`
--
ALTER TABLE `historial_estado_orden`
  ADD PRIMARY KEY (`id_historial`),
  ADD KEY `fk_historial_orden` (`id_orden`);

--
-- Indices de la tabla `orden_servicio`
--
ALTER TABLE `orden_servicio`
  ADD PRIMARY KEY (`id_orden`),
  ADD UNIQUE KEY `folio` (`folio`),
  ADD KEY `fk_orden_cliente` (`id_cliente`),
  ADD KEY `fk_orden_tecnico` (`id_tecnico`);

--
-- Indices de la tabla `refaccion`
--
ALTER TABLE `refaccion`
  ADD PRIMARY KEY (`id_refaccion`),
  ADD UNIQUE KEY `codigo` (`codigo`);

--
-- Indices de la tabla `tecnico`
--
ALTER TABLE `tecnico`
  ADD PRIMARY KEY (`id_tecnico`),
  ADD UNIQUE KEY `usuario_app` (`usuario_app`);

--
-- Indices de la tabla `usuario`
--
ALTER TABLE `usuario`
  ADD PRIMARY KEY (`id_usuario`),
  ADD UNIQUE KEY `nombre_usuario` (`nombre_usuario`),
  ADD KEY `fk_usuario_tecnico` (`id_tecnico`);

--
-- AUTO_INCREMENT de las tablas volcadas
--

--
-- AUTO_INCREMENT de la tabla `cliente`
--
ALTER TABLE `cliente`
  MODIFY `id_cliente` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=8;

--
-- AUTO_INCREMENT de la tabla `detalle_orden`
--
ALTER TABLE `detalle_orden`
  MODIFY `id_detalle` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=10;

--
-- AUTO_INCREMENT de la tabla `historial_estado_orden`
--
ALTER TABLE `historial_estado_orden`
  MODIFY `id_historial` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=52;

--
-- AUTO_INCREMENT de la tabla `orden_servicio`
--
ALTER TABLE `orden_servicio`
  MODIFY `id_orden` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11;

--
-- AUTO_INCREMENT de la tabla `refaccion`
--
ALTER TABLE `refaccion`
  MODIFY `id_refaccion` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT de la tabla `tecnico`
--
ALTER TABLE `tecnico`
  MODIFY `id_tecnico` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT de la tabla `usuario`
--
ALTER TABLE `usuario`
  MODIFY `id_usuario` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `detalle_orden`
--
ALTER TABLE `detalle_orden`
  ADD CONSTRAINT `fk_detalle_orden` FOREIGN KEY (`id_orden`) REFERENCES `orden_servicio` (`id_orden`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_detalle_refaccion` FOREIGN KEY (`id_refaccion`) REFERENCES `refaccion` (`id_refaccion`);

--
-- Filtros para la tabla `historial_estado_orden`
--
ALTER TABLE `historial_estado_orden`
  ADD CONSTRAINT `fk_historial_orden` FOREIGN KEY (`id_orden`) REFERENCES `orden_servicio` (`id_orden`) ON DELETE CASCADE;

--
-- Filtros para la tabla `orden_servicio`
--
ALTER TABLE `orden_servicio`
  ADD CONSTRAINT `fk_orden_cliente` FOREIGN KEY (`id_cliente`) REFERENCES `cliente` (`id_cliente`),
  ADD CONSTRAINT `fk_orden_tecnico` FOREIGN KEY (`id_tecnico`) REFERENCES `tecnico` (`id_tecnico`);

--
-- Filtros para la tabla `usuario`
--
ALTER TABLE `usuario`
  ADD CONSTRAINT `fk_usuario_tecnico` FOREIGN KEY (`id_tecnico`) REFERENCES `tecnico` (`id_tecnico`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
