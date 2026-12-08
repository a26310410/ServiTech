package com.servitech.vista;

import com.servitech.controlador.OrdenController;
import com.servitech.controlador.RefaccionController;
import com.servitech.modelo.OrdenServicio;
import com.servitech.modelo.Refaccion;
import com.servitech.modelo.Usuario;
import com.servitech.util.EventosSistema;
import com.servitech.util.EventosSistema.Tema;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import com.servitech.util.PanelRedondeado;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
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
    private JPanel panelRecientes;
    private JPanel panelAlertas;
    private JScrollPane scrollRecientes;
    private JTable tablaRecientes;

    public DashboardInternalFrame(MainFrame main, Usuario usuario) {
        super("Panel principal", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz(usuario);
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this, new Color(0xEEF3F9));

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                revalidate();
                repaint();
            }
        });

        cargarDatos();
        EventosSistema.suscribir(this, this::cargarDatos, Tema.ORDENES, Tema.INVENTARIO, Tema.CLIENTES);
    }

    private void construirInterfaz(Usuario usuario) {
        setSize(820, 500);
        setLayout(new BorderLayout(16, 16));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel tarjetas = new JPanel(new GridLayout(1, 4, 12, 0));
        tarjetas.setOpaque(false);
        tarjetas.add(tarjeta("Ordenes abiertas", lblAbiertas, new Color(0x2E6FBA)));
        tarjetas.add(tarjeta("Refacciones bajo minimo", lblBajoMinimo, new Color(0xF2994A)));
        tarjetas.add(tarjeta("Equipos listos", lblListas, new Color(0x27AE60)));
        tarjetas.add(tarjeta("Ingresos del dia", lblIngresos, new Color(0x1B3A6B)));
        add(tarjetas, BorderLayout.NORTH);

        tablaRecientes = new JTable(modeloRecientes);
        tablaRecientes.setRowHeight(32);
        tablaRecientes.setShowGrid(false);
        tablaRecientes.setShowVerticalLines(false);
        tablaRecientes.setIntercellSpacing(new Dimension(0, 0));
        tablaRecientes.getTableHeader().setBorder(BorderFactory.createEmptyBorder(0, 0, 1, 0));
        panelRecientes = new PanelRedondeado(Color.WHITE, 18);
        panelRecientes.setLayout(new BorderLayout(0, 10));
        panelRecientes.setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
        JLabel tituloRecientes = new JLabel("Ordenes recientes");
        tituloRecientes.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tituloRecientes.setForeground(new Color(0x1B3A6B));
        panelRecientes.add(tituloRecientes, BorderLayout.NORTH);
        scrollRecientes = new com.servitech.util.DesplazamientoRedondeado(tablaRecientes);
        scrollRecientes.setBorder(BorderFactory.createEmptyBorder());
        scrollRecientes.getViewport().setOpaque(false);
        scrollRecientes.setOpaque(false);
        scrollRecientes.setViewportBorder(BorderFactory.createEmptyBorder());
        tablaRecientes.setFillsViewportHeight(false);
        panelRecientes.add(scrollRecientes, BorderLayout.CENTER);

        JList<String> listaAlertas = new JList<>(modeloAlertas);
        panelAlertas = new PanelRedondeado(Color.WHITE, 18);
        panelAlertas.setLayout(new BorderLayout(0, 10));
        panelAlertas.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel tituloAlertas = new JLabel("Alertas de inventario");
        tituloAlertas.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tituloAlertas.setForeground(new Color(0x1B3A6B));
        panelAlertas.add(tituloAlertas, BorderLayout.NORTH);
        JScrollPane scrollAlertas = new com.servitech.util.DesplazamientoRedondeado(listaAlertas);
        scrollAlertas.setBorder(BorderFactory.createEmptyBorder());
        scrollAlertas.getViewport().setOpaque(false);
        scrollAlertas.setOpaque(false);
        panelAlertas.add(scrollAlertas, BorderLayout.CENTER);
        panelAlertas.setPreferredSize(new Dimension(230, 220));

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridx = 0;
        posicion.gridy = 0;
        posicion.weightx = 1;
        posicion.weighty = 0;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        posicion.anchor = GridBagConstraints.NORTHWEST;
        posicion.insets = new Insets(0, 0, 12, 0);
        centro.add(panelRecientes, posicion);
        posicion.gridx = 1;
        posicion.gridy = 0;
        posicion.weightx = 0;
        posicion.insets = new Insets(0, 12, 0, 0);
        posicion.fill = GridBagConstraints.VERTICAL;
        centro.add(panelAlertas, posicion);
        add(centro, BorderLayout.CENTER);

        JButton btnRefrescar = new com.servitech.util.BotonRedondeado("Actualizar", Iconos.archivo("refrescar.png"));
        btnRefrescar.addActionListener(e -> cargarDatos());
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.setOpaque(false);
        sur.add(btnRefrescar);
        add(sur, BorderLayout.SOUTH);

        Image icono = IconUtil.imagen("app_icon_32.png");
        if (icono != null) setFrameIcon(new ImageIcon(icono));
    }

    private JPanel tarjeta(String titulo, JLabel valor, Color color) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(Color.WHITE);
                dibujo.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                dibujo.dispose();
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTitulo.setForeground(new Color(0x5C6B7A));
        valor.setFont(new Font("SansSerif", Font.BOLD, 26));
        valor.setForeground(color);
        p.add(lblTitulo);
        p.add(Box.createVerticalStrut(5));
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
            int filasVisibles = Math.max(1, Math.min(8, modeloRecientes.getRowCount()));
            int alturaTabla = tablaAltura(filasVisibles);
            scrollRecientes.setPreferredSize(new Dimension(0, alturaTabla));
            scrollRecientes.setMaximumSize(new Dimension(Integer.MAX_VALUE, alturaTabla));
            panelRecientes.setPreferredSize(new Dimension(0, alturaTabla + 66));
            panelAlertas.setPreferredSize(new Dimension(230, alturaTabla + 66));
            revalidate();
            repaint();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar los datos del tablero:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int tablaAltura(int filas) {
        return 28 + filas * 32;
    }
}