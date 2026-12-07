package com.servitech.vista;

import com.servitech.controlador.OrdenController;
import com.servitech.controlador.RefaccionController;
import com.servitech.datos.TecnicoDAO;
import com.servitech.modelo.DetalleOrden;
import com.servitech.modelo.OrdenServicio;
import com.servitech.modelo.Refaccion;
import com.servitech.modelo.Tecnico;
import com.servitech.modelo.Usuario;
import com.servitech.util.ColaEquiposPendientes;
import com.servitech.util.Formato;
import com.servitech.util.GeneradorReportePDF;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.List;
import java.util.Vector;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * 3.6 Diagnostico y reparacion (vista Tecnico).
 * Los equipos pendientes se gestionan con la ESTRUCTURA DE DATOS "Cola":
 * el boton "Atender siguiente" hace poll() sobre la cola (FIFO), respetando
 * el orden de llegada de los equipos al taller (RQF13).
 */
public class DiagnosticoInternalFrame extends JInternalFrame {

    private final OrdenController ordenController = new OrdenController();
    private final RefaccionController refaccionController = new RefaccionController();
    private final ColaEquiposPendientes colaPendientes = new ColaEquiposPendientes();

    private final DefaultTableModel modeloPendientes = new DefaultTableModel(
            new Object[]{"Folio", "Equipo", "Estado"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tablaPendientes = new JTable(modeloPendientes);
    private final JLabel lblContadorCola = new JLabel("0 equipos en cola");

    private final JLabel lblTituloOrden = new JLabel("Selecciona una orden");
    private final JTextArea txtDiagnostico = new JTextArea(4, 20);
    private final JTextField txtManoObra = new JTextField();
    private final JComboBox<String> comboEstado = new JComboBox<>(
            new String[]{"En diagnostico", "Esperando pieza", "En reparacion", "Listo"});
    private final JComboBox<Refaccion> comboRefacciones = new JComboBox<>();
    private final JTextField txtCantidad = new JTextField("1");
    private final DefaultTableModel modeloRefaccionesAsociadas = new DefaultTableModel(
            new Object[]{"Refaccion", "Cant.", "Precio"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final Usuario usuarioActual;
    private OrdenServicio ordenSeleccionada;
    private Tecnico tecnicoActual;

    public DiagnosticoInternalFrame(MainFrame main, Usuario usuario) {
        super("Diagnostico y reparacion", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        this.usuarioActual = usuario;
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
        cargarTecnico();
        cargarCola();
    }

    private void construirInterfaz() {
        setSize(950, 540);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));

        // --- Izquierda: cola de equipos pendientes ---
        JPanel izquierda = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout(6, 6));
        izquierda.setPreferredSize(new Dimension(330, 0));
        izquierda.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Equipos pendientes (Cola FIFO)")));
        tablaPendientes.setRowHeight(30);
        tablaPendientes.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) seleccionarDeTabla();
            }
        });
        izquierda.add(new com.servitech.util.DesplazamientoRedondeado(tablaPendientes), BorderLayout.CENTER);

        JPanel panelCola = new JPanel(new BorderLayout(4, 4));
        panelCola.add(lblContadorCola, BorderLayout.NORTH);
        JButton btnAtenderSiguiente = new com.servitech.util.BotonRedondeado("Atender siguiente de la cola");
        btnAtenderSiguiente.addActionListener(e -> atenderSiguiente());
        JButton btnRefrescarCola = new com.servitech.util.BotonRedondeado("Actualizar cola", Iconos.archivo("refrescar.png"));
        btnRefrescarCola.addActionListener(e -> cargarCola());
        JPanel botonesCola = new JPanel(new GridLayout(2, 1, 0, 4));
        botonesCola.add(btnAtenderSiguiente);
        botonesCola.add(btnRefrescarCola);
        panelCola.add(botonesCola, BorderLayout.SOUTH);
        izquierda.add(panelCola, BorderLayout.SOUTH);
        add(izquierda, BorderLayout.WEST);

        // --- Centro: diagnostico de la orden seleccionada ---
        JPanel centro = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Diagnostico de la orden")));

        lblTituloOrden.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblTituloOrden.setAlignmentX(Component.LEFT_ALIGNMENT);
        centro.add(lblTituloOrden);
        centro.add(Box.createVerticalStrut(8));

        centro.add(new JLabel("Diagnostico tecnico:"));
        txtDiagnostico.setLineWrap(true);
        txtDiagnostico.setWrapStyleWord(true);
        JScrollPane scrollDiag = new com.servitech.util.DesplazamientoRedondeado(txtDiagnostico);
        scrollDiag.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        centro.add(scrollDiag);
        centro.add(Box.createVerticalStrut(8));

        JPanel panelCostoEstado = new JPanel(new GridLayout(1, 2, 10, 0));
        panelCostoEstado.add(campoConEtiqueta("Costo de mano de obra", txtManoObra));
        panelCostoEstado.add(campoConEtiqueta("Estado del servicio", comboEstado));
        panelCostoEstado.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        centro.add(panelCostoEstado);
        centro.add(Box.createVerticalStrut(10));

        centro.add(new JLabel("Refacciones asociadas:"));
        JTable tablaRefacciones = new JTable(modeloRefaccionesAsociadas);
        tablaRefacciones.setRowHeight(30);
        JScrollPane scrollRef = new com.servitech.util.DesplazamientoRedondeado(tablaRefacciones);
        scrollRef.setPreferredSize(new Dimension(0, 100));
        centro.add(scrollRef);
        centro.add(Box.createVerticalStrut(8));

        JPanel panelAsociar = new JPanel(new BorderLayout(6, 0));
        panelAsociar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        panelAsociar.add(comboRefacciones, BorderLayout.CENTER);
        txtCantidad.setPreferredSize(new Dimension(50, 24));
        panelAsociar.add(txtCantidad, BorderLayout.EAST);
        JButton btnAsociar = new com.servitech.util.BotonRedondeado("+ Asociar refaccion", Iconos.archivo("agregar.png"));
        btnAsociar.addActionListener(e -> asociarRefaccion());
        JPanel panelAsociarCompleto = new JPanel(new BorderLayout(6, 0));
        panelAsociarCompleto.add(panelAsociar, BorderLayout.CENTER);
        panelAsociarCompleto.add(btnAsociar, BorderLayout.EAST);
        panelAsociarCompleto.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        centro.add(panelAsociarCompleto);
        centro.add(Box.createVerticalStrut(10));

        JPanel panelBotonesFinales = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        JButton btnGuardar = new com.servitech.util.BotonRedondeado("Guardar diagnostico", Iconos.archivo("guardar.png"));
        btnGuardar.setBackground(new Color(0x27AE60));
        btnGuardar.setForeground(Color.WHITE);
        btnGuardar.setOpaque(true);
        btnGuardar.setBorderPainted(false);
        btnGuardar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnGuardar.addActionListener(e -> guardarDiagnostico());
        JButton btnImprimir = new com.servitech.util.BotonRedondeado("Imprimir orden interna");
        btnImprimir.addActionListener(e -> imprimirOrdenInterna());
        panelBotonesFinales.add(btnGuardar);
        panelBotonesFinales.add(btnImprimir);
        centro.add(panelBotonesFinales);

        add(centro, BorderLayout.CENTER);

        try {
            comboRefacciones.setModel(new DefaultComboBoxModel<>(new Vector<>(refaccionController.listar())));
        } catch (Exception ignored) { }
    }

    private JPanel campoConEtiqueta(String texto, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout());
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        comp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void cargarTecnico() {
        try {
            if (usuarioActual.getIdTecnico() != null) {
                tecnicoActual = new TecnicoDAO().buscarPorId(usuarioActual.getIdTecnico());
            }
            if (tecnicoActual == null) {
                tecnicoActual = new Tecnico(0, usuarioActual.getNombreMostrar(), "General", "", usuarioActual.getNombreUsuario());
            }
        } catch (Exception ex) {
            tecnicoActual = new Tecnico(0, usuarioActual.getNombreMostrar(), "General", "", usuarioActual.getNombreUsuario());
        }
    }

    /** Vuelve a consultar la base de datos y llena la Cola (FIFO) con los equipos pendientes. */
    private void cargarCola() {
        try {
            ordenController.cargarPendientes(colaPendientes);
            modeloPendientes.setRowCount(0);
            for (OrdenServicio o : colaPendientes.obtenerCola()) {
                modeloPendientes.addRow(new Object[]{o.getFolio(), o.getTipoEquipo() + " " + o.getMarcaModelo(), o.getEstado()});
            }
            lblContadorCola.setText(colaPendientes.tamanio() + " equipo(s) en cola");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar la cola de pendientes:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Hace poll() sobre la Cola: atiende al equipo que lleva mas tiempo esperando. */
    private void atenderSiguiente() {
        OrdenServicio siguiente = colaPendientes.atenderSiguiente();
        if (siguiente == null) {
            JOptionPane.showMessageDialog(this, "No hay equipos pendientes en la cola.",
                    "Cola vacia", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        cargarOrdenEnFormulario(siguiente);
        refrescarTablaDesdeCola();
    }

    private void seleccionarDeTabla() {
        int fila = tablaPendientes.getSelectedRow();
        if (fila < 0) return;
        String folio = (String) modeloPendientes.getValueAt(fila, 0);
        try {
            OrdenServicio orden = ordenController.buscarPorFolio(folio);
            if (orden != null) cargarOrdenEnFormulario(orden);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refrescarTablaDesdeCola() {
        modeloPendientes.setRowCount(0);
        for (OrdenServicio o : colaPendientes.obtenerCola()) {
            modeloPendientes.addRow(new Object[]{o.getFolio(), o.getTipoEquipo() + " " + o.getMarcaModelo(), o.getEstado()});
        }
        lblContadorCola.setText(colaPendientes.tamanio() + " equipo(s) en cola");
    }

    private void cargarOrdenEnFormulario(OrdenServicio orden) {
        this.ordenSeleccionada = orden;
        lblTituloOrden.setText("Diagnostico - Folio " + orden.getFolio() + " - " + orden.getCliente().getNombreCompleto());
        txtDiagnostico.setText(orden.getDiagnosticoTecnico() != null ? orden.getDiagnosticoTecnico() : "");
        txtManoObra.setText(orden.getCostoManoObra() > 0 ? String.valueOf(orden.getCostoManoObra()) : "");
        actualizarTablaRefaccionesAsociadas(orden);
    }

    /**
     * Refresca SOLO la tabla de "Refacciones asociadas" consultando la BD.
     * A diferencia de cargarOrdenEnFormulario(), no toca el texto del diagnostico
     * ni el costo de mano de obra, para no borrar lo que el tecnico este
     * escribiendo pero aun no ha guardado (ver asociarRefaccion()).
     */
    private void actualizarTablaRefaccionesAsociadas(OrdenServicio orden) {
        try {
            List<DetalleOrden> detalles = ordenController.listarDetalles(orden.getIdOrden());
            orden.setDetalles(detalles);
            modeloRefaccionesAsociadas.setRowCount(0);
            for (DetalleOrden d : detalles) {
                modeloRefaccionesAsociadas.addRow(new Object[]{
                        d.getRefaccion().getNombre(), d.getCantidad(), Formato.moneda(d.getPrecioSubtotal())
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void asociarRefaccion() {
        if (ordenSeleccionada == null) {
            JOptionPane.showMessageDialog(this, "Primero selecciona una orden de la cola o de la tabla.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Refaccion ref = (Refaccion) comboRefacciones.getSelectedItem();
        if (ref == null) return;
        try {
            int cantidad = Integer.parseInt(txtCantidad.getText().trim());
            ordenController.asociarRefaccion(ordenSeleccionada, ref, cantidad, "");
            actualizarTablaRefaccionesAsociadas(ordenSeleccionada);
            comboRefacciones.setModel(new DefaultComboBoxModel<>(new Vector<>(refaccionController.listar())));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser un numero entero.", "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo asociar", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al asociar la refaccion:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarDiagnostico() {
        if (ordenSeleccionada == null) {
            JOptionPane.showMessageDialog(this, "Primero selecciona una orden.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double manoObra = txtManoObra.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtManoObra.getText().trim());
            String nuevoEstado = (String) comboEstado.getSelectedItem();
            ordenController.guardarDiagnostico(tecnicoActual, ordenSeleccionada, txtDiagnostico.getText().trim(), manoObra, nuevoEstado);
            JOptionPane.showMessageDialog(this, "Diagnostico guardado. La orden ahora esta: " + nuevoEstado,
                    "Guardado", JOptionPane.INFORMATION_MESSAGE);
            cargarCola();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "El costo de mano de obra debe ser un numero valido.",
                    "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el diagnostico:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Genera el PDF real de la orden interna de trabajo (RQNF06) y, opcionalmente,
     * lo abre con el visor de PDF predeterminado del sistema.
     */
    private void imprimirOrdenInterna() {
        if (ordenSeleccionada == null) {
            JOptionPane.showMessageDialog(this, "Primero selecciona una orden de la cola o de la tabla.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar orden interna de trabajo");
        selector.setSelectedFile(new File("Orden_" + ordenSeleccionada.getFolio() + ".pdf"));
        int resultado = selector.showSaveDialog(this);
        if (resultado != JFileChooser.APPROVE_OPTION) return;

        File destino = selector.getSelectedFile();
        if (!destino.getName().toLowerCase().endsWith(".pdf")) {
            destino = new File(destino.getParentFile(), destino.getName() + ".pdf");
        }

        try {
            GeneradorReportePDF.generarOrdenInterna(ordenSeleccionada, destino);
            int abrir = JOptionPane.showConfirmDialog(this,
                    "PDF generado en:\n" + destino.getAbsolutePath() + "\n\n¿Deseas abrirlo ahora?",
                    "Documento generado", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (abrir == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(destino);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo generar el PDF:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}