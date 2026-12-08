package com.servitech.vista;

import com.servitech.controlador.ClienteController;
import com.servitech.controlador.OrdenController;
import com.servitech.modelo.Cliente;
import com.servitech.modelo.OrdenServicio;
import com.servitech.util.EventosSistema;
import com.servitech.util.EventosSistema.Tema;
import com.servitech.util.FiltroCampo;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.Vector;
import javax.swing.*;

/**
 * 3.4 Recepcion - Nueva orden de servicio.
 * Formulario que usa el Recepcionista para dar de alta una orden (RQF05,
 * RQF06) y generar su folio y comprobante de ingreso (RQF07).
 */
public class NuevaOrdenInternalFrame extends JInternalFrame {

    private final ClienteController clienteController = new ClienteController();
    private final OrdenController ordenController = new OrdenController();

    private final JTextField txtBuscarCliente = new JTextField();
    private final JComboBox<Cliente> comboClientes = new JComboBox<>();
    private final JComboBox<String> comboTipoEquipo = new JComboBox<>(
            new String[]{"Computadora de escritorio", "Laptop", "Smartphone", "Tablet", "Impresora", "Otro"});
    private final JTextField txtMarcaModelo = new JTextField();
    private final JTextField txtNumeroSerie = new JTextField();
    private final JTextArea txtFalla = new JTextArea(4, 20);

    private final JCheckBox chkConCargador = new JCheckBox("Con cargador");
    private final JCheckBox chkPantallaRayada = new JCheckBox("Pantalla rayada");
    private final JCheckBox chkSinBateria = new JCheckBox("Sin bateria");

    private final JLabel lblFolioGenerado = new JLabel();
    private final JLabel lblTituloFolio = new JLabel("Folio automático:");
    private final JLabel lblFechaRecepcion = new JLabel(Formato.fechaHora(java.time.LocalDateTime.now()));
    private final JTextField txtCuotaRevision = new JTextField("150.00");
    private JButton btnGenerar;

    public NuevaOrdenInternalFrame(MainFrame main) {
        super("Nueva orden de servicio", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
        cargarClientes(null);
        mostrarProximoFolio();

        EventosSistema.suscribir(this, () -> cargarClientes(txtBuscarCliente.getText()), Tema.CLIENTES);
        EventosSistema.suscribir(this, this::mostrarProximoFolio, Tema.ORDENES);
    }

    private void construirInterfaz() {
        setSize(680, 450);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        FiltroCampo.aplicar(txtMarcaModelo, 100);
        FiltroCampo.aplicar(txtNumeroSerie, 50);
        FiltroCampo.aplicar(txtFalla, 255);
        FiltroCampo.aplicar(txtCuotaRevision, 11);
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));

