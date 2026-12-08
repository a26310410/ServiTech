package com.servitech.vista;

import com.servitech.controlador.ClienteController;
import com.servitech.modelo.Cliente;
import com.servitech.util.EventosSistema;
import com.servitech.util.EventosSistema.Tema;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import com.servitech.util.FiltroCampo;
import com.servitech.util.PanelRedondeado;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * 3.3 Clientes - Registro y consulta.
 * CRUD completo de clientes: registrar, consultar/buscar, editar y eliminar
 * (RQF01-RQF03), con tabla de resultados y formulario lateral de captura.
 */
public class ClientesInternalFrame extends JInternalFrame {

    private final ClienteController controlador = new ClienteController();

    private final JTextField txtBuscar = new JTextField();
    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"ID", "Nombre completo", "Telefono", "Correo", "Registro"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabla = new JTable(modeloTabla);

    private final JTextField txtId = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtTelefono = new JTextField();
    private final JTextField txtCorreo = new JTextField();
    private JButton btnGuardar;
    private JButton btnEliminar;

    private Cliente clienteSeleccionado;

    public ClientesInternalFrame(MainFrame main) {
        super("Clientes", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
        cargarTabla(null);

        EventosSistema.suscribir(this, () -> cargarTabla(txtBuscar.getText()), Tema.CLIENTES);
    }

    private void construirInterfaz() {
        setSize(680, 500);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        FiltroCampo.aplicar(txtNombre, 150);
        FiltroCampo.aplicar(txtTelefono, 20);
        FiltroCampo.aplicar(txtCorreo, 100);
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));

        // --- Barra de busqueda ---
        JPanel panelBusqueda = new JPanel(new BorderLayout(6, 0));
        panelBusqueda.add(new JLabel("Buscar por nombre o telefono:"), BorderLayout.WEST);
        panelBusqueda.add(txtBuscar, BorderLayout.CENTER);
        JButton btnBuscar = new com.servitech.util.BotonRedondeado("Buscar", Iconos.archivo("buscar.png"));
        btnBuscar.addActionListener(e -> cargarTabla(txtBuscar.getText()));
        panelBusqueda.add(btnBuscar, BorderLayout.EAST);

