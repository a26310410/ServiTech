package com.servitech.vista;

import com.servitech.controlador.OrdenController;
import com.servitech.modelo.DetalleOrden;
import com.servitech.modelo.HistorialEstado;
import com.servitech.modelo.OrdenServicio;
import com.servitech.util.EventosSistema;
import com.servitech.util.EventosSistema.Tema;
import com.servitech.util.FiltroCampo;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import com.servitech.util.PilaHistorialEstados;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * 3.8 Cobro y entrega.
 * Calcula el costo total sumando mano de obra y refacciones (RQF11),
 * registra el metodo de pago y genera el recibo de entrega (RQF12).
 */
public class CobroInternalFrame extends JInternalFrame {

    private final OrdenController ordenController = new OrdenController();

    private final JTextField txtFolio = new JTextField();
    private final JComboBox<OpcionOrden> selectorOrden = new JComboBox<>();
    private final DefaultTableModel modeloCostos = new DefaultTableModel(
            new Object[]{"Concepto", "Detalle", "Monto"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JLabel lblTotal = new JLabel("$0.00");
    private final JRadioButton rbEfectivo = new JRadioButton("Efectivo", true);
    private final JRadioButton rbTarjeta = new JRadioButton("Tarjeta");
    private final JRadioButton rbTransferencia = new JRadioButton("Transferencia");
    private final JTextArea txtComprobante = new JTextArea(12, 24);
    private JButton btnRegistrar;

    private OrdenServicio ordenActual;

    public CobroInternalFrame(MainFrame main) {
        super("Cierre de orden y entrega", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
        txtFolio.getDocument().addDocumentListener(new DocumentListener() {
            private void invalidarResultado() {
                ordenActual = null;
                limpiarResultado();
            }

            @Override public void insertUpdate(DocumentEvent e) { invalidarResultado(); }
            @Override public void removeUpdate(DocumentEvent e) { invalidarResultado(); }
            @Override public void changedUpdate(DocumentEvent e) { invalidarResultado(); }
        });

        cargarSelectorOrdenes();
        EventosSistema.suscribir(this, this::cargarSelectorOrdenes, Tema.ORDENES, Tema.CLIENTES);
        EventosSistema.suscribir(this, this::refrescarOrdenActual, Tema.ORDENES, Tema.INVENTARIO, Tema.CLIENTES);
    }

    private void construirInterfaz() {
        setSize(680, 450);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        FiltroCampo.aplicar(txtFolio, 20);
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));

        JPanel panelBusqueda = new JPanel(new BorderLayout(6, 0));
        panelBusqueda.add(new JLabel("Folio de la orden:"), BorderLayout.WEST);
        panelBusqueda.add(txtFolio, BorderLayout.CENTER);
        JButton btnBuscar = new com.servitech.util.BotonRedondeado("Buscar", Iconos.archivo("buscar.png"));
        btnBuscar.addActionListener(e -> buscarOrden());
        panelBusqueda.add(btnBuscar, BorderLayout.EAST);
        txtFolio.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) buscarOrden();
            }
        });
        selectorOrden.setPrototypeDisplayValue(new OpcionOrden("", "Selecciona una orden"));
        selectorOrden.getAccessibleContext().setAccessibleName("Seleccionar una orden");
        selectorOrden.addActionListener(e -> {
            OpcionOrden opcion = (OpcionOrden) selectorOrden.getSelectedItem();
            if (opcion == null || opcion.folio().isEmpty()) return;
            selectorOrden.setSelectedIndex(0);
            txtFolio.setText(opcion.folio());
            buscarOrden();
        });

        JPanel panelSuperior = new JPanel(new BorderLayout(0, 6));
        panelSuperior.setOpaque(false);
        panelSuperior.add(panelBusqueda, BorderLayout.NORTH);
        panelSuperior.add(selectorOrden, BorderLayout.CENTER);
        add(panelSuperior, BorderLayout.NORTH);

        JPanel izquierda = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout(6, 6));
        izquierda.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Resumen de costos")));
        JTable tablaCostos = new JTable(modeloCostos);
        tablaCostos.setRowHeight(30);
        izquierda.add(new com.servitech.util.DesplazamientoRedondeado(tablaCostos), BorderLayout.CENTER);

        JPanel panelTotal = new JPanel(new BorderLayout());
        JLabel lblTituloTotal = new JLabel("Total a pagar:");
        lblTituloTotal.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTotal.setForeground(new Color(0x1B3A6B));
        panelTotal.add(lblTituloTotal, BorderLayout.WEST);
        panelTotal.add(lblTotal, BorderLayout.EAST);
        izquierda.add(panelTotal, BorderLayout.NORTH);

        JPanel panelPago = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18);
        panelPago.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Metodo de pago")));
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbEfectivo); grupo.add(rbTarjeta); grupo.add(rbTransferencia);
        panelPago.add(rbEfectivo); panelPago.add(rbTarjeta); panelPago.add(rbTransferencia);
        izquierda.add(panelPago, BorderLayout.SOUTH);

        add(izquierda, BorderLayout.CENTER);

        JPanel derecha = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout(6, 6));
        derecha.setPreferredSize(new Dimension(260, 0));
        derecha.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Comprobante de entrega")));
        txtComprobante.setEditable(false);
        txtComprobante.setFont(new Font("Monospaced", Font.PLAIN, 12));
        derecha.add(new com.servitech.util.DesplazamientoRedondeado(txtComprobante), BorderLayout.CENTER);

        btnRegistrar = new com.servitech.util.BotonRedondeado("Registrar pago y generar recibo", Iconos.archivo("cobro.png"));
        btnRegistrar.setBackground(new Color(0x27AE60));
        btnRegistrar.setForeground(Color.WHITE);
        btnRegistrar.setOpaque(true);
        btnRegistrar.setBorderPainted(false);
        btnRegistrar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnRegistrar.addActionListener(e -> registrarPago());
        setPagoHabilitado(false);
        add(btnRegistrar, BorderLayout.SOUTH);
        add(derecha, BorderLayout.EAST);
    }

    private void setPagoHabilitado(boolean habilitado) {
        btnRegistrar.setEnabled(habilitado);
        rbEfectivo.setEnabled(habilitado);
        rbTarjeta.setEnabled(habilitado);
        rbTransferencia.setEnabled(habilitado);
    }

    private record OpcionOrden(String folio, String etiqueta) {
        @Override public String toString() { return etiqueta; }
    }

    private void cargarSelectorOrdenes() {
        try {
            List<OrdenServicio> ordenes = ordenController.listarTodas();
            DefaultComboBoxModel<OpcionOrden> opciones = new DefaultComboBoxModel<>();
            opciones.addElement(new OpcionOrden("", ordenes.isEmpty()
                    ? "No hay órdenes registradas" : "Selecciona una orden"));
            for (OrdenServicio orden : ordenes) {
                opciones.addElement(new OpcionOrden(orden.getFolio(), orden.getFolio() + " | "
                        + orden.getCliente().getNombreCompleto() + " | " + orden.getEstado()));
            }
            selectorOrden.setModel(opciones);
            selectorOrden.setEnabled(!ordenes.isEmpty());
        } catch (java.sql.SQLException ex) {
            selectorOrden.setModel(new DefaultComboBoxModel<>(
                    new OpcionOrden[]{new OpcionOrden("", "No se pudo cargar la lista de órdenes")}));
            selectorOrden.setEnabled(false);
        }
    }

    private void buscarOrden() {
        String folio = txtFolio.getText().trim().toUpperCase();
        ordenActual = null;
        limpiarResultado();
        if (folio.isEmpty()) return;
        try {
            ordenActual = ordenController.buscarPorFolio(folio);
            if (ordenActual == null) {
                JOptionPane.showMessageDialog(this, "No se encontro ninguna orden con ese folio.",
                        "Sin resultados", JOptionPane.WARNING_MESSAGE);
                return;
            }
            mostrarResumenOrden(true);
        } catch (Exception ex) {
            ordenActual = null;
            limpiarResultado();
            JOptionPane.showMessageDialog(this, "Error al buscar la orden:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiarResultado() {
        modeloCostos.setRowCount(0);
        lblTotal.setText("$0.00");
        txtComprobante.setText("");
        setPagoHabilitado(false);
    }

    private void refrescarOrdenActual() {
        if (ordenActual == null) return;
        try {
            OrdenServicio actualizada = ordenController.buscarPorFolio(ordenActual.getFolio());
            if (actualizada != null) {
                ordenActual = actualizada;
                mostrarResumenOrden(false);
            }
        } catch (Exception ignored) { }
    }

    private void mostrarResumenOrden(boolean limpiarComprobante) throws Exception {
        String estado = ordenActual.getEstado() != null ? ordenActual.getEstado() : "";
        List<DetalleOrden> detalles = ordenController.listarDetalles(ordenActual.getIdOrden());
        ordenActual.setDetalles(detalles);
        modeloCostos.setRowCount(0);

        if ("Recibido".equalsIgnoreCase(estado)) {
            modeloCostos.addRow(new Object[]{"Estado", "Aún no enviada a diagnóstico", "-"});
            lblTotal.setFont(new Font("SansSerif", Font.BOLD, 14));
            lblTotal.setForeground(new Color(0xF2994A));
            lblTotal.setText("Aún no enviada a diagnóstico");
            setPagoHabilitado(false);
            if (limpiarComprobante) txtComprobante.setText("");
            return;
        }

        boolean rechazada = ordenFueRechazada();
        boolean entregada = "Entregado".equalsIgnoreCase(estado);
        boolean listaParaCobro = "Listo".equalsIgnoreCase(estado);

        double total = rechazada ? ordenActual.getCostoTotal() : ordenActual.calcularMontoCobro();

        if (rechazada) {
            modeloCostos.addRow(new Object[]{"Cuota de revision", "Presupuesto rechazado", Formato.moneda(ordenActual.getCuotaRevision())});
        } else {
            modeloCostos.addRow(new Object[]{"Mano de obra", "Diagnostico y reparacion", Formato.moneda(ordenActual.getCostoManoObra())});
            for (DetalleOrden d : detalles) {
                modeloCostos.addRow(new Object[]{"Refaccion", d.getRefaccion().getNombre(), Formato.moneda(d.getPrecioSubtotal())});
            }
        }

        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTotal.setForeground(new Color(0x1B3A6B));

        boolean yaPagada = entregada || (rechazada && ordenActual.getMetodoPago() != null && !ordenActual.getMetodoPago().isBlank());

        if (yaPagada) {
            lblTotal.setText(Formato.moneda(total) + " (Pagado)");
            setPagoHabilitado(false);
            generarTextoComprobante(ordenActual.getMetodoPago() != null ? ordenActual.getMetodoPago() : "Registrado");
        } else if (listaParaCobro || rechazada) {
            lblTotal.setText(Formato.moneda(total));
            setPagoHabilitado(true);
            if (limpiarComprobante) txtComprobante.setText("");
        } else {
            // En diagnostico, Esperando autorizacion, Esperando pieza o En reparacion
            lblTotal.setFont(new Font("SansSerif", Font.BOLD, 13));
            lblTotal.setForeground(new Color(0xF2994A));
            lblTotal.setText(Formato.moneda(total) + " (En proceso: " + estado + ")");
            setPagoHabilitado(false);
            if (limpiarComprobante) txtComprobante.setText("");
        }
    }

    private void registrarPago() {
        if (ordenActual == null) {
            JOptionPane.showMessageDialog(this, "Primero busca una orden por su folio.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String metodo = rbEfectivo.isSelected() ? "Efectivo" : rbTarjeta.isSelected() ? "Tarjeta" : "Transferencia";
        int resp = JOptionPane.showConfirmDialog(this,
                "¿Confirmas el cobro de " + lblTotal.getText() + " en " + metodo + " y la entrega del equipo?",
                "Confirmar entrega", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resp != JOptionPane.YES_OPTION) return;
        try {
            ordenController.cobrarYEntregar(ordenActual, metodo, ordenActual.getCostoTotal());
            generarTextoComprobante(metodo);
            setPagoHabilitado(false);
            EventosSistema.notificar(Tema.ORDENES);

            JOptionPane.showMessageDialog(this, "Pago registrado y equipo marcado como " + ordenActual.getEstado() + ".",
                    "Orden cerrada", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo registrar el cobro:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void generarTextoComprobante(String metodo) {
        boolean rechazada = ordenFueRechazada();
        StringBuilder sb = new StringBuilder();
        sb.append("       ServiTech Taller\n");
        sb.append("------------------------------\n");
        sb.append("Folio: ").append(ordenActual.getFolio()).append("\n");
        sb.append("Cliente: ").append(ordenActual.getCliente().getNombreCompleto()).append("\n");
        sb.append("Equipo: ").append(ordenActual.getTipoEquipo()).append(" ").append(ordenActual.getMarcaModelo()).append("\n");
        if (rechazada) {
            sb.append("Cuota de revision: ").append(Formato.moneda(ordenActual.getCuotaRevision())).append("\n");
        } else {
            sb.append("Mano de obra: ").append(Formato.moneda(ordenActual.getCostoManoObra())).append("\n");
            sb.append("Refacciones: ").append(Formato.moneda(ordenActual.getCostoTotal() - ordenActual.getCostoManoObra())).append("\n");
        }
        sb.append("------------------------------\n");
        sb.append("Total: ").append(Formato.moneda(ordenActual.getCostoTotal())).append("\n");
        sb.append("Pago: ").append(metodo).append("\n");
        if (ordenActual.getFechaEntrega() != null) {
            sb.append("Fecha de entrega: ").append(Formato.fechaHora(ordenActual.getFechaEntrega())).append("\n");
        }
        sb.append("Estado: ").append(ordenActual.getEstado()).append("\n");
        txtComprobante.setText(sb.toString());
    }

    private boolean ordenFueRechazada() {
        if (ordenActual == null) return false;
        if ("Rechazado".equalsIgnoreCase(ordenActual.getEstado())) return true;
        if (!"Entregado".equalsIgnoreCase(ordenActual.getEstado())) return false;
        try {
            PilaHistorialEstados historial = new PilaHistorialEstados();
            ordenController.cargarHistorial(historial, ordenActual.getIdOrden());
            for (HistorialEstado cambio : historial.obtenerPila()) {
                if ("Rechazado".equalsIgnoreCase(cambio.getEstado())) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }
}