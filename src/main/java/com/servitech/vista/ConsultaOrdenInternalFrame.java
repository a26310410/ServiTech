package com.servitech.vista;

import com.servitech.controlador.OrdenController;
import com.servitech.modelo.HistorialEstado;
import com.servitech.modelo.OrdenServicio;
import com.servitech.util.EventosSistema;
import com.servitech.util.EventosSistema.Tema;
import com.servitech.util.Formato;
import com.servitech.util.GeneradorReportePDF;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import com.servitech.util.FiltroCampo;
import com.servitech.util.PilaHistorialEstados;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.Iterator;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * 3.5 Consulta y seguimiento de orden por folio.
 * Localiza una orden por folio (RQF08) y muestra su linea de tiempo usando
 * la ESTRUCTURA DE DATOS "Pila" (el estado mas reciente queda hasta arriba).
 * Desde aqui se autoriza/rechaza el presupuesto (RQF09, RQF10), se deshace
 * el ultimo cambio de estado y se imprime la orden en PDF una vez entregada.
 */
public class ConsultaOrdenInternalFrame extends JInternalFrame {

    private final OrdenController ordenController = new OrdenController();
    private final PilaHistorialEstados pilaHistorial = new PilaHistorialEstados();

    private final JTextField txtFolio = new JTextField();
    private final DefaultTableModel modeloOrdenes = new DefaultTableModel(
            new Object[]{"Folio", "Cliente", "Equipo", "Estado"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tablaOrdenes = new JTable(modeloOrdenes);
    private final JLabel estadoListado = new JLabel();
    private boolean actualizandoListado;
    private final JLabel lblCliente = new JLabel("-");
    private final JLabel lblEquipo = new JLabel("-");
    private final JLabel lblFalla = new JLabel("-");
    private final JLabel lblFechaIngreso = new JLabel("-");
    private final JLabel lblEstadoActual = new JLabel("-");
    private final DefaultListModel<String> modeloLinea = new DefaultListModel<>();
    private final JList<String> listaLinea = new JList<>(modeloLinea);
    private final JLabel lblCosto = new JLabel("-");

    private JButton btnDeshacer;
    private JButton btnAutorizar;
    private JButton btnRechazar;
    private JButton btnImprimirOrden;

    private OrdenServicio ordenActual;

    public ConsultaOrdenInternalFrame(MainFrame main) {
        super("Consultar orden por folio", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
        txtFolio.getDocument().addDocumentListener(new DocumentListener() {
            private void invalidarResultado() {
                limpiarVista();
                mostrarSeleccionDelListado();
            }

            @Override public void insertUpdate(DocumentEvent e) { invalidarResultado(); }
            @Override public void removeUpdate(DocumentEvent e) { invalidarResultado(); }
            @Override public void changedUpdate(DocumentEvent e) { invalidarResultado(); }
        });

        cargarListado();
        EventosSistema.suscribir(this, () -> {
            refrescarOrdenActual();
            cargarListado();
        }, Tema.ORDENES, Tema.CLIENTES);
    }

    private void construirInterfaz() {
        setSize(800, 615);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        FiltroCampo.aplicar(txtFolio, 20);
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));

        JPanel panelBusqueda = new JPanel(new BorderLayout(6, 0));
        panelBusqueda.setOpaque(false);
        panelBusqueda.add(new JLabel("N/F de folio:"), BorderLayout.WEST);
        panelBusqueda.add(txtFolio, BorderLayout.CENTER);
        JButton btnBuscar = new com.servitech.util.BotonRedondeado("Buscar", Iconos.archivo("buscar.png"));
        btnBuscar.addActionListener(e -> buscarOrden());
        panelBusqueda.add(btnBuscar, BorderLayout.EAST);
        txtFolio.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) buscarOrden();
            }
        });
        JPanel listado = new JPanel(new BorderLayout(0, 4));
        listado.setOpaque(false);
        listado.setBorder(BorderFactory.createTitledBorder("Todas las órdenes"));
        tablaOrdenes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaOrdenes.setRowHeight(26);
        JScrollPane scrollOrdenes = new com.servitech.util.DesplazamientoRedondeado(tablaOrdenes);
        scrollOrdenes.setPreferredSize(new Dimension(0, 120));
        listado.add(scrollOrdenes, BorderLayout.CENTER);
        listado.add(estadoListado, BorderLayout.SOUTH);
        tablaOrdenes.getSelectionModel().addListSelectionListener(e -> {
            int fila = tablaOrdenes.getSelectedRow();
            if (actualizandoListado || e.getValueIsAdjusting() || fila < 0) return;
            txtFolio.setText((String) tablaOrdenes.getValueAt(fila, 0));
            buscarOrden();
        });

        JPanel superior = new JPanel(new BorderLayout(0, 6));
        superior.setOpaque(false);
        superior.add(panelBusqueda, BorderLayout.NORTH);
        superior.add(listado, BorderLayout.CENTER);
        add(superior, BorderLayout.NORTH);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));

        JPanel resumen = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new GridLayout(5, 2, 6, 4));
        resumen.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Resumen de la orden")));
        resumen.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        resumen.add(new JLabel("Cliente:")); resumen.add(lblCliente);
        resumen.add(new JLabel("Equipo:")); resumen.add(lblEquipo);
        resumen.add(new JLabel("Falla reportada:")); resumen.add(lblFalla);
        resumen.add(new JLabel("Fecha de recepcion:")); resumen.add(lblFechaIngreso);
        resumen.add(new JLabel("Costo estimado / total:")); resumen.add(lblCosto);
        centro.add(resumen);
        centro.add(Box.createVerticalStrut(10));

        JPanel panelEstado = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout());
        panelEstado.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Estado actual")));
        panelEstado.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        lblEstadoActual.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblEstadoActual.setForeground(new Color(0x2E6FBA));
        panelEstado.add(lblEstadoActual, BorderLayout.CENTER);
        centro.add(panelEstado);
        centro.add(Box.createVerticalStrut(10));

        JPanel panelLinea = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout(0, 8));
        panelLinea.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10),
                BorderFactory.createTitledBorder("Linea de tiempo (estructura Pila: el mas reciente arriba)")));
        panelLinea.add(new com.servitech.util.DesplazamientoRedondeado(listaLinea), BorderLayout.CENTER);
        btnDeshacer = new com.servitech.util.BotonRedondeado("Deshacer ultimo cambio de estado");
        btnDeshacer.setEnabled(false);
        btnDeshacer.addActionListener(e -> deshacerUltimoCambio());
        panelLinea.add(btnDeshacer, BorderLayout.SOUTH);
        centro.add(panelLinea);

        add(centro, BorderLayout.CENTER);

        JPanel panelAutorizacion = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout());
        panelAutorizacion.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Acciones de la orden")));

        btnAutorizar = new com.servitech.util.BotonRedondeado("Autorizar reparacion");
        btnAutorizar.setBackground(new Color(0x27AE60));
        btnAutorizar.setForeground(Color.WHITE);
        btnAutorizar.setOpaque(true);
        btnAutorizar.setBorderPainted(false);
        btnAutorizar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnAutorizar.setEnabled(false);
        btnAutorizar.addActionListener(e -> autorizarORechazar(true));

        btnRechazar = new com.servitech.util.BotonRedondeado("Rechazar (cobrar cuota)");
        btnRechazar.setBackground(new Color(0xE05252));
        btnRechazar.setForeground(Color.WHITE);
        btnRechazar.setOpaque(true);
        btnRechazar.setBorderPainted(false);
        btnRechazar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnRechazar.setEnabled(false);
        btnRechazar.addActionListener(e -> autorizarORechazar(false));

        btnImprimirOrden = new com.servitech.util.BotonRedondeado("Imprimir orden (PDF)");
        btnImprimirOrden.setBackground(new Color(0x1B3A6B));
        btnImprimirOrden.setForeground(Color.WHITE);
        btnImprimirOrden.setOpaque(true);
        btnImprimirOrden.setBorderPainted(false);
        btnImprimirOrden.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnImprimirOrden.setEnabled(false);
        btnImprimirOrden.setToolTipText("Disponible cuando la orden esté en estado Entregado");
        btnImprimirOrden.addActionListener(e -> imprimirOrdenPDF());

        JPanel botonesAutorizacion = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        botonesAutorizacion.setOpaque(false);
        botonesAutorizacion.add(btnAutorizar);
        botonesAutorizacion.add(btnRechazar);
        botonesAutorizacion.add(btnImprimirOrden);
        panelAutorizacion.add(botonesAutorizacion, BorderLayout.CENTER);
        add(panelAutorizacion, BorderLayout.SOUTH);
    }

    private void cargarListado() {
        try {
            var ordenes = ordenController.listarTodas();
            actualizandoListado = true;
            modeloOrdenes.setRowCount(0);
            for (OrdenServicio orden : ordenes) {
                modeloOrdenes.addRow(new Object[]{orden.getFolio(), orden.getCliente().getNombreCompleto(),
                        orden.getTipoEquipo() + " " + orden.getMarcaModelo(), orden.getEstado()});
            }
            mostrarSeleccionDelListado();
            estadoListado.setText(ordenes.isEmpty() ? "No hay órdenes registradas." : "");
        } catch (java.sql.SQLException ex) {
            estadoListado.setText("No se pudo actualizar el listado de órdenes.");
        } finally {
            actualizandoListado = false;
        }
    }

    private void mostrarSeleccionDelListado() {
        boolean actualizandoAntes = actualizandoListado;
        actualizandoListado = true;
        try {
            if (ordenActual != null) {
                for (int fila = 0; fila < tablaOrdenes.getRowCount(); fila++) {
                    if (ordenActual.getFolio().equals(tablaOrdenes.getValueAt(fila, 0))) {
                        tablaOrdenes.setRowSelectionInterval(fila, fila);
                        tablaOrdenes.scrollRectToVisible(tablaOrdenes.getCellRect(fila, 0, true));
                        return;
                    }
                }
            }
            tablaOrdenes.clearSelection();
        } finally {
            actualizandoListado = actualizandoAntes;
        }
    }

    private void buscarOrden() {
        String folio = txtFolio.getText().trim().toUpperCase();
        ordenActual = null;
        limpiarVista();
        if (folio.isEmpty()) {
            mostrarSeleccionDelListado();
            return;
        }
        try {
            ordenActual = ordenController.buscarPorFolio(folio);
            if (ordenActual == null) {
                limpiarVista();
                JOptionPane.showMessageDialog(this, "No se encontro ninguna orden con el folio " + folio,
                        "Sin resultados", JOptionPane.WARNING_MESSAGE);
                return;
            }
            mostrarOrden();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al buscar la orden:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            mostrarSeleccionDelListado();
        }
    }

    private void limpiarVista() {
        ordenActual = null;
        pilaHistorial.limpiar();
        lblCliente.setText("-");
        lblEquipo.setText("-");
        lblFalla.setText("-");
        lblFechaIngreso.setText("-");
        lblEstadoActual.setText("-");
        lblCosto.setText("-");
        modeloLinea.clear();
        btnAutorizar.setEnabled(false);
        btnRechazar.setEnabled(false);
        btnImprimirOrden.setEnabled(false);
        btnDeshacer.setEnabled(false);
    }

    /** Recarga en vivo los datos de la orden consultada cuando otra ventana modifica ordenes. */
    private void refrescarOrdenActual() {
        if (ordenActual == null) return;
        try {
            OrdenServicio actualizada = ordenController.buscarPorFolio(ordenActual.getFolio());
            if (actualizada != null) {
                ordenActual = actualizada;
                mostrarOrden();
            }
        } catch (Exception ignored) { }
    }

    private void mostrarOrden() {
        lblCliente.setText(ordenActual.getCliente().getNombreCompleto());
        lblEquipo.setText(ordenActual.getTipoEquipo() + " - " + ordenActual.getMarcaModelo());
        lblFalla.setText(ordenActual.getFallaReportada());
        lblFechaIngreso.setText(Formato.fechaHora(ordenActual.getFechaIngreso()));
        lblEstadoActual.setText(ordenActual.getEstado());

        if (ordenActual.getCostoTotal() > 0) {
            lblCosto.setText(Formato.moneda(ordenActual.getCostoTotal()));
        } else if (ordenActual.getCostoManoObra() > 0) {
            lblCosto.setText(Formato.moneda(ordenActual.getCostoManoObra()) + " (estimado, falta cobro final)");
        } else {
            lblCosto.setText("Aún no enviada a diagnóstico");
        }

        try {
            ordenController.cargarHistorial(pilaHistorial, ordenActual.getIdOrden());
            modeloLinea.clear();
            Iterator<HistorialEstado> it = pilaHistorial.obtenerPila().iterator();
            while (it.hasNext()) {
                HistorialEstado h = it.next();
                modeloLinea.addElement(Formato.fechaHora(h.getFechaCambio()) + "  ->  " + h.getEstado());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar el historial:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }

        actualizarEstadoBotones();
    }

    private void actualizarEstadoBotones() {
        String estado = ordenActual.getEstado() != null ? ordenActual.getEstado() : "";
        boolean pendienteAutorizacion = "En diagnostico".equalsIgnoreCase(estado)
                || "Esperando autorizacion".equalsIgnoreCase(estado)
                || "Esperando pieza".equalsIgnoreCase(estado);
        boolean yaEntregada = "Entregado".equalsIgnoreCase(estado);

        btnAutorizar.setEnabled(pendienteAutorizacion);
        btnRechazar.setEnabled(pendienteAutorizacion);
        btnImprimirOrden.setEnabled(yaEntregada);
        btnDeshacer.setEnabled(pilaHistorial.tamanio() >= 2);

        String avisoAutorizacion = "Recibido".equalsIgnoreCase(estado)
                ? "Disponible una vez que el equipo pase a diagnóstico"
                : null;
        btnAutorizar.setToolTipText(avisoAutorizacion);
        btnRechazar.setToolTipText(avisoAutorizacion);
        btnImprimirOrden.setToolTipText(yaEntregada
                ? "Generar documento PDF de la orden entregada"
                : "Disponible cuando la orden esté en estado Entregado");
    }

    private void autorizarORechazar(boolean autoriza) {
        if (ordenActual == null) {
            JOptionPane.showMessageDialog(this, "Primero busca una orden por su folio.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double cuota = ordenActual.getCuotaRevision();
            if (!autoriza) {
                String txt = JOptionPane.showInputDialog(this, "Monto de la cuota de revision:", cuota);
                if (txt == null) return;
                cuota = Double.parseDouble(txt.trim());
            }
            ordenController.registrarAutorizacion(ordenActual, autoriza, cuota);
            EventosSistema.notificar(Tema.ORDENES);
            JOptionPane.showMessageDialog(this,
                    autoriza ? "Reparacion autorizada. La orden pasa a En reparacion."
                             : "Reparacion rechazada. Se aplico la cuota de revision.",
                    "Actualizado", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "El monto ingresado no es valido.", "Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo actualizar la orden:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deshacerUltimoCambio() {
        if (ordenActual == null) return;
        try {
            ordenController.deshacerUltimoCambio(pilaHistorial, ordenActual);
            EventosSistema.notificar(Tema.ORDENES);
            JOptionPane.showMessageDialog(this, "Se deshizo el ultimo cambio de estado.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No disponible", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo deshacer el cambio:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void imprimirOrdenPDF() {
        if (ordenActual == null || !"Entregado".equalsIgnoreCase(ordenActual.getEstado())) {
            JOptionPane.showMessageDialog(this, "Solo se puede imprimir cuando la orden ya fue entregada.",
                    "No disponible", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar orden de servicio en PDF");
        selector.setSelectedFile(new File("Orden_" + ordenActual.getFolio() + ".pdf"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File destino = selector.getSelectedFile();
        if (!destino.getName().toLowerCase().endsWith(".pdf")) {
            destino = new File(destino.getParentFile(), destino.getName() + ".pdf");
        }
        if (destino.exists() && JOptionPane.showConfirmDialog(this,
                "Ya existe un archivo con ese nombre. ¿Quieres reemplazarlo?",
                "Confirmar reemplazo", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        try {
            // Carga las refacciones asociadas antes de generar el PDF
            ordenActual.setDetalles(ordenController.listarDetalles(ordenActual.getIdOrden()));
            GeneradorReportePDF.generarOrdenInterna(ordenActual, destino);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo generar el PDF:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int abrir = JOptionPane.showConfirmDialog(this,
                "PDF generado en:\n" + destino.getAbsolutePath() + "\n\n¿Deseas abrirlo ahora?",
                "Documento generado", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
        if (abrir != JOptionPane.YES_OPTION) return;
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                throw new java.io.IOException("No hay un visor disponible.");
            }
            Desktop.getDesktop().open(destino);
        } catch (java.io.IOException | UnsupportedOperationException | SecurityException ex) {
            JOptionPane.showMessageDialog(this,
                    "El PDF quedó guardado en:\n" + destino.getAbsolutePath() + "\n\nNo se pudo abrir: " + ex.getMessage(),
                    "PDF guardado", JOptionPane.WARNING_MESSAGE);
        }
    }
}