        txtBuscar.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) cargarTabla(txtBuscar.getText());
            }
        });

        txtTelefono.addKeyListener(new KeyAdapter() {
            @Override public void keyTyped(KeyEvent e) {
                char tecla = e.getKeyChar();
                int seleccion = txtTelefono.getSelectionEnd() - txtTelefono.getSelectionStart();
                if (tecla == KeyEvent.VK_BACK_SPACE) return;
                if (!Character.isDigit(tecla)
                        || txtTelefono.getDocument().getLength() - seleccion >= 10) e.consume();
            }
        });

        add(panelBusqueda, BorderLayout.NORTH);

        // --- Tabla de clientes ---
        tabla.setRowHeight(30);
        tabla.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) cargarSeleccionEnFormulario();
            }
        });
        JPanel panelTabla = new PanelRedondeado(new Color(0xEEF3F9), 18);
        panelTabla.setLayout(new BorderLayout());
        panelTabla.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12),
                BorderFactory.createTitledBorder("Clientes registrados (doble clic para editar)")));
        panelTabla.add(new com.servitech.util.DesplazamientoRedondeado(tabla), BorderLayout.CENTER);
        add(panelTabla, BorderLayout.CENTER);

        // --- Formulario lateral ---
        JPanel form = new PanelRedondeado(new Color(0xEEF3F9), 18);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12),
                BorderFactory.createTitledBorder("Datos del cliente")));
        form.setPreferredSize(new Dimension(260, 0));

        txtId.setEditable(false);
        txtId.setToolTipText("El ID se confirma al registrar el cliente.");
        form.add(campo("ID (automático)", txtId));
        form.add(campo("Nombre completo", txtNombre));
        form.add(campo("Telefono", txtTelefono));
        form.add(campo("Correo electronico", txtCorreo));
        form.add(Box.createVerticalStrut(10));

        JPanel panelBotones = new JPanel(new GridLayout(3, 1, 0, 6));
        panelBotones.setOpaque(false);
        panelBotones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        JButton btnNuevo = new com.servitech.util.BotonRedondeado("Registrar", Iconos.archivo("agregar.png"));
        btnGuardar = new com.servitech.util.BotonRedondeado("Guardar cambios", Iconos.archivo("guardar.png"));
        btnEliminar = new com.servitech.util.BotonRedondeado("Eliminar", Iconos.archivo("eliminar.png"));
        btnNuevo.setHorizontalAlignment(SwingConstants.LEFT);
        btnGuardar.setHorizontalAlignment(SwingConstants.LEFT);
        btnEliminar.setHorizontalAlignment(SwingConstants.LEFT);
        btnNuevo.addActionListener(e -> registrar());
        btnGuardar.addActionListener(e -> guardar());
        btnEliminar.addActionListener(e -> eliminar());
        btnGuardar.setEnabled(false);
        btnEliminar.setEnabled(false);
        panelBotones.add(btnNuevo);
        panelBotones.add(btnGuardar);
        panelBotones.add(btnEliminar);
        form.add(panelBotones);

        add(form, BorderLayout.EAST);
    }

    private JPanel campo(String etiqueta, JTextField campo) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        JLabel l = new JLabel(etiqueta);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        campo.setPreferredSize(new Dimension(200, 26));
        p.add(l, BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    private void cargarTabla(String filtro) {
        try {
            if (clienteSeleccionado == null) mostrarProximoId();
            List<Cliente> lista = controlador.buscar(filtro);
            modeloTabla.setRowCount(0);
            for (Cliente c : lista) {
                modeloTabla.addRow(new Object[]{
                        c.getIdCliente(), c.getNombreCompleto(), c.getTelefono(), c.getCorreo(),
                        Formato.fecha(c.getFechaRegistro())
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al consultar clientes:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarSeleccionEnFormulario() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        int id = (int) modeloTabla.getValueAt(fila, 0);
        try {
            clienteSeleccionado = new ClienteController().listar().stream()
                    .filter(c -> c.getIdCliente() == id).findFirst().orElse(null);
            if (clienteSeleccionado == null) return;
            txtId.setText(Integer.toString(clienteSeleccionado.getIdCliente()));
            txtNombre.setText(clienteSeleccionado.getNombreCompleto());
            txtTelefono.setText(clienteSeleccionado.getTelefono());
            txtCorreo.setText(clienteSeleccionado.getCorreo());
            btnGuardar.setEnabled(true);
            btnEliminar.setEnabled(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarProximoId() {
        try {
            txtId.setText(Long.toString(controlador.consultarProximoId()));
        } catch (java.sql.SQLException ex) {
            txtId.setText("Se asignará al registrar");
        }
    }

    private void limpiarFormulario() {
        clienteSeleccionado = null;
        txtNombre.setText("");
        txtTelefono.setText("");
        txtCorreo.setText("");
        tabla.clearSelection();
        btnGuardar.setEnabled(false);
        btnEliminar.setEnabled(false);
        txtNombre.requestFocus();
    }

    private void registrar() {
        try {
            Cliente nuevo = new Cliente();
            nuevo.setNombreCompleto(txtNombre.getText().trim());
            nuevo.setTelefono(txtTelefono.getText().trim());
            nuevo.setCorreo(txtCorreo.getText().trim());
            controlador.guardar(nuevo);
            txtBuscar.setText("");
            cargarTabla(null);
            limpiarFormulario();
            EventosSistema.notificar(Tema.CLIENTES);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo registrar el cliente:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardar() {
        if (clienteSeleccionado == null) return;
        try {
            Cliente c = clienteSeleccionado;
            c.setNombreCompleto(txtNombre.getText().trim());
            c.setTelefono(txtTelefono.getText().trim());
            c.setCorreo(txtCorreo.getText().trim());
            controlador.guardar(c);
            txtBuscar.setText("");
            cargarTabla(null);
            seleccionarCliente(c.getIdCliente());
            EventosSistema.notificar(Tema.CLIENTES);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el cliente:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void seleccionarCliente(int idCliente) {
        for (int fila = 0; fila < modeloTabla.getRowCount(); fila++) {
            if (((Number) modeloTabla.getValueAt(fila, 0)).intValue() == idCliente) {
                tabla.setRowSelectionInterval(fila, fila);
                tabla.scrollRectToVisible(tabla.getCellRect(fila, 0, true));
                return;
            }
        }
    }

    private void eliminar() {
        if (clienteSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un cliente (doble clic en la tabla) antes de eliminar.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int resp = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar a " + clienteSeleccionado.getNombreCompleto() + "?",
                "Confirmar eliminacion", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resp != JOptionPane.YES_OPTION) return;
        try {
            controlador.eliminar(clienteSeleccionado.getIdCliente());
            limpiarFormulario();
            EventosSistema.notificar(Tema.CLIENTES);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo eliminar (puede tener ordenes asociadas):\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
