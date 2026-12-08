package com.servitech.vista;

import com.servitech.modelo.Usuario;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

/**
 * Ventana principal de la aplicacion: contiene el JMenuBar y el JDesktopPane
 * donde se despliegan todos los formularios (JInternalFrame) del sistema.
 * El menu disponible cambia segun el perfil del usuario que inicio sesion.
 */
public class MainFrame extends JFrame {

    private static final Color AZUL_MARINO = new Color(0x1B3A6B);

    private final Usuario usuarioActual;
    private final JDesktopPane escritorio = new JDesktopPane();
    private final JLabel barraEstado = new JLabel();

    // Se guarda una sola instancia de cada internal frame para no duplicar ventanas
    private final Map<String, JInternalFrame> ventanasAbiertas = new HashMap<>();

    public MainFrame(Usuario usuario) {
        super("ServiTech Taller");
        this.usuarioActual = usuario;
        construirInterfaz();
    }

    private void construirInterfaz() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 820);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setIconImage(icono);

        escritorio.setBackground(new Color(0xEEF3F9));
        instalarAtajoCambiarVentana();

        JMenuBar menuPrincipal = construirMenu();
        setJMenuBar(null);

        barraEstado.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        barraEstado.setForeground(new Color(0x5C6B7A));
        barraEstado.setText("Conectado a BD: servitech_taller (MySQL)   |   Usuario: "
                + usuarioActual.getNombreUsuario() + "  -  Perfil: " + usuarioActual.getRol());
        JPanel sur = new JPanel(new BorderLayout());
        sur.add(barraEstado, BorderLayout.WEST);

        // Panel contenedor para poder tener desktop + barra de estado
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.add(menuPrincipal, BorderLayout.NORTH);
        contenedor.add(escritorio, BorderLayout.CENTER);
        contenedor.add(sur, BorderLayout.SOUTH);
        setContentPane(contenedor);

        com.servitech.util.VentanaModerna.instalar(this);
        abrirVentana("dashboard", () -> new DashboardInternalFrame(this, usuarioActual));
    }

    private JMenuBar construirMenu() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        JMenu menuArchivo = new JMenu("Archivo");
        JMenuItem itemDashboard = new JMenuItem("Panel principal", Iconos.archivo("inventario.png"));
        itemDashboard.addActionListener(e -> abrirVentana("dashboard", () -> new DashboardInternalFrame(this, usuarioActual)));
        JMenuItem itemSalir = new JMenuItem("Cerrar sesion", Iconos.archivo("salir.png"));
        itemSalir.addActionListener(e -> cerrarSesion());
        menuArchivo.add(itemDashboard);
        menuArchivo.addSeparator();
        menuArchivo.add(itemSalir);

        JMenu menuClientes = new JMenu("Clientes");
        JMenuItem itemClientes = new JMenuItem("Registro y consulta", Iconos.archivo("usuario.png"));
        itemClientes.addActionListener(e -> abrirVentana("clientes", () -> new ClientesInternalFrame(this)));
        menuClientes.add(itemClientes);

        JMenu menuOrdenes = new JMenu("Ordenes");
        JMenuItem itemNuevaOrden = new JMenuItem("Nueva orden de servicio", Iconos.archivo("orden.png"));
        itemNuevaOrden.addActionListener(e -> abrirVentana("nuevaOrden", () -> new NuevaOrdenInternalFrame(this)));
        JMenuItem itemConsultaOrden = new JMenuItem("Consultar por folio", Iconos.archivo("buscar.png"));
        itemConsultaOrden.addActionListener(e -> abrirVentana("consultaOrden", () -> new ConsultaOrdenInternalFrame(this)));
        JMenuItem itemCobro = new JMenuItem("Cobro y entrega", Iconos.archivo("cobro.png"));
        itemCobro.addActionListener(e -> abrirVentana("cobro", () -> new CobroInternalFrame(this)));
        menuOrdenes.add(itemNuevaOrden);
        menuOrdenes.add(itemConsultaOrden);
        menuOrdenes.add(itemCobro);

        JMenu menuDiagnostico = new JMenu("Diagnostico");
        JMenuItem itemDiagnostico = new JMenuItem("Equipos pendientes", Iconos.archivo("diagnostico.png"));
        itemDiagnostico.addActionListener(e -> abrirVentana("diagnostico", () -> new DiagnosticoInternalFrame(this, usuarioActual)));
        menuDiagnostico.add(itemDiagnostico);

        JMenu menuInventario = new JMenu("Inventario");
        JMenuItem itemInventario = new JMenuItem("Refacciones", Iconos.archivo("inventario.png"));
        itemInventario.addActionListener(e -> abrirVentana("inventario", () -> new RefaccionesInternalFrame(this)));
        menuInventario.add(itemInventario);

        JMenu menuAyuda = new JMenu("Ayuda");
        JMenuItem itemAcerca = new JMenuItem("Acerca de ServiTech Taller");
        itemAcerca.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "ServiTech Taller v1.0\nProyecto final - Programacion Orientada a Eventos\n"
                        + "Equipo: Diaz Solano Fabian Jared / Lopez Lopez Brandon Adair",
                "Acerca de", JOptionPane.INFORMATION_MESSAGE));
        menuAyuda.add(itemAcerca);

        menuBar.add(menuArchivo);
        menuBar.add(menuClientes);
        menuBar.add(menuOrdenes);
        menuBar.add(menuDiagnostico);
        menuBar.add(menuInventario);
        menuBar.add(menuAyuda);
        menuBar.add(construirMenuVentana());
        return menuBar;
    }

    private JMenu construirMenuVentana() {
        JMenu menu = new JMenu("Ventana");
        menu.addMenuListener(new MenuListener() {
            @Override
            public void menuSelected(MenuEvent e) {
                menu.removeAll();
                JInternalFrame[] abiertas = escritorio.getAllFrames();
                if (abiertas.length == 0) {
                    JMenuItem vacio = new JMenuItem("(sin ventanas abiertas)");
                    vacio.setEnabled(false);
                    menu.add(vacio);
                    return;
                }
                for (JInternalFrame f : abiertas) {
                    JMenuItem item = new JMenuItem(f.getTitle());
                    item.addActionListener(ev -> enfocarVentana(f));
                    menu.add(item);
                }
                menu.addSeparator();

                JMenuItem atajo = new JMenuItem("Siguiente ventana (Ctrl+Tab)");
                atajo.addActionListener(ev -> cambiarASiguienteVentana());
                menu.add(atajo);

                JMenuItem mosaico = new JMenuItem("Organizar en mosaico (lado a lado)");
                mosaico.addActionListener(ev -> organizarMosaico());
                menu.add(mosaico);

                JMenuItem cascada = new JMenuItem("Organizar en cascada");
                cascada.addActionListener(ev -> organizarCascada());
                menu.add(cascada);
            }

            @Override
            public void menuDeselected(MenuEvent e) { }

            @Override
            public void menuCanceled(MenuEvent e) { }
        });
        return menu;
    }

    private void organizarMosaico() {
        List<JInternalFrame> visibles = new ArrayList<>();
        for (JInternalFrame f : escritorio.getAllFrames()) {
            if (!f.isIcon()) {
                try {
                    if (f.isMaximum()) f.setMaximum(false);
                } catch (Exception ignored) { }
                visibles.add(f);
            }
        }
        int total = visibles.size();
        if (total == 0) return;

        int columnas = (int) Math.ceil(Math.sqrt(total));
        int filas = (int) Math.ceil((double) total / columnas);
        int ancho = escritorio.getWidth() / columnas;
        int alto = escritorio.getHeight() / filas;

        for (int i = 0; i < total; i++) {
            int fila = i / columnas;
            int col = i % columnas;
            visibles.get(i).setBounds(col * ancho, fila * alto, ancho, alto);
        }
    }

    private void organizarCascada() {
        JInternalFrame[] todos = escritorio.getAllFrames();
        int indice = 0;
        int ancho = Math.max(540, (int) (escritorio.getWidth() * 0.62));
        int alto = Math.max(400, (int) (escritorio.getHeight() * 0.72));

        for (int i = todos.length - 1; i >= 0; i--) {
            JInternalFrame f = todos[i];
            if (f.isIcon()) continue;
            try {
                if (f.isMaximum()) f.setMaximum(false);
            } catch (Exception ignored) { }
            int x = 25 + (indice * 35) % Math.max(60, escritorio.getWidth() - ancho);
            int y = 25 + (indice * 35) % Math.max(60, escritorio.getHeight() - alto);
            f.setBounds(x, y, ancho, alto);
            f.toFront();
            indice++;
        }
    }

    private void enfocarVentana(JInternalFrame f) {
        try {
            if (f.isIcon()) f.setIcon(false);
            f.setSelected(true);
            f.toFront();
        } catch (Exception ignored) { }
    }

    private void cambiarASiguienteVentana() {
        JInternalFrame[] abiertas = escritorio.getAllFrames();
        if (abiertas.length < 2) return;
        JInternalFrame actual = escritorio.getSelectedFrame();
        int indice = 0;
        if (actual != null) {
            for (int i = 0; i < abiertas.length; i++) {
                if (abiertas[i] == actual) {
                    indice = i;
                    break;
                }
            }
        }
        enfocarVentana(abiertas[(indice + 1) % abiertas.length]);
    }

    private void instalarAtajoCambiarVentana() {
        escritorio.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.CTRL_DOWN_MASK), "siguienteVentana");
        escritorio.getActionMap().put("siguienteVentana", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cambiarASiguienteVentana();
            }
        });
    }

    /** Abre o enfoca una ventana interna del sistema. */
    public void abrirVentana(
            String clave,
            java.util.function.Supplier<JInternalFrame> creador) {

        JInternalFrame existente = ventanasAbiertas.get(clave);
        if (existente != null && !existente.isClosed()) {
            enfocarVentana(existente);
            if ("dashboard".equals(clave)) maximizarPanelPrincipal(existente);
            return;
        }

        JInternalFrame nueva = creador.get();
        nueva.setResizable(true);
        nueva.setMinimumSize(new Dimension(420, 300));

        // Quitar del mapa cuando se cierre la ventana
        nueva.addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                ventanasAbiertas.remove(clave);
            }
        });

        ventanasAbiertas.put(clave, nueva);
        escritorio.add(nueva);

        int abiertas = escritorio.getAllFrames().length - 1;
        int maxX = Math.max(60, escritorio.getWidth() - nueva.getWidth() - 20);
        int maxY = Math.max(60, escritorio.getHeight() - nueva.getHeight() - 20);
        int x = 25 + (abiertas * 35) % maxX;
        int y = 25 + (abiertas * 35) % maxY;

        nueva.setLocation(x, y);
        nueva.setVisible(true);
        enfocarVentana(nueva);
        if ("dashboard".equals(clave)) maximizarPanelPrincipal(nueva);
    }

    private void maximizarPanelPrincipal(JInternalFrame ventana) {
        SwingUtilities.invokeLater(() -> {
            if (ventana.isClosed()) return;
            try {
                ventana.setMaximum(true);
            } catch (java.beans.PropertyVetoException ignored) { }
            ventana.revalidate();
            ventana.repaint();
            if (ventana instanceof DashboardInternalFrame panel) panel.cargarDatos();
        });
    }

    public Usuario getUsuarioActual() {
        return usuarioActual;
    }

    private void cerrarSesion() {
        int resp = JOptionPane.showConfirmDialog(this, "¿Deseas cerrar la sesion actual?",
                "Cerrar sesion", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resp == JOptionPane.YES_OPTION) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
