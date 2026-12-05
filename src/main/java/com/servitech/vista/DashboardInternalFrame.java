package com.servitech.vista;

import com.servitech.controlador.OrdenController;
import com.servitech.controlador.RefaccionController;
import com.servitech.modelo.OrdenServicio;
import com.servitech.modelo.Refaccion;
import com.servitech.modelo.Usuario;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * 3.2 Panel principal (Dashboard): tablero de control con informacion
 * estadistica de los registros de la base de datos (ordenes abiertas,
 * refacciones bajo minimo, equipos listos, ingresos del dia).
 */
public class DashboardInternalFrame extends JInternalFrame {

    private final OrdenController ordenController = new OrdenController();
    private final RefaccionController refaccionController = new RefaccionController();

    private final JLabel lblAbiertas = new JLabel("0");
    private final JLabel lblBajoMinimo = new JLabel("0");
    private final JLabel lblListas = new JLabel("0");
    private final JLabel lblIngresos = new JLabel("$0.00");
    private final DefaultTableModel modeloRecientes = new DefaultTableModel(
            new Object[]{"Folio", "Cliente", "Estado", "Equipo"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultListModel<String> modeloAlertas = new DefaultListModel<>();

    public DashboardInternalFrame(MainFrame main, Usuario usuario) {
        super("Panel principal", true, true, true, true);
        construirInterfaz(usuario);
        cargarDatos();
    }

    private void construirInterfaz(Usuario usuario) {
        setSize(820, 480);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel tarjetas = new JPanel(new GridLayout(1, 4, 10, 0));
        tarjetas.add(tarjeta("Ordenes abiertas", lblAbiertas, new Color(0x2E6FBA)));
        tarjetas.add(tarjeta("Refacciones bajo minimo", lblBajoMinimo, new Color(0xF2994A)));
        tarjetas.add(tarjeta("Equipos listos", lblListas, new Color(0x27AE60)));
        tarjetas.add(tarjeta("Ingresos del dia", lblIngresos, new Color(0x1B3A6B)));
        add(tarjetas, BorderLayout.NORTH);

        JTable tablaRecientes = new JTable(modeloRecientes);
        tablaRecientes.setRowHeight(22);
        JPanel panelRecientes = new JPanel(new BorderLayout());
        panelRecientes.setBorder(BorderFactory.createTitledBorder("Ordenes recientes"));
        panelRecientes.add(new JScrollPane(tablaRecientes), BorderLayout.CENTER);

        JList<String> listaAlertas = new JList<>(modeloAlertas);
        JPanel panelAlertas = new JPanel(new BorderLayout());
        panelAlertas.setBorder(BorderFactory.createTitledBorder("Alertas de inventario"));
        panelAlertas.add(new JScrollPane(listaAlertas), BorderLayout.CENTER);
        panelAlertas.setPreferredSize(new Dimension(230, 0));

        JPanel centro = new JPanel(new BorderLayout(10, 0));
        centro.add(panelRecientes, BorderLayout.CENTER);
        centro.add(panelAlertas, BorderLayout.EAST);
        add(centro, BorderLayout.CENTER);

        JButton btnRefrescar = new JButton("Actualizar", IconUtil.icono("refrescar.png"));
        btnRefrescar.addActionListener(e -> cargarDatos());
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.add(btnRefrescar);
        add(sur, BorderLayout.SOUTH);

        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));
    }

    private JPanel tarjeta(String titulo, JLabel valor, Color color) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTitulo.setForeground(new Color(0x5C6B7A));
        valor.setFont(new Font("SansSerif", Font.BOLD, 26));
        valor.setForeground(color);
        p.add(lblTitulo);
        p.add(valor);
        return p;
    }

    /** Vuelve a consultar la base de datos para refrescar los indicadores del tablero. */
    public void cargarDatos() {
        try {
            lblAbiertas.setText(String.valueOf(ordenController.contarAbiertas()));
            lblListas.setText(String.valueOf(ordenController.contarListas()));
            lblIngresos.setText(Formato.moneda(ordenController.ingresosDelDia()));

            List<Refaccion> bajoMinimo = refaccionController.listarBajoMinimo();
            lblBajoMinimo.setText(String.valueOf(bajoMinimo.size()));
            modeloAlertas.clear();
            for (Refaccion r : bajoMinimo) {
                modeloAlertas.addElement(r.getNombre() + "  (stock: " + r.getStockActual() + " / minimo: " + r.getStockMinimo() + ")");
            }

            modeloRecientes.setRowCount(0);
            List<OrdenServicio> recientes = ordenController.listarRecientes(8);
            for (OrdenServicio o : recientes) {
                modeloRecientes.addRow(new Object[]{
                        o.getFolio(),
                        o.getCliente() != null ? o.getCliente().getNombreCompleto() : "",
                        o.getEstado(),
                        o.getTipoEquipo() + " " + (o.getMarcaModelo() != null ? o.getMarcaModelo() : "")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar los datos del tablero:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
