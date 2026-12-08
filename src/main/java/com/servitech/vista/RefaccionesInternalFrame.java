package com.servitech.vista;

import com.servitech.controlador.RefaccionController;
import com.servitech.modelo.Refaccion;
import com.servitech.util.EventosSistema;
import com.servitech.util.EventosSistema.Tema;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import com.servitech.util.FiltroCampo;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * 3.7 Inventario y refacciones.
 * Alta, baja y modificacion del catalogo de refacciones (RQF18, RQF21) y
 * resalta visualmente las que estan en o bajo su stock minimo (RQF20).
 */
public class RefaccionesInternalFrame extends JInternalFrame {

    private static final Color AMBAR = new Color(0xF2994A);
    private static final Color ROJO = new Color(0xE05252);

    private final RefaccionController controlador = new RefaccionController();

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"ID", "Codigo", "Nombre", "Stock", "Minimo", "Precio", "Estado"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabla = new JTable(modeloTabla);
    private final JLabel lblAviso = new JLabel(" ");

    private final JTextField txtCodigo = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtPrecio = new JTextField();
    private final JTextField txtStockActual = new JTextField();
    private final JTextField txtStockMinimo = new JTextField();
    private JButton btnGuardar;
    private JButton btnEliminar;

    private Refaccion refaccionSeleccionada;

    public RefaccionesInternalFrame(MainFrame main) {
        super("Inventario de refacciones", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
        cargarTabla();

        EventosSistema.suscribir(this, this::cargarTabla, Tema.INVENTARIO);
    }

    private void construirInterfaz() {
        setSize(680, 450);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        txtCodigo.setEditable(false);
        txtCodigo.setToolTipText("El código se confirma al registrar la refacción.");
        FiltroCampo.aplicar(txtNombre, 100);
        FiltroCampo.aplicar(txtPrecio, 11);
        FiltroCampo.aplicar(txtStockActual, 7);
        FiltroCampo.aplicar(txtStockMinimo, 7);
        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));

        lblAviso.setForeground(AMBAR);
        lblAviso.setFont(new Font("SansSerif", Font.BOLD, 12));
        add(lblAviso, BorderLayout.NORTH);