        // --- Panel izquierdo: datos del cliente y equipo ---
        JPanel izquierda = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18);
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));
        izquierda.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(8, 10, 10, 10),
                BorderFactory.createTitledBorder("Datos del cliente y equipo")));

        JPanel panelCliente = new JPanel(new BorderLayout(6, 0));
        panelCliente.setOpaque(false);
        panelCliente.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelCliente.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        panelCliente.add(new JLabel("Cliente:"), BorderLayout.WEST);
        panelCliente.add(txtBuscarCliente, BorderLayout.CENTER);
        JButton btnBuscarCliente = new com.servitech.util.BotonRedondeado("Buscar", Iconos.archivo("buscar.png"));
        btnBuscarCliente.addActionListener(e -> cargarClientes(txtBuscarCliente.getText()));
        panelCliente.add(btnBuscarCliente, BorderLayout.EAST);
        txtBuscarCliente.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) cargarClientes(txtBuscarCliente.getText());
            }
        });
        izquierda.add(panelCliente);
        izquierda.add(Box.createVerticalStrut(8));

        comboClientes.setAlignmentX(Component.LEFT_ALIGNMENT);
        comboClientes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        izquierda.add(comboClientes);
        izquierda.add(Box.createVerticalStrut(10));

        izquierda.add(etiquetaCampo("Tipo de equipo", comboTipoEquipo));
        izquierda.add(etiquetaCampo("Marca / Modelo", txtMarcaModelo));
        izquierda.add(etiquetaCampo("N/S de serie (opcional)", txtNumeroSerie));

        JLabel lblFalla = new JLabel("Falla reportada:");
        lblFalla.setAlignmentX(Component.LEFT_ALIGNMENT);
        izquierda.add(lblFalla);
        izquierda.add(Box.createVerticalStrut(4));

        txtFalla.setLineWrap(true);
        txtFalla.setWrapStyleWord(true);
        JScrollPane scrollFalla = new com.servitech.util.DesplazamientoRedondeado(txtFalla);
        scrollFalla.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrollFalla.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        izquierda.add(scrollFalla);
        izquierda.add(Box.createVerticalStrut(8));

        JLabel lblCondiciones = new JLabel("Condiciones iniciales del equipo:");
        lblCondiciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        izquierda.add(lblCondiciones);

        JPanel panelChecks = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        panelChecks.setOpaque(false);
        panelChecks.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelChecks.add(chkConCargador);
        panelChecks.add(chkPantallaRayada);
        panelChecks.add(chkSinBateria);
        izquierda.add(panelChecks);

        add(izquierda, BorderLayout.CENTER);

        // --- Panel derecho: resumen y acciones ---
        JPanel derecha = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18);
        derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
        derecha.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(8, 10, 10, 10),
                BorderFactory.createTitledBorder("Resumen y acciones")));
        derecha.setPreferredSize(new Dimension(250, 0));

        lblTituloFolio.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(lblTituloFolio);

        lblFolioGenerado.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblFolioGenerado.setForeground(new Color(0x1B3A6B));
        lblFolioGenerado.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(lblFolioGenerado);
        derecha.add(Box.createVerticalStrut(10));

        JLabel lblTituloFecha = new JLabel("Fecha de recepcion:");
        lblTituloFecha.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(lblTituloFecha);

        lblFechaRecepcion.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(lblFechaRecepcion);
        derecha.add(Box.createVerticalStrut(10));

        JPanel campoCuota = etiquetaCampo("Costo de revision (si rechaza)", txtCuotaRevision);
        campoCuota.setAlignmentX(Component.LEFT_ALIGNMENT);
        derecha.add(campoCuota);
        derecha.add(Box.createVerticalStrut(16));

        btnGenerar = new com.servitech.util.BotonRedondeado("<html>Generar folio y<br>comprobante</html>", Iconos.archivo("guardar.png"));
        btnGenerar.setBackground(new Color(0x27AE60));
        btnGenerar.setForeground(Color.WHITE);
        btnGenerar.setOpaque(true);
        btnGenerar.setBorderPainted(false);
        btnGenerar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnGenerar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnGenerar.addActionListener(e -> generarOrden());

        JButton btnLimpiar = new com.servitech.util.BotonRedondeado("Limpiar");
        btnLimpiar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLimpiar.addActionListener(e -> limpiar());

        derecha.add(btnGenerar);
        derecha.add(Box.createVerticalStrut(6));
        derecha.add(btnLimpiar);

        add(derecha, BorderLayout.EAST);
    }

    private JPanel etiquetaCampo(String texto, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        comp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return p;
    }

    private void cargarClientes(String filtro) {
        try {
            Cliente previo = (Cliente) comboClientes.getSelectedItem();
            int idPrevio = (previo != null) ? previo.getIdCliente() : -1;

            List<Cliente> lista = clienteController.buscar(filtro);
            comboClientes.setModel(new DefaultComboBoxModel<>(new Vector<>(lista)));

            if (idPrevio != -1) {
                for (int i = 0; i < lista.size(); i++) {
                    if (lista.get(i).getIdCliente() == idPrevio) {
                        comboClientes.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar los clientes:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void generarOrden() {
        Cliente cliente = (Cliente) comboClientes.getSelectedItem();
        if (cliente == null) {
            JOptionPane.showMessageDialog(this, "Busca y selecciona un cliente antes de continuar.",
                    "Datos incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (txtFalla.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Describe la falla reportada por el cliente.",
                    "Datos incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            OrdenServicio orden = new OrdenServicio();
            orden.setCliente(cliente);
            orden.setTipoEquipo((String) comboTipoEquipo.getSelectedItem());
            String marcaModelo = txtMarcaModelo.getText().trim();
            if (!txtNumeroSerie.getText().trim().isEmpty()) {
                marcaModelo += " (N/S: " + txtNumeroSerie.getText().trim() + ")";
            }
            orden.setMarcaModelo(marcaModelo);
            orden.setFallaReportada(txtFalla.getText().trim());

            StringBuilder condiciones = new StringBuilder();
            if (chkConCargador.isSelected()) condiciones.append("Con cargador; ");
            if (chkPantallaRayada.isSelected()) condiciones.append("Pantalla rayada; ");
            if (chkSinBateria.isSelected()) condiciones.append("Sin bateria; ");
            orden.setCondicionesIniciales(condiciones.toString());
            try {
                double cuota = Double.parseDouble(txtCuotaRevision.getText().trim());
                if (!Double.isFinite(cuota) || cuota < 0 || cuota > com.servitech.util.Validaciones.MONTO_MAXIMO) {
                    JOptionPane.showMessageDialog(this, "La cuota de revision debe ser un monto valido entre 0 y 99,999,999.99.",
                            "Datos inválidos", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                orden.setCuotaRevision(cuota);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "La cuota de revision debe ser un numero valido.",
                        "Datos inválidos", JOptionPane.WARNING_MESSAGE);
                return;
            }

            ordenController.crearOrden(orden);
            lblTituloFolio.setText("Folio generado:");
            lblFolioGenerado.setText(orden.getFolio());
            lblFechaRecepcion.setText(Formato.fechaHora(orden.getFechaIngreso()));
            btnGenerar.setEnabled(false);
            EventosSistema.notificar(Tema.ORDENES);

            String comprobante = "ServiTech Taller - Comprobante de ingreso\n\n"
                    + "Folio: " + orden.getFolio() + "\n"
                    + "Cliente: " + cliente.getNombreCompleto() + "\n"
                    + "Equipo: " + orden.getTipoEquipo() + " " + orden.getMarcaModelo() + "\n"
                    + "Falla reportada: " + orden.getFallaReportada() + "\n"
                    + "Condiciones iniciales: " + orden.getCondicionesIniciales() + "\n"
                    + "Fecha de recepcion: " + Formato.fechaHora(orden.getFechaIngreso()) + "\n"
                    + "Cuota de revision si se rechaza: " + Formato.moneda(orden.getCuotaRevision());
            JOptionPane.showMessageDialog(this, comprobante, "Orden registrada", JOptionPane.INFORMATION_MESSAGE);
            limpiar();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo generar la orden:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarProximoFolio() {
        if (!btnGenerar.isEnabled()) return;
        lblTituloFolio.setText("Folio automático:");
        lblFolioGenerado.setToolTipText("El folio se confirma al registrar la orden.");
        try {
            lblFolioGenerado.setText(ordenController.consultarProximoFolio());
        } catch (java.sql.SQLException ex) {
            lblFolioGenerado.setText("Se asignará al registrar");
        }
    }

    private void limpiar() {
        txtBuscarCliente.setText("");
        comboClientes.setSelectedIndex(-1);
        cargarClientes(null);
        if (comboClientes.getItemCount() > 0) {
            comboClientes.setSelectedIndex(0);
        }
        if (comboTipoEquipo.getItemCount() > 0) {
            comboTipoEquipo.setSelectedIndex(0);
        }
        txtMarcaModelo.setText("");
        txtNumeroSerie.setText("");
        txtFalla.setText("");
        chkConCargador.setSelected(false);
        chkPantallaRayada.setSelected(false);
        chkSinBateria.setSelected(false);
        lblFechaRecepcion.setText(Formato.fechaHora(java.time.LocalDateTime.now()));
        txtCuotaRevision.setText("150.00");
        btnGenerar.setEnabled(true);
        mostrarProximoFolio();
    }
}