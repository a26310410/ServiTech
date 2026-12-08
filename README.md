# ServiTech Taller

Proyecto final — Programación Orientada a Eventos (1Le)
Equipo 4: **Diaz Solano Fabian Jared** (26310410) y **Lopez Lopez Brandon Adair** (26310417)
Maestro: Luis Manuel López Hernández

Aplicación de escritorio en Java (Swing + MySQL) para automatizar la
recepción, el diagnóstico y el control de inventario de un taller de
reparación de electrónica, dando continuidad a la Propuesta de proyecto y
al Diseño de proyecto entregados en parciales anteriores.

---

## 1. Requisitos

- JDK 17 o superior
- NetBeans 12+ (con soporte de proyectos Maven, incluido por defecto)
- MySQL 8.x (o MariaDB) corriendo en local
- Conexión a internet la primera vez que se abra el proyecto en NetBeans,
  para que Maven descargue la dependencia `mysql-connector-j`

## 2. Configurar la base de datos

Al consultar por primera vez una base creada con una versión anterior, la
aplicación agrega la columna `cuota_revision` a `orden_servicio` sin borrar
registros. Las órdenes existentes conservan una cuota inicial de 150.00; el
usuario de MySQL necesita permiso `ALTER` para esa actualización inicial.

1. Abre tu cliente de MySQL (Workbench, phpMyAdmin, consola, etc.)
2. Ejecuta completo el script `sql/servitech_taller.sql`. Esto crea la base
   `servitech_taller`, sus 7 tablas y datos de ejemplo (clientes, técnicos,
   refacciones y 2 órdenes de muestra).
3. Abre `src/main/java/com/servitech/datos/ConexionBD.java` y edita estas
   tres líneas con los datos de **tu** servidor MySQL local:

   ```java
   private static final String URL = "jdbc:mysql://localhost:3306/servitech_taller?...";
   private static final String USUARIO = "root";
   private static final String PASSWORD = ""; // <-- tu password real
   ```

### Usuarios de prueba (ya incluidos en el script)

| Usuario      | Contraseña | Perfil         |
|--------------|-----------|----------------|
| recepcion1   | 1234      | Recepcionista  |
| tecnico1     | 1234      | Técnico        |
| tecnico2     | 1234      | Técnico        |

## 3. Abrir el proyecto en NetBeans

1. `File > Open Project...` y selecciona la carpeta `ServiTechTaller`
   (NetBeans la reconoce automáticamente como proyecto Maven por el
   `pom.xml`).
2. Espera a que NetBeans descargue la dependencia de MySQL (ícono de
   progreso abajo a la derecha).
3. Click derecho sobre el proyecto → **Run** (o F6). La clase principal es
   `com.servitech.App`.

Si prefieres la línea de comandos: `mvn clean compile exec:java`

## 4. Estructura del proyecto (arquitectura MVC)

```
com.servitech
 ├─ modelo        Cliente, Tecnico, OrdenServicio, DetalleOrden, Refaccion,
 │                 Usuario, HistorialEstado  (clases del diagrama de clases)
 ├─ datos         ConexionBD + DAOs (acceso a MySQL con JDBC)
 ├─ controlador   Valida datos y conecta las vistas con el modelo/DAO
 ├─ util          ColaEquiposPendientes, PilaHistorialEstados, Seguridad,
 │                 Formato, IconUtil  (estructuras de datos y utilerías)
 └─ vista         LoginFrame, MainFrame (JDesktopPane + JMenuBar) y los
                   JInternalFrame de cada pantalla
```

## 5. Las dos estructuras de datos pedidas

1. **Cola (FIFO)** — `util/ColaEquiposPendientes.java`
   Se usa en la pantalla **Diagnóstico y reparación** (vista Técnico). Los
   equipos pendientes se cargan desde la base de datos ordenados por fecha
   de ingreso y se meten a la cola; el botón **"Atender siguiente de la
   cola"** hace `poll()` para atender siempre al equipo que lleva más
   tiempo esperando (RQF13).

2. **Pila (LIFO)** — `util/PilaHistorialEstados.java`
   Se usa en la pantalla **Consultar orden por folio**. Cada cambio de
   estado de una orden se apila; la lista mostrada en pantalla es la pila
   recorrida de arriba hacia abajo (el estado más reciente queda hasta
   arriba), y el botón **"Deshacer último cambio de estado"** hace `pop()`
   para revertir la orden al estado anterior.

## 6. Mapa de pantallas → requerimientos

| Pantalla (JInternalFrame)      | Requerimientos que cubre |
|---------------------------------|---------------------------|
| LoginFrame                      | RQF04, RQNF03 |
| DashboardInternalFrame           | Tablero de control (criterio de evaluación) |
| ClientesInternalFrame            | RQF01, RQF02, RQF03 |
| NuevaOrdenInternalFrame           | RQF05, RQF06, RQF07 |
| ConsultaOrdenInternalFrame        | RQF08, RQF09, RQF10 |
| DiagnosticoInternalFrame          | RQF13, RQF14, RQF15, RQF16, RQF17 |
| RefaccionesInternalFrame          | RQF18, RQF19, RQF20, RQF21 |
| CobroInternalFrame                | RQF11, RQF12 |

## 7. Notas para la exposición

- El modelo de clases (`Cliente`, `Tecnico`, `OrdenServicio`, `DetalleOrden`,
  `Refaccion`) corresponde exactamente al diagrama de clases de la
  propuesta; `Usuario` e `HistorialEstado` se agregaron para cubrir el
  login y el historial de estados, que no estaban en el diagrama mínimo de
  5 clases pero sí se piden en el proyecto final.
- Los íconos de la interfaz y el ícono de la aplicación se generaron con la
  paleta de colores del documento de Diseño de proyecto (azul marino,
  azul medio, celeste, verde menta, ámbar, rojo suave).
- La pantalla de Inventario usa un cursor personalizado (forma de llave)
  al pasar el mouse sobre la tabla de refacciones.
- Todo el código fue compilado y probado de punta a punta (login real,
  alta de cliente, creación de orden, asociación de refacción con descuento
  de stock, diagnóstico, autorización, cobro y entrega, e historial de
  estados con deshacer) contra una base de datos MySQL real antes de la
  entrega.

## 8. Pendiente / sugerencias para pulir antes de la exposición

- Agregar validaciones adicionales de formato (correo, teléfono) si el
  profesor lo pide.
- Si lo deseas, se puede agregar un formulario de alta de Técnicos (hoy
  los técnicos solo se dan de alta por script SQL).
- Revisar el tamaño de columnas de las tablas en pantallas grandes.
