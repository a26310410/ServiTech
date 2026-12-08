package com.servitech;

import com.servitech.controlador.ClienteController;
import com.servitech.controlador.LoginController;
import com.servitech.controlador.OrdenController;
import com.servitech.controlador.RefaccionController;
import com.servitech.datos.ClienteDAO;
import com.servitech.datos.ConexionBD;
import com.servitech.datos.DetalleOrdenDAO;
import com.servitech.datos.HistorialEstadoDAO;
import com.servitech.datos.TecnicoDAO;
import com.servitech.modelo.Cliente;
import com.servitech.modelo.DetalleOrden;
import com.servitech.modelo.OrdenServicio;
import com.servitech.modelo.Refaccion;
import com.servitech.modelo.Tecnico;
import com.servitech.modelo.Usuario;
import com.servitech.util.PilaHistorialEstados;
import com.servitech.vista.MainFrame;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.SwingUtilities;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "servitech.pruebas.mysql", matches = "true")
class BaseDatosIntegracionTest {
    private static String esquema;
    private static String urlAnterior;
    private static Connection administrador;

    @BeforeAll
    static void crearBaseAislada() throws Exception {
        SwingUtilities.invokeAndWait(App::configurarInterfaz);
        urlAnterior = System.getProperty("servitech.db.url");
        administrador = ConexionBD.obtenerConexion();
        String urlOriginal = administrador.getMetaData().getURL();
        esquema = "servitech_test_" + UUID.randomUUID().toString().replace("-", "");
        try (Statement sentencia = administrador.createStatement()) {
            sentencia.execute("CREATE DATABASE `" + esquema + "` CHARACTER SET utf8mb4");
            sentencia.execute("USE `" + esquema + "`");
            String sql = Files.readString(Path.of("sql", "servitech_taller.sql"));
            StringBuilder instruccion = new StringBuilder();
            for (String linea : sql.split("\\R")) {
                if (linea.stripLeading().startsWith("--")) continue;
                instruccion.append(linea).append('\n');
                if (linea.stripTrailing().endsWith(";")) {
                    String consulta = instruccion.toString().trim();
                    if (!consulta.isEmpty()) sentencia.execute(consulta);
                    instruccion.setLength(0);
                }
            }
        }
        System.setProperty("servitech.db.url", urlOriginal.replace("/servitech_taller?", "/" + esquema + "?"));
        try (Connection prueba = ConexionBD.obtenerConexion()) {
            if (!prueba.getCatalog().equals(esquema)) {
                throw new IllegalStateException("La conexion no apunta a la base temporal");
            }
        }
    }

    @AfterAll
    static void eliminarBaseAislada() throws Exception {
        if (urlAnterior == null) System.clearProperty("servitech.db.url");
        else System.setProperty("servitech.db.url", urlAnterior);
        if (administrador != null) {
            try (Statement sentencia = administrador.createStatement()) {
                if (esquema != null && esquema.matches("servitech_test_[0-9a-f]{32}")) {
                    sentencia.execute("DROP DATABASE IF EXISTS `" + esquema + "`");
                }
            } finally {
                administrador.close();
            }
        }
    }

    @Test
    void autenticacionYCrudDeClientes() throws Exception {
        assertNotNull(new LoginController().iniciarSesion("recepcion1", "1234"));
        assertNull(new LoginController().iniciarSesion("recepcion1", "incorrecta"));
        Cliente cliente = new Cliente();
        cliente.setNombreCompleto("Prueba Aislada");
        cliente.setTelefono("3312345678");
        cliente.setCorreo("prueba@ceti.mx");
        ClienteController controlador = new ClienteController();
        controlador.guardar(cliente);
        assertTrue(cliente.getIdCliente() > 0);
        assertEquals(1, controlador.buscar("Prueba Aislada").size());
        cliente.setNombreCompleto("Prueba Modificada");
        controlador.guardar(cliente);
        assertEquals("Prueba Modificada", new ClienteDAO().buscarPorId(cliente.getIdCliente()).getNombreCompleto());
        controlador.eliminar(cliente.getIdCliente());
        assertNull(new ClienteDAO().buscarPorId(cliente.getIdCliente()));
    }

    @Test
    void crudInexistenteYClavesForaneasInformanElResultado() throws Exception {
        ClienteDAO clientes = new ClienteDAO();
        RefaccionController refacciones = new RefaccionController();
        com.servitech.datos.RefaccionDAO refaccionDAO = new com.servitech.datos.RefaccionDAO();
        TecnicoDAO tecnicos = new TecnicoDAO();
        Cliente ausente = new Cliente();
        ausente.setIdCliente(Integer.MAX_VALUE);
        ausente.setNombreCompleto("No existe");
        ausente.setTelefono("3312345678");
        assertThrows(java.sql.SQLException.class, () -> clientes.actualizar(ausente));
        assertThrows(java.sql.SQLException.class, () -> clientes.eliminar(Integer.MAX_VALUE));
        Refaccion refaccionAusente = new Refaccion(Integer.MAX_VALUE, "AUSENTE", "No existe", 1, 1, 0);
        assertThrows(java.sql.SQLException.class, () -> refaccionDAO.actualizar(refaccionAusente));
        assertThrows(java.sql.SQLException.class, () -> refaccionDAO.actualizarStock(Integer.MAX_VALUE, 2));
        assertThrows(java.sql.SQLException.class, () -> refaccionDAO.eliminar(Integer.MAX_VALUE));
        Tecnico tecnicoAusente = new Tecnico(Integer.MAX_VALUE, "No existe", "Prueba", "3312345678", "ausente");
        assertThrows(java.sql.SQLException.class, () -> tecnicos.actualizar(tecnicoAusente));
        assertThrows(java.sql.SQLException.class, () -> tecnicos.eliminar(Integer.MAX_VALUE));

        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(clientes.buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("FK refaccion");
        orden.setFallaReportada("Prueba");
        new OrdenController().crearOrden(orden);
        Refaccion vinculada = new Refaccion(0, "FK-TEST", "Refaccion vinculada", 1, 1, 0);
        refacciones.guardar(vinculada);
        new OrdenController().asociarRefaccion(orden, vinculada, 1, "Prueba FK");
        assertThrows(java.sql.SQLException.class, () -> refaccionDAO.eliminar(vinculada.getIdRefaccion()));
        assertNotNull(refaccionDAO.buscarPorId(vinculada.getIdRefaccion()));
        assertThrows(java.sql.SQLException.class, () -> clientes.eliminar(1));
        assertNotNull(clientes.buscarPorId(1));
    }

    @Test
    void rechazoConservaCuotaHastaElCobro() throws Exception {
        Cliente cliente = new ClienteDAO().buscarPorId(1);
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(cliente);
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba aislada");
        orden.setFallaReportada("No enciende");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        assertNotNull(orden.getFolio());
        controlador.registrarAutorizacion(orden, false, 175.50);
        OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
        assertEquals("Rechazado", guardada.getEstado());
        assertEquals(175.50, guardada.getCostoTotal(), 0.001);
        assertEquals(175.50, guardada.calcularMontoCobro(), 0.001);
        controlador.cobrarYEntregar(guardada, "Efectivo");
        OrdenServicio entregada = controlador.buscarPorFolio(orden.getFolio());
        assertEquals("Entregado", entregada.getEstado());
        assertEquals(175.50, entregada.getCostoTotal(), 0.001);
        assertTrue(new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size() >= 3);
        int cambiosAntes = new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size();
        assertThrows(IllegalStateException.class, () -> controlador.cobrarYEntregar(entregada, "Tarjeta"));
        assertThrows(IllegalStateException.class, () -> controlador.cobrarYEntregar(orden, "Transferencia"));
        assertEquals(cambiosAntes, new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size());
        assertEquals("Efectivo", controlador.buscarPorFolio(orden.getFolio()).getMetodoPago());
    }

    @Test
    void inventarioYAsociacionDeRefacciones() throws Exception {
        RefaccionController inventario = new RefaccionController();
        Refaccion pieza = new Refaccion(0, "TEST-UNICO", "Refaccion aislada", 99.50, 8, 2);
        inventario.guardar(pieza);
        assertTrue(pieza.getIdRefaccion() > 0);
        pieza.setPrecioVenta(125);
        inventario.guardar(pieza);
        Refaccion actual = inventario.listar().stream()
                .filter(r -> r.getIdRefaccion() == pieza.getIdRefaccion()).findFirst().orElseThrow();
        assertEquals(125, actual.getPrecioVenta(), 0.001);

        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba de inventario");
        orden.setFallaReportada("Sin imagen");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        controlador.asociarRefaccion(orden, actual, 3, "Prueba");
        Refaccion restante = inventario.listar().stream()
                .filter(r -> r.getIdRefaccion() == pieza.getIdRefaccion()).findFirst().orElseThrow();
        assertEquals(5, restante.getStockActual());
        assertEquals(1, controlador.listarDetalles(orden.getIdOrden()).size());
        assertThrows(IllegalStateException.class, () -> controlador.asociarRefaccion(orden, restante, 6, ""));
        restante.setPrecioVenta(200);
        inventario.guardar(restante);
        orden.setDetalles(controlador.listarDetalles(orden.getIdOrden()));
        assertEquals(375, orden.calcularCosto(), 0.001,
                "Cambiar el precio de catalogo no debe alterar el costo de una refaccion ya asociada");

        Refaccion copiaDesactualizada = new Refaccion(restante.getIdRefaccion(), restante.getCodigo(),
                restante.getNombre(), restante.getPrecioVenta(), 8, restante.getStockMinimo());
        assertThrows(IllegalStateException.class,
                () -> controlador.asociarRefaccion(orden, copiaDesactualizada, 6, ""),
                "Debe comprobar el stock actual de la base, no solo el de una copia anterior");
        assertEquals(1, controlador.listarDetalles(orden.getIdOrden()).size());
        DetalleOrden invalido = new DetalleOrden(restante.getIdRefaccion(), restante, 1, 0, "");
        invalido.setIdOrden(Integer.MAX_VALUE);
        invalido.calcularSubtotal();
        assertThrows(java.sql.SQLException.class, () -> new DetalleOrdenDAO().insertar(invalido));
        assertEquals(5, inventario.listar().stream().filter(r -> r.getIdRefaccion() == pieza.getIdRefaccion())
                .findFirst().orElseThrow().getStockActual());

        Refaccion temporal = new Refaccion(0, "TEST-BORRAR", "Borrar aislada", 1, 1, 0);
        inventario.guardar(temporal);
        inventario.eliminar(temporal.getIdRefaccion());
        assertTrue(inventario.listar().stream().noneMatch(r -> r.getIdRefaccion() == temporal.getIdRefaccion()));
    }

    @Test
    void dosOrdenesConcurrentesNoPuedenConsumirLaUltimaExistencia() throws Exception {
        RefaccionController inventario = new RefaccionController();
        Refaccion pieza = new Refaccion(0, "STOCK-RACE", "Ultima existencia concurrente", 40, 1, 0);
        inventario.guardar(pieza);
        OrdenController controlador = new OrdenController();
        OrdenServicio[] ordenes = new OrdenServicio[2];
        for (int i = 0; i < ordenes.length; i++) {
            ordenes[i] = new OrdenServicio();
            ordenes[i].setCliente(new ClienteDAO().buscarPorId(1));
            ordenes[i].setTipoEquipo("Laptop");
            ordenes[i].setMarcaModelo("Carrera stock " + i);
            ordenes[i].setFallaReportada("Prueba");
            controlador.crearOrden(ordenes[i]);
        }
        java.util.concurrent.CountDownLatch inicio = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.ExecutorService ejecutores = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            java.util.List<java.util.concurrent.Future<Boolean>> intentos = new java.util.ArrayList<>();
            for (OrdenServicio orden : ordenes) {
                intentos.add(ejecutores.submit(() -> {
                    inicio.await();
                    try {
                        controlador.asociarRefaccion(orden, new com.servitech.datos.RefaccionDAO().buscarPorId(pieza.getIdRefaccion()), 1, "Concurrencia");
                        return true;
                    } catch (IllegalStateException ex) {
                        return false;
                    }
                }));
            }
            inicio.countDown();
            int exitos = 0;
            for (java.util.concurrent.Future<Boolean> intento : intentos) if (intento.get()) exitos++;
            assertEquals(1, exitos);
        } finally {
            ejecutores.shutdownNow();
        }
        assertEquals(0, inventario.listar().stream().filter(r -> r.getIdRefaccion() == pieza.getIdRefaccion()).findFirst().orElseThrow().getStockActual());
        assertEquals(1, controlador.listarDetalles(ordenes[0].getIdOrden()).size()
                + controlador.listarDetalles(ordenes[1].getIdOrden()).size());
    }