        tabla.setRowHeight(30);
        tabla.setDefaultRenderer(Object.class, new ResaltadoStockRenderer());
        tabla.setCursor(IconUtil.cursorLlave());
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) cargarSeleccionEnFormulario();
            }
        });
        JPanel panelTabla = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout());
        panelTabla.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Catalogo de refacciones (doble clic para editar)")));
        panelTabla.add(new com.servitech.util.DesplazamientoRedondeado(tabla), BorderLayout.CENTER);
        add(panelTabla, BorderLayout.CENTER);

        JPanel form = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Registrar / editar refaccion")));
        form.setPreferredSize(new Dimension(250, 0));
        form.add(campo("Código (automático)", txtCodigo));
        form.add(campo("Nombre", txtNombre));
        form.add(campo("Precio de venta", txtPrecio));
        form.add(campo("Stock actual", txtStockActual));
        form.add(campo("Stock minimo", txtStockMinimo));
        form.add(Box.createVerticalStrut(10));

        SoloNumerico filtroDecimal = new SoloNumerico(true);
        SoloNumerico filtroEntero = new SoloNumerico(false);
        txtPrecio.addKeyListener(filtroDecimal);
        txtStockActual.addKeyListener(filtroEntero);
        txtStockMinimo.addKeyListener(filtroEntero);

        JPanel panelBotones = new JPanel(new GridLayout(3, 1, 0, 6));
        panelBotones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        JButton btnNuevo = new com.servitech.util.BotonRedondeado("Registrar", Iconos.archivo("agregar.png"));
        btnGuardar = new com.servitech.util.BotonRedondeado("Guardar cambios", Iconos.archivo("guardar.png"));
        btnEliminar = new com.servitech.util.BotonRedondeado("Eliminar", Iconos.archivo("eliminar.png"));
        btnNuevo.setHorizontalAlignment(SwingConstants.LEFT);
        btnGuardar.setHorizontalAlignment(SwingConstants.LEFT);
        btnEliminar.setHorizontalAlignment(SwingConstants.LEFT);
        btnNuevo.addActionListener(e -> registrar());
        btnGuardar.addActionListener(e -> guardarCambios());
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

    private void cargarTabla() {
        try {
            List<Refaccion> lista = controlador.listar();
            modeloTabla.setRowCount(0);
            int bajoMinimo = 0;
            for (Refaccion r : lista) {
                String estado = r.getStockActual() == 0 ? "Agotado" : (r.isStockBajo() ? "Bajo minimo" : "Disponible");
                if (r.isStockBajo()) bajoMinimo++;
                modeloTabla.addRow(new Object[]{
                        r.getIdRefaccion(), r.getCodigo(), r.getNombre(), r.getStockActual(),
                        r.getStockMinimo(), Formato.moneda(r.getPrecioVenta()), estado
                });
            }
            lblAviso.setText(bajoMinimo > 0
                    ? "⚠ " + bajoMinimo + " refaccion(es) estan por debajo de su stock minimo. Revisa la columna de estado."
                    : " ");
            if (refaccionSeleccionada == null) mostrarProximoCodigo();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al consultar el inventario:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarProximoCodigo() {
        try {
            txtCodigo.setText(controlador.consultarProximoCodigo());
        } catch (java.sql.SQLException ex) {
            txtCodigo.setText("Se asignará al registrar");
        }
    }

    private void cargarSeleccionEnFormulario() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        int id = (int) modeloTabla.getValueAt(fila, 0);
        try {
            refaccionSeleccionada = controlador.listar().stream()
                    .filter(r -> r.getIdRefaccion() == id).findFirst().orElse(null);
            if (refaccionSeleccionada == null) return;
            txtCodigo.setText(refaccionSeleccionada.getCodigo());
            txtNombre.setText(refaccionSeleccionada.getNombre());
            txtPrecio.setText(String.valueOf(refaccionSeleccionada.getPrecioVenta()));
            txtStockActual.setText(String.valueOf(refaccionSeleccionada.getStockActual()));
            txtStockMinimo.setText(String.valueOf(refaccionSeleccionada.getStockMinimo()));
            btnGuardar.setEnabled(true);
            btnEliminar.setEnabled(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiarFormulario() {
        refaccionSeleccionada = null;
        txtCodigo.setText("");
        txtNombre.setText("");
        txtPrecio.setText("");
        txtStockActual.setText("");
        txtStockMinimo.setText("");
        tabla.clearSelection();
        btnGuardar.setEnabled(false);
        btnEliminar.setEnabled(false);
        txtNombre.requestFocus();
    }

    private Refaccion leerFormulario(Refaccion r) {
        r.setNombre(txtNombre.getText().trim());
        r.setPrecioVenta(parseDouble(txtPrecio.getText()));
        r.setStockActual(parseInt(txtStockActual.getText()));
        r.setStockMinimo(parseInt(txtStockMinimo.getText()));
        return r;
    }

    private void registrar() {
        try {
            Refaccion r = leerFormulario(new Refaccion());
            controlador.guardar(r);
            limpiarFormulario();
            EventosSistema.notificar(Tema.INVENTARIO);
            seleccionarRefaccion(r.getIdRefaccion());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Precio y stock deben ser numeros validos.",
                    "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar la refaccion:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarCambios() {
        if (refaccionSeleccionada == null) return;
        try {
            Refaccion r = leerFormulario(refaccionSeleccionada);
            controlador.guardar(r);
            cargarTabla();
            seleccionarRefaccion(r.getIdRefaccion());
            EventosSistema.notificar(Tema.INVENTARIO);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Precio y stock deben ser numeros validos.",
                    "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos invalidos", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar la refaccion:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void seleccionarRefaccion(int idRefaccion) {
        for (int fila = 0; fila < modeloTabla.getRowCount(); fila++) {
            if (((Number) modeloTabla.getValueAt(fila, 0)).intValue() == idRefaccion) {
                tabla.setRowSelectionInterval(fila, fila);
                tabla.scrollRectToVisible(tabla.getCellRect(fila, 0, true));
                return;
            }
        }
    }

    private void eliminar() {
        if (refaccionSeleccionada == null) {
            JOptionPane.showMessageDialog(this, "Selecciona una refaccion (doble clic en la tabla) antes de eliminar.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int resp = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar " + refaccionSeleccionada.getNombre() + "?",
                "Confirmar eliminacion", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resp != JOptionPane.YES_OPTION) return;
        try {
            controlador.eliminar(refaccionSeleccionada.getIdRefaccion());
            limpiarFormulario();
            EventosSistema.notificar(Tema.INVENTARIO);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo eliminar (puede estar usada en ordenes):\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double parseDouble(String s) { return Double.parseDouble(s.trim().replace(",", "")); }
    private int parseInt(String s) { return Integer.parseInt(s.trim()); }

    private static class SoloNumerico extends KeyAdapter {
        private final boolean permiteDecimal;
        SoloNumerico(boolean permiteDecimal) { this.permiteDecimal = permiteDecimal; }
        @Override public void keyTyped(KeyEvent e) {
            char c = e.getKeyChar();
            boolean valido = Character.isDigit(c) || c == KeyEvent.VK_BACK_SPACE || (permiteDecimal && c == '.');
            if (!valido) e.consume();
        }
    }

    private static class ResaltadoStockRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                         boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            Object estado = table.getModel().getValueAt(row, 6);
            if (!isSelected) {
                if ("Agotado".equals(estado)) {
                    c.setBackground(new Color(0xEEF3F9));
                    c.setForeground(new Color(0xE05252));
                } else if ("Bajo minimo".equals(estado)) {
                    c.setBackground(new Color(0xEEF3F9));
                    c.setForeground(new Color(0xF2994A));
                } else {
                    c.setBackground(Color.WHITE);
                    c.setForeground(new Color(0x1B3A6B));
                }
            }
            return c;
        }
    }
}