    @Test
    void diagnosticoYDeshacerCuandoCambiosCompartenSegundo() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Diagnostico aislado");
        orden.setFallaReportada("No enciende");
        controlador.crearOrden(orden);
        Tecnico tecnico = new TecnicoDAO().buscarPorId(1);
        assertNotNull(tecnico);
        controlador.guardarDiagnostico(tecnico, orden, "Cambio de bateria", 300, "Esperando autorizacion");
        OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
        assertEquals("Cambio de bateria", guardada.getDiagnosticoTecnico());
        assertEquals(300, guardada.getCostoManoObra(), 0.001);
        assertEquals("Esperando autorizacion", guardada.getEstado());
        controlador.registrarAutorizacion(guardada, true, 0);

        try (Connection conexion = ConexionBD.obtenerConexion();
             java.sql.PreparedStatement sentencia = conexion.prepareStatement(
                     "UPDATE historial_estado_orden SET fecha_cambio='2026-01-01 12:00:00' WHERE id_orden=?")) {
            sentencia.setInt(1, orden.getIdOrden());
            sentencia.executeUpdate();
        }
        PilaHistorialEstados pila = new PilaHistorialEstados();
        controlador.cargarHistorial(pila, orden.getIdOrden());
        assertEquals("En reparacion", pila.verUltimo().getEstado());
        controlador.deshacerUltimoCambio(pila, guardada);
        assertEquals("Esperando autorizacion", controlador.buscarPorFolio(orden.getFolio()).getEstado());
        controlador.cargarHistorial(pila, orden.getIdOrden());
        assertEquals("Esperando autorizacion", pila.verUltimo().getEstado());
    }

    @Test
    void menusAbrenLasVistasSinDuplicarlas() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        assertNotNull(usuario);
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            try {
                ventana.setVisible(true);
                JMenuBar barra = buscar(ventana, JMenuBar.class);
                assertNotNull(barra);
                String[][] opciones = {
                        {"Clientes", "Registro y consulta", "Clientes"},
                        {"Ordenes", "Nueva orden de servicio", "Nueva orden de servicio"},
                        {"Ordenes", "Consultar por folio", "Consultar orden por folio"},
                        {"Ordenes", "Cobro y entrega", "Cierre de orden y entrega"},
                        {"Diagnostico", "Equipos pendientes", "Diagnostico y reparacion"},
                        {"Inventario", "Refacciones", "Inventario de refacciones"}
                };
                for (String[] opcion : opciones) {
                    JMenu menu = null;
                    for (int i = 0; i < barra.getMenuCount(); i++) {
                        if (barra.getMenu(i) != null && opcion[0].equals(barra.getMenu(i).getText())) menu = barra.getMenu(i);
                    }
                    assertNotNull(menu, opcion[0]);
                    javax.swing.JMenuItem item = null;
                    for (int i = 0; i < menu.getItemCount(); i++) {
                        if (menu.getItem(i) != null && opcion[1].equals(menu.getItem(i).getText())) item = menu.getItem(i);
                    }
                    assertNotNull(item, opcion[1]);
                    item.doClick();
                    JInternalFrame vista = buscarVentana(ventana, opcion[2]);
                    assertNotNull(vista, opcion[2]);
                    assertTrue(vista.isVisible(), opcion[2]);
                    item.doClick();
                    assertSame(vista, buscarVentana(ventana, opcion[2]));
                }
            } finally {
                ventana.dispose();
            }
        });
    }

    @Test
    void nuevaOrdenSeAbreConClicSobreElPanelMaximizado() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        assertNotNull(usuario);
        var ventana = new java.util.concurrent.atomic.AtomicReference<MainFrame>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                MainFrame principal = new MainFrame(usuario);
                ventana.set(principal);
                principal.setVisible(true);
                principal.toFront();
            });
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(buscarVentana(ventana.get(), "Panel principal").isMaximum());
                JMenuBar barra = buscar(ventana.get(), JMenuBar.class);
                JMenu ordenes = barra.getMenu(2);
                var opcion = buscarItem(ordenes, "Nueva orden de servicio");
                javax.swing.MenuSelectionManager.defaultManager().setSelectedPath(new javax.swing.MenuElement[]{
                        barra, ordenes, ordenes.getPopupMenu(), opcion
                });
                assertTrue(opcion.isShowing());
                opcion.dispatchEvent(new java.awt.event.MouseEvent(opcion, java.awt.event.MouseEvent.MOUSE_RELEASED,
                        System.currentTimeMillis(), 0, opcion.getWidth() / 2, opcion.getHeight() / 2,
                        1, false, java.awt.event.MouseEvent.BUTTON1));
                JInternalFrame orden = buscarVentana(ventana.get(), "Nueva orden de servicio");
                assertNotNull(orden);
                assertTrue(orden.isShowing());
                assertEquals(0, orden.getDesktopPane().getComponentZOrder(orden));
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                javax.swing.MenuSelectionManager.defaultManager().clearSelectedPath();
                if (ventana.get() != null) ventana.get().dispose();
            });
        }
    }

    @Test
    void menuVentanaOrganizaEnMosaicoCascadaYCambiaDeVista() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("clientes-ventana-menu", () -> new com.servitech.vista.ClientesInternalFrame(ventana));
                ventana.abrirVentana("inventario-ventana-menu", () -> new com.servitech.vista.RefaccionesInternalFrame(ventana));
                javax.swing.JDesktopPane escritorio = (javax.swing.JDesktopPane) valorCampo(ventana, "escritorio");
                JMenu menuVentana = null;
                JMenuBar barra = buscar(ventana, JMenuBar.class);
                for (int i = 0; i < barra.getMenuCount(); i++) {
                    if ("Ventana".equals(barra.getMenu(i).getText())) menuVentana = barra.getMenu(i);
                }
                assertNotNull(menuVentana);
                javax.swing.event.MenuEvent evento = new javax.swing.event.MenuEvent(menuVentana);
                for (javax.swing.event.MenuListener listener : menuVentana.getMenuListeners()) listener.menuSelected(evento);
                buscarItem(menuVentana, "Organizar en mosaico (lado a lado)").doClick();
                assertEquals(3, escritorio.getAllFrames().length);
                assertTrue(escritorio.getAllFrames()[0].getWidth() > 0);

                for (javax.swing.event.MenuListener listener : menuVentana.getMenuListeners()) listener.menuSelected(evento);
                buscarItem(menuVentana, "Organizar en cascada").doClick();
                JInternalFrame seleccionada = escritorio.getSelectedFrame();
                assertNotNull(seleccionada);
                for (javax.swing.event.MenuListener listener : menuVentana.getMenuListeners()) listener.menuSelected(evento);
                buscarItem(menuVentana, "Siguiente ventana (Ctrl+Tab)").doClick();
                assertNotSame(seleccionada, escritorio.getSelectedFrame());
            } finally {
                ventana.dispose();
            }
        });
    }

    private static javax.swing.JMenuItem buscarItem(JMenu menu, String texto) {
        for (int i = 0; i < menu.getItemCount(); i++) {
            if (menu.getItem(i) != null && texto.equals(menu.getItem(i).getText())) return menu.getItem(i);
        }
        fail("No se encontro el item de menu: " + texto);
        return null;
    }

    private static <T extends Component> T buscar(Component componente, Class<T> tipo) {
        if (tipo.isInstance(componente)) return tipo.cast(componente);
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                T encontrado = buscar(hijo, tipo);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    @Test
    void vistaClientesRegistraBuscaYLimpia() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("clientes", () -> new com.servitech.vista.ClientesInternalFrame(ventana));
                JInternalFrame clientes = buscarVentana(ventana, "Clientes");
                assertNotNull(clientes);
                campo(clientes, "txtNombre").setText("Cliente Prueba Vista");
                campo(clientes, "txtTelefono").setText("3312345678");
                campo(clientes, "txtCorreo").setText("vista@ceti.mx");
                dialogos.start();
                boton(clientes, "Registrar").doClick();
                assertEquals("", campo(clientes, "txtNombre").getText());
                campo(clientes, "txtBuscar").setText("Cliente Prueba Vista");
                boton(clientes, "Buscar").doClick();
                javax.swing.JTable tabla = buscar(clientes, javax.swing.JTable.class);
                assertNotNull(tabla);
                assertEquals(1, tabla.getRowCount());
                assertEquals("Cliente Prueba Vista", tabla.getValueAt(0, 1));
                tabla.setRowSelectionInterval(0, 0);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                assertEquals("Cliente Prueba Vista", campo(clientes, "txtNombre").getText());
                campo(clientes, "txtNombre").setText("Cliente Editado Vista");
                boton(clientes, "Guardar cambios").doClick();
                assertEquals("Cliente Editado Vista", campo(clientes, "txtNombre").getText());
                campo(clientes, "txtBuscar").setText("Cliente Editado Vista");
                boton(clientes, "Buscar").doClick();
                assertEquals(1, tabla.getRowCount());
                assertEquals("Cliente Editado Vista", tabla.getValueAt(0, 1));
                tabla.setRowSelectionInterval(0, 0);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                assertEquals("Cliente Editado Vista", campo(clientes, "txtNombre").getText());
                boton(clientes, "Eliminar").doClick();
                boton(clientes, "Buscar").doClick();
                assertEquals(0, tabla.getRowCount());
                boton(clientes, "Registrar").doClick();
                assertEquals("", campo(clientes, "txtNombre").getText());
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaInventarioRegistraEditaYElimina() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("inventario", () -> new com.servitech.vista.RefaccionesInternalFrame(ventana));
                JInternalFrame inventario = buscarVentana(ventana, "Inventario de refacciones");
                assertNotNull(inventario);
                assertFalse(campo(inventario, "txtCodigo").isEditable());
                campo(inventario, "txtNombre").setText("Pieza vista aislada");
                campo(inventario, "txtPrecio").setText("45.50");
                campo(inventario, "txtStockActual").setText("4");
                campo(inventario, "txtStockMinimo").setText("1");
                dialogos.start();
                boton(inventario, "Registrar").doClick();
                assertEquals("", campo(inventario, "txtNombre").getText());
                javax.swing.JTable tabla = buscar(inventario, javax.swing.JTable.class);
                assertNotNull(tabla);
                int fila = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) {
                    if ("Pieza vista aislada".equals(tabla.getValueAt(i, 2))) fila = i;
                }
                assertTrue(fila >= 0);
                String codigoGenerado = (String) tabla.getValueAt(fila, 1);
                assertEquals(String.format(java.util.Locale.ROOT, "R-%03d", tabla.getValueAt(fila, 0)),
                        codigoGenerado);
                tabla.setRowSelectionInterval(fila, fila);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                assertEquals("Pieza vista aislada", campo(inventario, "txtNombre").getText());
                campo(inventario, "txtNombre").setText("Pieza editada vista");
                boton(inventario, "Guardar cambios").doClick();
                int editada = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) {
                    if ("Pieza editada vista".equals(tabla.getValueAt(i, 2))) editada = i;
                }
                assertTrue(editada >= 0);
                assertEquals(codigoGenerado, tabla.getValueAt(editada, 1));
                tabla.setRowSelectionInterval(editada, editada);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                boton(inventario, "Eliminar").doClick();
                for (int i = 0; i < tabla.getRowCount(); i++) {
                    assertNotEquals(codigoGenerado, tabla.getValueAt(i, 1));
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaNuevaOrdenGeneraFolioYCancelarLimpia() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("orden-vista", () -> new com.servitech.vista.NuevaOrdenInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Nueva orden de servicio");
                assertNotNull(vista);
                campo(vista, "txtMarcaModelo").setText("Equipo de prueba");
                campo(vista, "txtCuotaRevision").setText("215.50");
                campo(vista, "txtNumeroSerie").setText("SERIE-123");
                javax.swing.JTextArea falla = (javax.swing.JTextArea) valorCampo(vista, "txtFalla");
                falla.setText("Prueba aislada de recepcion");
                ((javax.swing.JCheckBox) valorCampo(vista, "chkConCargador")).setSelected(true);
                dialogos.start();
                boton(vista, "<html>Generar folio y<br>comprobante</html>").doClick();
                String folio = ((javax.swing.JLabel) valorCampo(vista, "lblFolioGenerado")).getText();
                assertTrue(folio.startsWith("OS-"), folio);
                assertTrue(mensajes.stream().anyMatch(m -> m.contains(folio) && m.contains("215.50") && m.contains("Prueba aislada de recepcion")), "Debe mostrarse el comprobante con los datos de la orden");
                assertFalse(boton(vista, "<html>Generar folio y<br>comprobante</html>").isEnabled(),
                        "Debe evitar que un segundo clic registre la misma orden otra vez");
                try {
                    OrdenServicio guardada = new OrdenController().buscarPorFolio(folio);
                    assertNotNull(guardada);
                    assertEquals("Prueba aislada de recepcion", guardada.getFallaReportada());
                    assertEquals(215.50, guardada.getCuotaRevision(), 0.001);
                    assertTrue(guardada.getMarcaModelo().contains("SERIE-123"));
                    assertTrue(guardada.getCondicionesIniciales().contains("Con cargador"));
                    assertEquals(1, new HistorialEstadoDAO().listarPorOrden(guardada.getIdOrden()).size());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
                boton(vista, "Cancelar").doClick();
                assertTrue(boton(vista, "<html>Generar folio y<br>comprobante</html>").isEnabled());
                assertEquals("", campo(vista, "txtMarcaModelo").getText());
                assertEquals("", falla.getText());
                assertEquals("150.00", campo(vista, "txtCuotaRevision").getText());
                assertFalse(((javax.swing.JCheckBox) valorCampo(vista, "chkConCargador")).isSelected());
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void busquedaVaciaONoEncontradaNoDejaOrdenAnteriorEnPantalla() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        OrdenServicio existente = new OrdenController().listarRecientes(1).get(0);
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("cobro-prueba", () -> new com.servitech.vista.CobroInternalFrame(ventana));
                ventana.abrirVentana("consulta-prueba", () -> new com.servitech.vista.ConsultaOrdenInternalFrame(ventana));
                dialogos.start();
                for (String titulo : new String[]{"Cierre de orden y entrega", "Consultar orden por folio"}) {
                    JInternalFrame vista = buscarVentana(ventana, titulo);
                    assertNotNull(vista);
                    campo(vista, "txtFolio").setText(existente.getFolio());
                    boton(vista, "Buscar").doClick();
                    assertNotNull(valorCampo(vista, "ordenActual"));
                    campo(vista, "txtFolio").setText("");
                    assertNull(valorCampo(vista, "ordenActual"), titulo + ": al editar el folio debe invalidarse la orden anterior");
                    boton(vista, "Buscar").doClick();
                    assertNull(valorCampo(vista, "ordenActual"), titulo + ": una busqueda vacia no debe conservar una orden");
                    campo(vista, "txtFolio").setText(existente.getFolio());
                    boton(vista, "Buscar").doClick();
                    campo(vista, "txtFolio").setText("OS-99999999");
                    boton(vista, "Buscar").doClick();
                    assertNull(valorCampo(vista, "ordenActual"));
                    if (titulo.startsWith("Cierre")) {
                        assertEquals(0, ((javax.swing.table.DefaultTableModel) valorCampo(vista, "modeloCostos")).getRowCount());
                    } else {
                        assertEquals("-", ((javax.swing.JLabel) valorCampo(vista, "lblCliente")).getText());
                    }
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaCobroMuestraCuotaYGeneraReciboDeOrdenRechazada() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Equipo para cobro");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        controlador.registrarAutorizacion(orden, false, 175.50);
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("cobro-vista", () -> new com.servitech.vista.CobroInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Cierre de orden y entrega");
                assertNotNull(vista);
                javax.swing.JComboBox<?> selector = (javax.swing.JComboBox<?>) valorCampo(vista, "selectorOrden");
                int indice = -1;
                for (int i = 1; i < selector.getItemCount(); i++) {
                    if (selector.getItemAt(i).toString().startsWith(orden.getFolio() + " | ")) {
                        indice = i;
                        break;
                    }
                }
                assertTrue(indice > 0, "La orden debe aparecer en el selector");
                dialogos.start();
                selector.setSelectedIndex(indice);
                assertEquals(orden.getFolio(), campo(vista, "txtFolio").getText());
                assertEquals("$175.50 MXN", ((javax.swing.JLabel) valorCampo(vista, "lblTotal")).getText());
                javax.swing.table.DefaultTableModel costos = (javax.swing.table.DefaultTableModel) valorCampo(vista, "modeloCostos");
                assertEquals("Cuota de revision", costos.getValueAt(0, 0));
                boton(vista, "Registrar pago y generar recibo").doClick();
                String comprobante = ((javax.swing.JTextArea) valorCampo(vista, "txtComprobante")).getText();
                assertTrue(comprobante.contains("Cuota de revision: $175.50 MXN"), comprobante);
                assertTrue(comprobante.contains("Estado: Entregado"), comprobante);
                try {
                    OrdenServicio entregada = controlador.buscarPorFolio(orden.getFolio());
                    assertEquals("Entregado", entregada.getEstado());
                    assertEquals(175.50, entregada.getCostoTotal(), 0.001);
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void falloAlCrearHistorialNoDejaOrdenHuerfana() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba fallo historial aislada");
        orden.setFallaReportada("Falla de prueba");
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("CREATE TRIGGER prueba_rechazar_historial BEFORE INSERT ON historial_estado_orden "
                    + "FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado'");
            try {
                assertThrows(java.sql.SQLException.class, () -> new OrdenController().crearOrden(orden));
                try (java.sql.ResultSet resultado = sentencia.executeQuery(
                        "SELECT COUNT(*) FROM orden_servicio WHERE marca_modelo='Prueba fallo historial aislada'")) {
                    assertTrue(resultado.next());
                    assertEquals(0, resultado.getInt(1), "No debe quedar una orden sin historial inicial");
                }
            } finally {
                sentencia.execute("DROP TRIGGER prueba_rechazar_historial");
            }
        }
    }

    @Test
    void falloEnHistorialNoCambiaElEstadoDeLaOrden() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba cambio atomico");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("CREATE TRIGGER prueba_rechazar_cambio BEFORE INSERT ON historial_estado_orden "
                    + "FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado'");
            try {
                assertThrows(java.sql.SQLException.class, () -> orden.cambiarEstado("En reparacion"));
                assertEquals("Recibido", controlador.buscarPorFolio(orden.getFolio()).getEstado());
                assertEquals("Recibido", orden.getEstado());
                assertEquals(1, new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size());
            } finally {
                sentencia.execute("DROP TRIGGER prueba_rechazar_cambio");
            }
        }
    }

    @Test
    void falloEnHistorialNoDebeGuardarRechazoNiCuota() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba rechazo atomico");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("CREATE TRIGGER prueba_rechazo_atomico BEFORE INSERT ON historial_estado_orden "
                    + "FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado'");
            try {
                assertThrows(java.sql.SQLException.class, () -> controlador.registrarAutorizacion(orden, false, 250));
                OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                assertEquals("Recibido", guardada.getEstado());
                assertEquals(0, guardada.getCostoTotal(), 0.001);
                assertEquals(0, orden.getCostoTotal(), 0.001);
            } finally {
                sentencia.execute("DROP TRIGGER prueba_rechazo_atomico");
            }
        }
    }

    @Test
    void falloEnHistorialNoDebeGuardarCobroNiEntrega() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba cobro atomico");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        controlador.registrarAutorizacion(orden, false, 250);
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("CREATE TRIGGER prueba_cobro_atomico BEFORE INSERT ON historial_estado_orden FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado'");
            try {
                assertThrows(java.sql.SQLException.class, () -> controlador.cobrarYEntregar(orden, "Efectivo"));
                OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                assertEquals("Rechazado", guardada.getEstado());
                assertEquals(250, guardada.getCostoTotal(), 0.001);
                assertNull(guardada.getMetodoPago());
                assertNull(guardada.getFechaEntrega());
                assertEquals("Rechazado", orden.getEstado());
                assertNull(orden.getMetodoPago());
                assertNull(orden.getFechaEntrega());
            } finally {
                sentencia.execute("DROP TRIGGER prueba_cobro_atomico");
            }
        }
    }

    @Test
    void falloAlDeshacerConservaHistorialYEstado() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba deshacer atomico");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        orden.cambiarEstado("En diagnostico");
        com.servitech.util.PilaHistorialEstados pila = new com.servitech.util.PilaHistorialEstados();
        controlador.cargarHistorial(pila, orden.getIdOrden());
        int cantidad = pila.tamanio();
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("CREATE TRIGGER prueba_deshacer_atomico BEFORE UPDATE ON orden_servicio FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado'");
            try {
                assertThrows(java.sql.SQLException.class, () -> controlador.deshacerUltimoCambio(pila, orden));
                assertEquals("En diagnostico", controlador.buscarPorFolio(orden.getFolio()).getEstado());
                assertEquals("En diagnostico", orden.getEstado());
                assertEquals(cantidad, pila.tamanio());
                assertEquals(cantidad, new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size());
            } finally {
                sentencia.execute("DROP TRIGGER prueba_deshacer_atomico");
            }
        }
    }

    @Test
    void falloEnHistorialNoDebeGuardarDiagnostico() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba diagnostico atomico");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        Tecnico tecnico = new com.servitech.datos.TecnicoDAO().buscarPorId(1);
        assertNotNull(tecnico);
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("CREATE TRIGGER prueba_diagnostico_atomico BEFORE INSERT ON historial_estado_orden FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fallo simulado'");
            try {
                assertThrows(java.sql.SQLException.class, () -> controlador.guardarDiagnostico(tecnico, orden, "Diagnostico de prueba", 300, "Listo"));
                OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                assertEquals("Recibido", guardada.getEstado());
                assertNull(guardada.getDiagnosticoTecnico());
                assertEquals(0, guardada.getCostoManoObra(), 0.001);
                assertEquals("Recibido", orden.getEstado());
                assertNull(orden.getDiagnosticoTecnico());
            } finally {
                sentencia.execute("DROP TRIGGER prueba_diagnostico_atomico");
            }
        }
    }

    @Test
    void diagnosticoDesactualizadoNoSobrescribeCambioDeEstado() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio original = new OrdenServicio();
        original.setCliente(new ClienteDAO().buscarPorId(1));
        original.setTipoEquipo("Laptop");
        original.setMarcaModelo("Diagnostico desactualizado");
        original.setFallaReportada("Falla de prueba");
        controlador.crearOrden(original);
        OrdenServicio copia = controlador.buscarPorFolio(original.getFolio());
        original.cambiarEstado("Listo");
        assertThrows(IllegalStateException.class,
                () -> controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), copia, "No debe guardarse", 900, "En reparacion"));
        OrdenServicio guardada = controlador.buscarPorFolio(original.getFolio());
        assertEquals("Listo", guardada.getEstado());
        assertNull(guardada.getDiagnosticoTecnico());
        assertEquals(0, guardada.getCostoManoObra(), 0.001);
        assertEquals(2, new HistorialEstadoDAO().listarPorOrden(original.getIdOrden()).size());
    }

    @Test
    void autorizacionDesactualizadaNoSobrescribeEstadoNiHistorial() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio original = new OrdenServicio();
        original.setCliente(new ClienteDAO().buscarPorId(1));
        original.setTipoEquipo("Laptop");
        original.setMarcaModelo("Autorizacion desactualizada");
        original.setFallaReportada("Falla de prueba");
        controlador.crearOrden(original);
        original.cambiarEstado("Esperando autorizacion");
        OrdenServicio copia = controlador.buscarPorFolio(original.getFolio());
        original.cambiarEstado("Listo");
        int historialAntes = new HistorialEstadoDAO().listarPorOrden(original.getIdOrden()).size();
        assertThrows(IllegalStateException.class, () -> controlador.registrarAutorizacion(copia, true, 0));
        assertEquals("Listo", controlador.buscarPorFolio(original.getFolio()).getEstado());
        assertEquals(historialAntes, new HistorialEstadoDAO().listarPorOrden(original.getIdOrden()).size());
    }

    @Test
    void vistaDiagnosticoAsociaRefaccionYGuarda() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba diagnostico vista");
        orden.setFallaReportada("No enciende");
        controlador.crearOrden(orden);
        Refaccion pieza = new Refaccion(0, "DIAG-VISTA", "Pieza diagnostico vista", 80, 5, 1);
        new RefaccionController().guardar(pieza);
        Usuario usuario = new LoginController().iniciarSesion("tecnico1", "1234");
        assertNotNull(usuario);
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("diagnostico-prueba", () -> new com.servitech.vista.DiagnosticoInternalFrame(ventana, usuario));
                JInternalFrame vista = buscarVentana(ventana, "Diagnostico y reparacion");
                assertNotNull(vista);
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(vista, "tablaPendientes");
                int fila = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) {
                    if (orden.getFolio().equals(tabla.getValueAt(i, 0))) fila = i;
                }
                assertTrue(fila >= 0, "La orden debe aparecer en la cola");
                tabla.setRowSelectionInterval(fila, fila);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                assertEquals(orden.getIdOrden(), ((OrdenServicio) valorCampo(vista, "ordenSeleccionada")).getIdOrden());
                javax.swing.JComboBox<?> refacciones = (javax.swing.JComboBox<?>) valorCampo(vista, "comboRefacciones");
                for (int i = 0; i < refacciones.getItemCount(); i++) {
                    if (((Refaccion) refacciones.getItemAt(i)).getIdRefaccion() == pieza.getIdRefaccion()) refacciones.setSelectedIndex(i);
                }
                campo(vista, "txtCantidad").setText("2");
                dialogos.start();
                boton(vista, "+ Asociar refaccion").doClick();
                assertEquals(1, ((javax.swing.table.DefaultTableModel) valorCampo(vista, "modeloRefaccionesAsociadas")).getRowCount());
                ((javax.swing.JTextArea) valorCampo(vista, "txtDiagnostico")).setText("Reemplazo de pieza");
                campo(vista, "txtManoObra").setText("120");
                ((javax.swing.JComboBox<?>) valorCampo(vista, "comboEstado")).setSelectedItem("Listo");
                boton(vista, "Guardar diagnostico").doClick();
                try {
                    OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                    assertEquals("Listo", guardada.getEstado());
                    assertEquals("Reemplazo de pieza", guardada.getDiagnosticoTecnico());
                    assertEquals(280, guardada.getCostoTotal(), 0.001);
                    assertEquals(3, new RefaccionController().listar().stream().filter(r -> r.getIdRefaccion() == pieza.getIdRefaccion()).findFirst().orElseThrow().getStockActual());
                    guardada.setDetalles(controlador.listarDetalles(guardada.getIdOrden()));
                    java.io.File pdf = Files.createTempFile("servitech-orden-", ".pdf").toFile();
                    try {
                        com.servitech.util.GeneradorReportePDF.generarOrdenInterna(guardada, pdf);
                        try (org.apache.pdfbox.pdmodel.PDDocument documento = org.apache.pdfbox.pdmodel.PDDocument.load(pdf)) {
                            String texto = new org.apache.pdfbox.text.PDFTextStripper().getText(documento);
                            assertTrue(texto.contains(orden.getFolio()));
                            assertTrue(texto.contains("Reemplazo de pieza"));
                            assertTrue(texto.contains("Pieza diagnostico vista"));
                        }
                    } finally {
                        Files.deleteIfExists(pdf.toPath());
                    }
                } catch (java.io.IOException | java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaDiagnosticoRechazaManoDeObraNoNumericaSinGuardar() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Diagnostico entrada invalida");
        orden.setFallaReportada("Falla de prueba");
        OrdenController controlador = new OrdenController();
        controlador.crearOrden(orden);
        Usuario usuario = new LoginController().iniciarSesion("tecnico1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("diagnostico-invalido", () -> new com.servitech.vista.DiagnosticoInternalFrame(ventana, usuario));
                JInternalFrame vista = buscarVentana(ventana, "Diagnostico y reparacion");
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(vista, "tablaPendientes");
                int fila = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) if (orden.getFolio().equals(tabla.getValueAt(i, 0))) fila = i;
                assertTrue(fila >= 0);
                tabla.setRowSelectionInterval(fila, fila);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                ((javax.swing.JTextArea) valorCampo(vista, "txtDiagnostico")).setText("Falla identificada");
                campo(vista, "txtManoObra").setText("no es dinero");
                dialogos.start();
                boton(vista, "Guardar diagnostico").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("numero valido")));
                try {
                    OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                    assertEquals("Recibido", guardada.getEstado());
                    assertNull(guardada.getDiagnosticoTecnico());
                    assertEquals(0, guardada.getCostoManoObra(), 0.001);
                    assertEquals(1, new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaConsultaAutorizaDeshaceYRechaza() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba consulta vista");
        orden.setFallaReportada("No enciende");
        orden.setCuotaRevision(312.50);
        controlador.crearOrden(orden);
        controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), orden,
                "Diagnostico inicial de prueba", 0, "Esperando autorizacion");
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            final Object[] cuotaInicial = {null};
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            if (panel.getWantsInput()) {
                                cuotaInicial[0] = panel.getInitialSelectionValue();
                                panel.setInputValue("225.50");
                            }
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("consulta-vista", () -> new com.servitech.vista.ConsultaOrdenInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Consultar orden por folio");
                campo(vista, "txtFolio").setText(orden.getFolio());
                dialogos.start();
                boton(vista, "Buscar").doClick();
                assertEquals("Esperando autorizacion", ((javax.swing.JLabel) valorCampo(vista, "lblEstadoActual")).getText());
                boton(vista, "Autorizar reparacion").doClick();
                assertEquals("En reparacion", ((javax.swing.JLabel) valorCampo(vista, "lblEstadoActual")).getText());
                boton(vista, "Deshacer ultimo cambio de estado").doClick();
                assertEquals("Esperando autorizacion", ((javax.swing.JLabel) valorCampo(vista, "lblEstadoActual")).getText());
                boton(vista, "Rechazar (cobrar cuota)").doClick();
                assertEquals("312.5", String.valueOf(cuotaInicial[0]));
                assertEquals("Rechazado", ((javax.swing.JLabel) valorCampo(vista, "lblEstadoActual")).getText());
                try {
                    OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                    assertEquals("Rechazado", guardada.getEstado());
                    assertEquals(225.50, guardada.getCostoTotal(), 0.001);
                    assertEquals(3, new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void tableroCuentaOrdenesQueEsperanPieza() throws Exception {
        OrdenController controlador = new OrdenController();
        int antes = controlador.contarAbiertas();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba esperando pieza");
        orden.setFallaReportada("Falla de prueba");
        controlador.crearOrden(orden);
        orden.cambiarEstado("Esperando pieza");
        assertEquals(antes + 1, controlador.contarAbiertas());
    }

    @Test
    void ordenEntregadaNoPuedeModificarseDesdeUnaVistaDesactualizada() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba orden entregada");
        orden.setFallaReportada("No enciende");
        controlador.crearOrden(orden);
        controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), orden,
                "Reparacion de prueba", 100, "Listo");
        OrdenServicio copiaAnterior = controlador.buscarPorFolio(orden.getFolio());
        controlador.cobrarYEntregar(orden, "Efectivo");
        PilaHistorialEstados pila = new PilaHistorialEstados();
        controlador.cargarHistorial(pila, orden.getIdOrden());
        assertThrows(IllegalStateException.class, () -> controlador.deshacerUltimoCambio(pila, orden));
        assertThrows(IllegalStateException.class, () -> controlador.registrarAutorizacion(copiaAnterior, false, 100));
        assertThrows(IllegalStateException.class, () -> controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), copiaAnterior, "Cambio", 100, "Listo"));
        Refaccion pieza = new Refaccion(0, "ENTREGADA-TEST", "Pieza de prueba", 50, 2, 0);
        RefaccionController inventario = new RefaccionController();
        inventario.guardar(pieza);
        assertThrows(IllegalStateException.class, () -> controlador.asociarRefaccion(copiaAnterior, pieza, 1, ""));
        assertEquals(2, inventario.listar().stream().filter(r -> r.getIdRefaccion() == pieza.getIdRefaccion()).findFirst().orElseThrow().getStockActual());
        OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
        assertEquals("Entregado", guardada.getEstado());
        assertNotNull(guardada.getFechaEntrega());
        assertEquals("Efectivo", guardada.getMetodoPago());
        assertEquals(3, new HistorialEstadoDAO().listarPorOrden(orden.getIdOrden()).size());
    }

    @Test
    void vistaInicioSesionValidaCredencialesPerfilYAbreMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            com.servitech.vista.LoginFrame login = new com.servitech.vista.LoginFrame();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                login.setVisible(true);
                dialogos.start();
                boton(login, "Iniciar sesion").doClick();
                assertTrue(((javax.swing.JLabel) valorCampo(login, "lblMensaje")).getText().contains("obligatorios"));
                campo(login, "txtUsuario").setText("tecnico1");
                campo(login, "txtPassword").setText("incorrecta");
                boton(login, "Iniciar sesion").doClick();
                assertTrue(((javax.swing.JLabel) valorCampo(login, "lblMensaje")).getText().contains("incorrectos"));
                campo(login, "txtPassword").setText("1234");
                boton(login, "Iniciar sesion").doClick();
                assertTrue(((javax.swing.JLabel) valorCampo(login, "lblMensaje")).getText().contains("perfil"));
                ((javax.swing.JRadioButton) valorCampo(login, "rbTecnico")).setSelected(true);
                boton(login, "Iniciar sesion").doClick();
                assertFalse(login.isDisplayable());
                boolean abierto = false;
                for (java.awt.Window ventana : java.awt.Window.getWindows()) {
                    if (ventana instanceof MainFrame principal && principal.isVisible() && "tecnico1".equals(principal.getUsuarioActual().getNombreUsuario())) {
                        abierto = true;
                        principal.dispose();
                    }
                }
                assertTrue(abierto, "El acceso correcto debe abrir el menu del tecnico");
            } finally {
                dialogos.stop();
                login.dispose();
            }
        });
    }

    @Test
    void deshacerRechazoRestauraElCostoDeReparacion() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba deshacer rechazo");
        orden.setFallaReportada("No enciende");
        controlador.crearOrden(orden);
        Refaccion pieza = new Refaccion(0, "DESHACER-TEST", "Pieza de prueba", 50, 2, 0);
        new RefaccionController().guardar(pieza);
        controlador.asociarRefaccion(orden, pieza, 2, "");
        controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), orden, "Diagnostico", 200, "Esperando autorizacion");
        controlador.registrarAutorizacion(orden, false, 75);
        PilaHistorialEstados pila = new PilaHistorialEstados();
        controlador.cargarHistorial(pila, orden.getIdOrden());
        controlador.deshacerUltimoCambio(pila, orden);
        assertEquals("Esperando autorizacion", orden.getEstado());
        assertEquals(300, orden.getCostoTotal(), 0.001);
        assertEquals(300, controlador.buscarPorFolio(orden.getFolio()).getCostoTotal(), 0.001);
    }

    @Test
    void autorizarTrasRechazoRestauraPresupuesto() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba autorizacion posterior");
        orden.setFallaReportada("No enciende");
        controlador.crearOrden(orden);
        Refaccion pieza = new Refaccion(0, "REAPROBAR-TEST", "Pieza de prueba", 50, 2, 0);
        new RefaccionController().guardar(pieza);
        controlador.asociarRefaccion(orden, pieza, 2, "");
        controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), orden, "Diagnostico", 200, "Esperando autorizacion");
        controlador.registrarAutorizacion(orden, false, 75);
        controlador.registrarAutorizacion(orden, true, 0);
        assertEquals("En reparacion", orden.getEstado());
        assertEquals(300, orden.getCostoTotal(), 0.001);
        assertEquals(300, controlador.buscarPorFolio(orden.getFolio()).getCostoTotal(), 0.001);
    }

    @Test
    void botonActualizarTableroReflejaOrdenEInventario() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            try {
                ventana.setVisible(true);
                JInternalFrame tablero = buscarVentana(ventana, "Panel principal");
                assertNotNull(tablero);
                int abiertas = Integer.parseInt(((javax.swing.JLabel) valorCampo(tablero, "lblAbiertas")).getText());
                int bajoMinimo = Integer.parseInt(((javax.swing.JLabel) valorCampo(tablero, "lblBajoMinimo")).getText());
                try {
                    OrdenServicio orden = new OrdenServicio();
                    orden.setCliente(new ClienteDAO().buscarPorId(1));
                    orden.setTipoEquipo("Laptop");
                    orden.setMarcaModelo("Tablero vista");
                    orden.setFallaReportada("No enciende");
                    new OrdenController().crearOrden(orden);
                    new RefaccionController().guardar(new Refaccion(0, "TABLERO-TEST", "Pieza baja tablero", 50, 1, 3));
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
                boton(tablero, "Actualizar").doClick();
                try {
                    assertEquals(Integer.toString(new OrdenController().contarAbiertas()),
                            ((javax.swing.JLabel) valorCampo(tablero, "lblAbiertas")).getText());
                    assertEquals(Integer.toString(new RefaccionController().listarBajoMinimo().size()),
                            ((javax.swing.JLabel) valorCampo(tablero, "lblBajoMinimo")).getText());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
                javax.swing.DefaultListModel<?> alertas = (javax.swing.DefaultListModel<?>) valorCampo(tablero, "modeloAlertas");
                boolean encontrada = false;
                for (int i = 0; i < alertas.size(); i++) {
                    if (alertas.get(i).toString().contains("Pieza baja tablero")) encontrada = true;
                }
                assertTrue(encontrada);
            } finally {
                ventana.dispose();
            }
        });
    }

    @Test
    void cerrarSesionVuelveAlInicioYPermiteCancelar() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame principal = new MainFrame(usuario);
            final boolean[] confirmar = {false};
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(confirmar[0] ? JOptionPane.YES_OPTION : JOptionPane.NO_OPTION);
                    }
                }
            });
            try {
                principal.setVisible(true);
                JMenuBar barra = buscar(principal, JMenuBar.class);
                JMenu archivo = barra.getMenu(0);
                javax.swing.JMenuItem cerrar = null;
                for (int i = 0; i < archivo.getItemCount(); i++) {
                    if (archivo.getItem(i) != null && "Cerrar sesion".equals(archivo.getItem(i).getText())) cerrar = archivo.getItem(i);
                }
                assertNotNull(cerrar);
                dialogos.start();
                cerrar.doClick();
                assertTrue(principal.isVisible());
                confirmar[0] = true;
                cerrar.doClick();
                assertFalse(principal.isDisplayable());
                com.servitech.vista.LoginFrame loginVisibleFrame = null;
                boolean loginVisible = false;
                for (java.awt.Window ventana : java.awt.Window.getWindows()) {
                    if (ventana instanceof com.servitech.vista.LoginFrame && ventana.isVisible()) {
                        loginVisible = true;
                        loginVisibleFrame = (com.servitech.vista.LoginFrame) ventana;
                    }
                }
                assertTrue(loginVisible);
                campo(loginVisibleFrame, "txtUsuario").setText("recepcion1");
                campo(loginVisibleFrame, "txtPassword").setText("1234");
                boton(loginVisibleFrame, "Iniciar sesion").doClick();
                boolean segundaSesion = false;
                for (java.awt.Window ventana : java.awt.Window.getWindows()) {
                    if (ventana instanceof MainFrame segunda && segunda.isVisible()
                            && "recepcion1".equals(segunda.getUsuarioActual().getNombreUsuario())) {
                        segundaSesion = true;
                        segunda.dispose();
                    }
                }
                assertTrue(segundaSesion, "El login reabierto debe permitir iniciar una nueva sesion");
            } finally {
                dialogos.stop();
                principal.dispose();
            }
        });
    }

    @Test
    void ordenesConMismaFechaConservanOrdenDeLlegadaYRecientes() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio primera = new OrdenServicio();
        primera.setCliente(new ClienteDAO().buscarPorId(1));
        primera.setTipoEquipo("Laptop");
        primera.setMarcaModelo("Primera de la misma fecha");
        primera.setFallaReportada("Falla");
        OrdenServicio segunda = new OrdenServicio();
        segunda.setCliente(new ClienteDAO().buscarPorId(1));
        segunda.setTipoEquipo("Laptop");
        segunda.setMarcaModelo("Segunda de la misma fecha");
        segunda.setFallaReportada("Falla");
        segunda.setFechaIngreso(primera.getFechaIngreso());
        controlador.crearOrden(primera);
        controlador.crearOrden(segunda);
        com.servitech.util.ColaEquiposPendientes cola = new com.servitech.util.ColaEquiposPendientes();
        controlador.cargarPendientes(cola);
        java.util.List<OrdenServicio> pendientes = new java.util.ArrayList<>(cola.obtenerCola());
        int posicionPrimera = -1;
        int posicionSegunda = -1;
        for (int i = 0; i < pendientes.size(); i++) {
            if (pendientes.get(i).getIdOrden() == primera.getIdOrden()) posicionPrimera = i;
            if (pendientes.get(i).getIdOrden() == segunda.getIdOrden()) posicionSegunda = i;
        }
        assertTrue(posicionPrimera >= 0 && posicionSegunda > posicionPrimera);
        java.util.List<OrdenServicio> recientes = controlador.listarRecientes(2);
        assertEquals(segunda.getIdOrden(), recientes.get(0).getIdOrden());
        assertEquals(primera.getIdOrden(), recientes.get(1).getIdOrden());
    }

    @Test
    void vistaClientesRechazaDatosVaciosYRespetaCancelacion() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        ClienteController controlador = new ClienteController();
        int cantidad = controlador.listar().size();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(panel.getOptionType() == JOptionPane.YES_NO_OPTION ? JOptionPane.NO_OPTION : JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("clientes-validacion", () -> new com.servitech.vista.ClientesInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Clientes");
                dialogos.start();
                boton(vista, "Registrar").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("nombre completo")));
                campo(vista, "txtNombre").setText("Prueba sin telefono");
                boton(vista, "Registrar").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("telefono")));
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(vista, "tabla");
                tabla.setRowSelectionInterval(0, 0);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                boton(vista, "Eliminar").doClick();
                try {
                    assertEquals(cantidad, controlador.listar().size());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaNuevaOrdenNoRegistraSinClienteOFalla() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        int cantidad = new OrdenController().listarRecientes(10000).size();
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("orden-validacion", () -> new com.servitech.vista.NuevaOrdenInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Nueva orden de servicio");
                dialogos.start();
                JButton generar = boton(vista, "<html>Generar folio y<br>comprobante</html>");
                generar.doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("falla reportada")));
                ((javax.swing.JTextArea) valorCampo(vista, "txtFalla")).setText("Falla");
                campo(vista, "txtCuotaRevision").setText("NaN");
                generar.doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("cuota de revision")));
                javax.swing.JComboBox<?> clientes = (javax.swing.JComboBox<?>) valorCampo(vista, "comboClientes");
                clientes.setSelectedItem(null);
                ((javax.swing.JTextArea) valorCampo(vista, "txtFalla")).setText("Falla");
                generar.doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("selecciona un cliente")));
                assertTrue(generar.isEnabled());
                try {
                    assertEquals(cantidad, new OrdenController().listarRecientes(10000).size());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void esquemaAnteriorAgregaCuotaSinPerderRegistros() throws Exception {
        OrdenController controlador = new OrdenController();
        int registrosAntes = controlador.listarRecientes(10000).size();
        try (Connection conexion = ConexionBD.obtenerConexion(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("ALTER TABLE orden_servicio DROP COLUMN cuota_revision");
            try {
                java.util.concurrent.ExecutorService ejecutores = java.util.concurrent.Executors.newFixedThreadPool(8);
                try {
                    java.util.List<java.util.concurrent.Future<?>> migraciones = new java.util.ArrayList<>();
                    for (int i = 0; i < 8; i++) {
                        migraciones.add(ejecutores.submit(() -> {
                            try {
                                new OrdenController().listarRecientes(1);
                            } catch (java.sql.SQLException ex) {
                                throw new java.util.concurrent.CompletionException(ex);
                            }
                        }));
                    }
                    for (java.util.concurrent.Future<?> migracion : migraciones) migracion.get();
                } finally {
                    ejecutores.shutdownNow();
                }
                OrdenServicio ordenAnterior = controlador.listarRecientes(1).get(0);
                assertEquals(150, ordenAnterior.getCuotaRevision(), 0.001);
                assertEquals(registrosAntes, controlador.listarRecientes(10000).size());
                OrdenServicio nueva = new OrdenServicio();
                nueva.setCliente(new ClienteDAO().buscarPorId(1));
                nueva.setTipoEquipo("Laptop");
                nueva.setMarcaModelo("Cuota migrada");
                nueva.setFallaReportada("Falla de prueba");
                nueva.setCuotaRevision(225.50);
                controlador.crearOrden(nueva);
                assertEquals(225.50, controlador.buscarPorFolio(nueva.getFolio()).getCuotaRevision(), 0.001);
            } finally {
                try (java.sql.ResultSet columnas = conexion.getMetaData().getColumns(esquema, null, "orden_servicio", "cuota_revision")) {
                    if (!columnas.next()) sentencia.execute("ALTER TABLE orden_servicio ADD COLUMN cuota_revision DECIMAL(10,2) NOT NULL DEFAULT 150.00");
                }
            }
        }
    }

    @Test
    void vistaCobroNoConfirmaImporteDesactualizado() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba cobro desactualizado");
        orden.setFallaReportada("No enciende");
        controlador.crearOrden(orden);
        Tecnico tecnico = new TecnicoDAO().buscarPorId(1);
        controlador.guardarDiagnostico(tecnico, orden, "Diagnostico", 100, "Listo");
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("cobro-desactualizado", () -> new com.servitech.vista.CobroInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Cierre de orden y entrega");
                campo(vista, "txtFolio").setText(orden.getFolio());
                dialogos.start();
                boton(vista, "Buscar").doClick();
                assertEquals("$100.00 MXN", ((javax.swing.JLabel) valorCampo(vista, "lblTotal")).getText());
                try {
                    controlador.guardarDiagnostico(tecnico, orden, "Cambio de importe", 200, "Listo");
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
                boton(vista, "Registrar pago y generar recibo").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("total de la orden cambio")));
                try {
                    OrdenServicio guardada = controlador.buscarPorFolio(orden.getFolio());
                    assertEquals("Listo", guardada.getEstado());
                    assertNull(guardada.getFechaEntrega());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaDiagnosticoAtiendeSiguienteYActualizaCola() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("tecnico1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("diagnostico-cola", () -> new com.servitech.vista.DiagnosticoInternalFrame(ventana, usuario));
                JInternalFrame vista = buscarVentana(ventana, "Diagnostico y reparacion");
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(vista, "tablaPendientes");
                int cantidad = tabla.getRowCount();
                assertTrue(cantidad > 0);
                String primero = (String) tabla.getValueAt(0, 0);
                boton(vista, "Atender siguiente de la cola").doClick();
                assertEquals(primero, ((OrdenServicio) valorCampo(vista, "ordenSeleccionada")).getFolio());
                assertEquals(cantidad - 1, tabla.getRowCount());
                boton(vista, "Actualizar cola").doClick();
                assertEquals(cantidad, tabla.getRowCount());
                assertEquals(primero, tabla.getValueAt(0, 0));
            } finally {
                ventana.dispose();
            }
        });
    }

    @Test
    void pdfDeOrdenSeActivaSoloCuandoEstaEntregada() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("tecnico1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("consulta-pdf", () -> new com.servitech.vista.ConsultaOrdenInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Consultar orden por folio");
                assertNotNull(vista);
                assertFalse(boton(vista, "Imprimir orden (PDF)").isEnabled());
            } finally {
                ventana.dispose();
            }
        });
    }

    @Test
    void botonDeConsultaGuardaElPdfYPermiteNoAbrirlo() throws Exception {
        OrdenController controlador = new OrdenController();
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Exportacion PDF desde consulta");
        orden.setFallaReportada("Falla de prueba para PDF");
        controlador.crearOrden(orden);
        controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), orden,
                "Cambio de bateria para exportar", 95, "Listo");
        controlador.cobrarYEntregar(orden, "Efectivo");
        java.nio.file.Path directorio = Files.createTempDirectory("servitech-pdf-vista-");
        java.nio.file.Path archivoPdf = directorio.resolve("orden.pdf");
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            final boolean[] guardado = {false};
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (!(abierta instanceof JDialog dialogo) || !dialogo.isVisible()) continue;
                    javax.swing.JFileChooser selector = buscar(dialogo, javax.swing.JFileChooser.class);
                    if (selector != null && !guardado[0]) {
                        selector.setSelectedFile(archivoPdf.toFile());
                        guardado[0] = true;
                        selector.approveSelection();
                        continue;
                    }
                    JOptionPane panel = buscar(dialogo, JOptionPane.class);
                    if (panel != null) {
                        mensajes.add(String.valueOf(panel.getMessage()));
                        panel.setValue(panel.getOptionType() == JOptionPane.YES_NO_OPTION
                                ? JOptionPane.NO_OPTION : JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("consulta-exportar-pdf", () -> new com.servitech.vista.ConsultaOrdenInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Consultar orden por folio");
                campo(vista, "txtFolio").setText(orden.getFolio());
                dialogos.start();
                boton(vista, "Buscar").doClick();
                assertTrue(boton(vista, "Imprimir orden (PDF)").isEnabled());
                boton(vista, "Imprimir orden (PDF)").doClick();
                assertTrue(guardado[0], "Debe mostrarse el selector de destino para guardar el PDF");
                assertTrue(Files.exists(archivoPdf));
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("PDF generado en")));
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
        try (org.apache.pdfbox.pdmodel.PDDocument documento = org.apache.pdfbox.pdmodel.PDDocument.load(archivoPdf.toFile())) {
            String texto = new org.apache.pdfbox.text.PDFTextStripper().getText(documento);
            assertTrue(texto.contains(orden.getFolio()));
            assertTrue(texto.contains("Cambio de bateria para exportar"));
        } finally {
            Files.deleteIfExists(archivoPdf);
            Files.deleteIfExists(directorio);
        }
    }

    @Test
    void vistaCobroPermiteCancelarYPagarConCadaMetodo() throws Exception {
        OrdenController controlador = new OrdenController();
        Tecnico tecnico = new TecnicoDAO().buscarPorId(1);
        OrdenServicio[] ordenes = new OrdenServicio[3];
        for (int i = 0; i < ordenes.length; i++) {
            ordenes[i] = new OrdenServicio();
            ordenes[i].setCliente(new ClienteDAO().buscarPorId(1));
            ordenes[i].setTipoEquipo("Laptop");
            ordenes[i].setMarcaModelo("Prueba metodo " + i);
            ordenes[i].setFallaReportada("Falla de prueba");
            controlador.crearOrden(ordenes[i]);
            controlador.guardarDiagnostico(tecnico, ordenes[i], "Diagnostico", 125, "Listo");
        }
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            final boolean[] confirmar = {false};
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(panel.getOptionType() == JOptionPane.YES_NO_OPTION
                                ? (confirmar[0] ? JOptionPane.YES_OPTION : JOptionPane.NO_OPTION) : JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("cobro-metodos", () -> new com.servitech.vista.CobroInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Cierre de orden y entrega");
                dialogos.start();
                String[] campos = {"rbEfectivo", "rbTarjeta", "rbTransferencia"};
                String[] metodos = {"Efectivo", "Tarjeta", "Transferencia"};
                for (int i = 0; i < ordenes.length; i++) {
                    campo(vista, "txtFolio").setText(ordenes[i].getFolio());
                    boton(vista, "Buscar").doClick();
                    ((javax.swing.JRadioButton) valorCampo(vista, campos[i])).setSelected(true);
                    if (i == 0) {
                        boton(vista, "Registrar pago y generar recibo").doClick();
                        try {
                            assertEquals("Listo", controlador.buscarPorFolio(ordenes[i].getFolio()).getEstado());
                        } catch (java.sql.SQLException ex) {
                            throw new AssertionError(ex);
                        }
                        confirmar[0] = true;
                    }
                    boton(vista, "Registrar pago y generar recibo").doClick();
                    String recibo = ((javax.swing.JTextArea) valorCampo(vista, "txtComprobante")).getText();
                    assertTrue(recibo.contains("Pago: " + metodos[i]));
                    assertTrue(recibo.contains("$125.00 MXN"));
                    try {
                        OrdenServicio entregada = controlador.buscarPorFolio(ordenes[i].getFolio());
                        assertEquals("Entregado", entregada.getEstado());
                        assertEquals(metodos[i], entregada.getMetodoPago());
                    } catch (java.sql.SQLException ex) {
                        throw new AssertionError(ex);
                    }
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void vistaInventarioValidaDatosYSuprimeEliminacionCancelada() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("tecnico1", "1234");
        RefaccionController controlador = new RefaccionController();
        Refaccion pieza = new Refaccion(0, "VALIDA-STOCK", "Pieza validar", 12, 2, 1);
        controlador.guardar(pieza);
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(panel.getOptionType() == JOptionPane.YES_NO_OPTION ? JOptionPane.NO_OPTION : JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("inventario-validacion", () -> new com.servitech.vista.RefaccionesInternalFrame(ventana));
                JInternalFrame vista = buscarVentana(ventana, "Inventario de refacciones");
                dialogos.start();
                campo(vista, "txtNombre").setText("Datos invalidos");
                campo(vista, "txtPrecio").setText("-1");
                campo(vista, "txtStockActual").setText("2");
                campo(vista, "txtStockMinimo").setText("1");
                boton(vista, "Registrar").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("precio")));
                campo(vista, "txtPrecio").setText("12");
                campo(vista, "txtStockActual").setText("-1");
                boton(vista, "Registrar").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("stock")));
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(vista, "tabla");
                int fila = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) if ("VALIDA-STOCK".equals(tabla.getValueAt(i, 1))) fila = i;
                assertTrue(fila >= 0);
                tabla.setRowSelectionInterval(fila, fila);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                boton(vista, "Eliminar").doClick();
                try {
                    assertTrue(controlador.listar().stream().anyMatch(r -> r.getIdRefaccion() == pieza.getIdRefaccion()));
                    assertFalse(controlador.listar().stream().anyMatch(r -> "Datos invalidos".equals(r.getNombre())));
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void flujoCompletoEntreVentanasHastaEntrega() throws Exception {
        Usuario recepcion = new LoginController().iniciarSesion("recepcion1", "1234");
        Usuario tecnico = new LoginController().iniciarSesion("tecnico1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(recepcion);
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) panel.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            try {
                ventana.setVisible(true);
                dialogos.start();
                ventana.abrirVentana("clientes-flujo", () -> new com.servitech.vista.ClientesInternalFrame(ventana));
                JInternalFrame clientes = buscarVentana(ventana, "Clientes");
                campo(clientes, "txtNombre").setText("Cliente flujo completo");
                campo(clientes, "txtTelefono").setText("3312345678");
                campo(clientes, "txtCorreo").setText("flujo@ceti.mx");
                boton(clientes, "Registrar").doClick();
                ventana.abrirVentana("orden-flujo", () -> new com.servitech.vista.NuevaOrdenInternalFrame(ventana));
                JInternalFrame nueva = buscarVentana(ventana, "Nueva orden de servicio");
                campo(nueva, "txtBuscarCliente").setText("Cliente flujo completo");
                boton(nueva, "Buscar").doClick();
                assertEquals(1, ((javax.swing.JComboBox<?>) valorCampo(nueva, "comboClientes")).getItemCount());
                campo(nueva, "txtMarcaModelo").setText("Laptop flujo");
                campo(nueva, "txtCuotaRevision").setText("180");
                ((javax.swing.JTextArea) valorCampo(nueva, "txtFalla")).setText("No enciende");
                boton(nueva, "<html>Generar folio y<br>comprobante</html>").doClick();
                String folio = ((javax.swing.JLabel) valorCampo(nueva, "lblFolioGenerado")).getText();
                assertTrue(folio.startsWith("OS-"));
                ventana.abrirVentana("diagnostico-flujo", () -> new com.servitech.vista.DiagnosticoInternalFrame(ventana, tecnico));
                JInternalFrame diagnostico = buscarVentana(ventana, "Diagnostico y reparacion");
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(diagnostico, "tablaPendientes");
                int fila = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) if (folio.equals(tabla.getValueAt(i, 0))) fila = i;
                assertTrue(fila >= 0);
                tabla.setRowSelectionInterval(fila, fila);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                ((javax.swing.JTextArea) valorCampo(diagnostico, "txtDiagnostico")).setText("Reparacion terminada");
                campo(diagnostico, "txtManoObra").setText("350");
                ((javax.swing.JComboBox<?>) valorCampo(diagnostico, "comboEstado")).setSelectedItem("Esperando autorizacion");
                boton(diagnostico, "Guardar diagnostico").doClick();
                ventana.abrirVentana("consulta-flujo", () -> new com.servitech.vista.ConsultaOrdenInternalFrame(ventana));
                JInternalFrame consulta = buscarVentana(ventana, "Consultar orden por folio");
                campo(consulta, "txtFolio").setText(folio);
                boton(consulta, "Buscar").doClick();
                boton(consulta, "Autorizar reparacion").doClick();
                assertEquals("En reparacion", ((javax.swing.JLabel) valorCampo(consulta, "lblEstadoActual")).getText());
                ((javax.swing.JComboBox<?>) valorCampo(diagnostico, "comboEstado")).setSelectedItem("Listo");
                boton(diagnostico, "Guardar diagnostico").doClick();
                ventana.abrirVentana("cobro-flujo", () -> new com.servitech.vista.CobroInternalFrame(ventana));
                JInternalFrame cobro = buscarVentana(ventana, "Cierre de orden y entrega");
                campo(cobro, "txtFolio").setText(folio);
                boton(cobro, "Buscar").doClick();
                assertEquals("$350.00 MXN", ((javax.swing.JLabel) valorCampo(cobro, "lblTotal")).getText());
                boton(cobro, "Registrar pago y generar recibo").doClick();
                assertTrue(((javax.swing.JTextArea) valorCampo(cobro, "txtComprobante")).getText().contains(folio));
                try {
                    OrdenServicio guardada = new OrdenController().buscarPorFolio(folio);
                    assertEquals("Entregado", guardada.getEstado());
                    assertEquals("Cliente flujo completo", guardada.getCliente().getNombreCompleto());
                    assertEquals("Reparacion terminada", guardada.getDiagnosticoTecnico());
                    assertEquals(350, guardada.getCostoTotal(), 0.001);
                    assertEquals(180, guardada.getCuotaRevision(), 0.001);
                    assertEquals(5, new HistorialEstadoDAO().listarPorOrden(guardada.getIdOrden()).size());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void controlesDeVentanaMinimizanRestauranMaximizanYCierran() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame principal = new MainFrame(usuario);
            try {
                principal.setVisible(true);
                principal.abrirVentana("clientes-controles", () -> new com.servitech.vista.ClientesInternalFrame(principal));
                JInternalFrame vista = buscarVentana(principal, "Clientes");
                JButton minimizar = botonAccesible(vista, "minimizar");
                JButton maximizar = botonAccesible(vista, "maximizar");
                JButton cerrar = botonAccesible(vista, "cerrar");
                assertNotNull(minimizar);
                assertNotNull(maximizar);
                assertNotNull(cerrar);
                maximizar.doClick();
                assertTrue(vista.isMaximum());
                maximizar.doClick();
                assertFalse(vista.isMaximum());
                minimizar.doClick();
                assertTrue(vista.isIcon());
                JButton restaurar = botonAccesible(vista.getDesktopIcon(), "restaurar");
                assertNotNull(restaurar);
                assertNotNull(restaurar.getIcon());
                assertTrue(restaurar.isShowing());
                restaurar.doClick();
                assertFalse(vista.isIcon());
                minimizar.doClick();
                principal.abrirVentana("clientes-controles", () -> new com.servitech.vista.ClientesInternalFrame(principal));
                assertFalse(vista.isIcon(), "Abrir una ventana minimizada debe restaurarla");
                cerrar.doClick();
                assertTrue(vista.isClosed());
                principal.abrirVentana("clientes-controles", () -> new com.servitech.vista.ClientesInternalFrame(principal));
                JInternalFrame reapertura = buscarVentana(principal, "Clientes");
                assertNotNull(reapertura);
                assertNotSame(vista, reapertura);
                assertTrue(reapertura.isVisible());
            } finally {
                principal.dispose();
            }
        });
    }

    private static JButton botonAccesible(Component componente, String nombre) {
        if (componente instanceof JButton boton && nombre.equals(boton.getAccessibleContext().getAccessibleName())) return boton;
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                JButton encontrado = botonAccesible(hijo, nombre);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    @Test
    void recepcionNoGuardaDiagnosticoSinTecnicoAsignado() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setCliente(new ClienteDAO().buscarPorId(1));
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Prueba sin tecnico");
        orden.setFallaReportada("No enciende");
        new OrdenController().crearOrden(orden);
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                ventana.abrirVentana("diagnostico-recepcion", () -> new com.servitech.vista.DiagnosticoInternalFrame(ventana, usuario));
                JInternalFrame vista = buscarVentana(ventana, "Diagnostico y reparacion");
                javax.swing.JTable tabla = (javax.swing.JTable) valorCampo(vista, "tablaPendientes");
                int fila = -1;
                for (int i = 0; i < tabla.getRowCount(); i++) if (orden.getFolio().equals(tabla.getValueAt(i, 0))) fila = i;
                assertTrue(fila >= 0);
                tabla.setRowSelectionInterval(fila, fila);
                tabla.dispatchEvent(new java.awt.event.MouseEvent(tabla, java.awt.event.MouseEvent.MOUSE_CLICKED,
                        System.currentTimeMillis(), 0, 5, 5, 2, false));
                dialogos.start();
                boton(vista, "Guardar diagnostico").doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("cuenta de tecnico")));
                try {
                    assertEquals("Recibido", new OrdenController().buscarPorFolio(orden.getFolio()).getEstado());
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void menuAyudaMuestraInformacionDelEquipo() throws Exception {
        Usuario usuario = new LoginController().iniciarSesion("recepcion1", "1234");
        SwingUtilities.invokeAndWait(() -> {
            MainFrame ventana = new MainFrame(usuario);
            java.util.List<String> mensajes = new java.util.ArrayList<>();
            Timer dialogos = new Timer(100, evento -> {
                for (java.awt.Window abierta : java.awt.Window.getWindows()) {
                    if (abierta instanceof JDialog dialogo && dialogo.isVisible()) {
                        JOptionPane panel = buscar(dialogo, JOptionPane.class);
                        if (panel != null) {
                            mensajes.add(String.valueOf(panel.getMessage()));
                            panel.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                }
            });
            try {
                ventana.setVisible(true);
                JMenuBar barra = buscar(ventana, JMenuBar.class);
                JMenu ayuda = null;
                for (int i = 0; i < barra.getMenuCount(); i++) {
                    if ("Ayuda".equals(barra.getMenu(i).getText())) ayuda = barra.getMenu(i);
                }
                assertNotNull(ayuda);
                dialogos.start();
                ayuda.getItem(0).doClick();
                assertTrue(mensajes.stream().anyMatch(m -> m.contains("ServiTech Taller") && m.contains("Lopez Lopez Brandon Adair")));
            } finally {
                dialogos.stop();
                ventana.dispose();
            }
        });
    }

    @Test
    void indicadoresTableroReflejanAbiertasListasYIngresosDelDia() throws Exception {
        OrdenController controlador = new OrdenController();
        int abiertasAntes = controlador.contarAbiertas();
        int listasAntes = controlador.contarListas();
        double ingresosAntes = controlador.ingresosDelDia();
        OrdenServicio abierta = new OrdenServicio();
        abierta.setCliente(new ClienteDAO().buscarPorId(1));
        abierta.setTipoEquipo("Laptop");
        abierta.setMarcaModelo("Metrica abierta");
        abierta.setFallaReportada("Prueba");
        controlador.crearOrden(abierta);
        assertEquals(abiertasAntes + 1, controlador.contarAbiertas());
        controlador.guardarDiagnostico(new TecnicoDAO().buscarPorId(1), abierta, "Prueba lista", 375, "Listo");
        assertEquals(abiertasAntes, controlador.contarAbiertas());
        assertEquals(listasAntes + 1, controlador.contarListas());
        controlador.cobrarYEntregar(abierta, "Efectivo");
        assertEquals(375, controlador.ingresosDelDia() - ingresosAntes, 0.01);
        assertEquals(0, controlador.contarListas() - listasAntes);
        assertTrue(controlador.listarRecientes(1).get(0).getIdOrden() == abierta.getIdOrden());
        com.servitech.util.ColaEquiposPendientes cola = new com.servitech.util.ColaEquiposPendientes();
        controlador.cargarPendientes(cola);
        assertTrue(cola.obtenerCola().stream().noneMatch(o -> o.getIdOrden() == abierta.getIdOrden()));
    }

    private static JTextField campo(Object instancia, String nombre) {
        return (JTextField) valorCampo(instancia, nombre);
    }

    private static Object valorCampo(Object instancia, String nombre) {
        try {
            java.lang.reflect.Field campo = instancia.getClass().getDeclaredField(nombre);
            campo.setAccessible(true);
            return campo.get(instancia);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    private static JButton boton(Component componente, String texto) {
        if (componente instanceof JButton boton && texto.equals(boton.getText())) return boton;
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                JButton encontrado = boton(hijo, texto);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    private static JInternalFrame buscarVentana(Component componente, String titulo) {
        if (componente instanceof JInternalFrame vista && titulo.equals(vista.getTitle())) return vista;
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                JInternalFrame encontrado = buscarVentana(hijo, titulo);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }
}
