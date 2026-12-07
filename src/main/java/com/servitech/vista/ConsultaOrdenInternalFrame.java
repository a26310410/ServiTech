package com.servitech.vista;

import com.servitech.controlador.OrdenController;
import com.servitech.modelo.HistorialEstado;
import com.servitech.modelo.OrdenServicio;
import com.servitech.util.Formato;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import com.servitech.util.PilaHistorialEstados;
import java.awt.*;
import java.awt.event.*;
import java.util.Iterator;
import javax.swing.*;

/**
 * 3.5 Consulta y seguimiento de orden por folio.
 * Localiza una orden por folio (RQF08) y muestra su linea de tiempo usando
 * la ESTRUCTURA DE DATOS "Pila" (el estado mas reciente queda hasta arriba).
 * Desde aqui se autoriza/rechaza el presupuesto (RQF09, RQF10) y se puede
 * deshacer el ultimo cambio de estado registrado.
 */
public class ConsultaOrdenInternalFrame extends JInternalFrame {

    private final OrdenController ordenController = new OrdenController();
    private final PilaHistorialEstados pilaHistorial = new PilaHistorialEstados();

    private final JTextField txtFolio = new JTextField();
    private final JLabel lblCliente = new JLabel("-");
    private final JLabel lblEquipo = new JLabel("-");
    private final JLabel lblFalla = new JLabel("-");
    private final JLabel lblFechaIngreso = new JLabel("-");
    private final JLabel lblEstadoActual = new JLabel("-");
    private final DefaultListModel<String> modeloLinea = new DefaultListModel<>();
    private final JList<String> listaLinea = new JList<>(modeloLinea);
    private final JLabel lblCosto = new JLabel("-");

    private OrdenServicio ordenActual;

    public ConsultaOrdenInternalFrame(MainFrame main) {
        super("Consultar orden por folio", true, true, true, true);
        setUI(new com.servitech.util.RoundedInternalFrameUI(this));
        construirInterfaz();
        com.servitech.util.RoundedInternalFrameUI.redondearContenido(this);
    }

    private void construirInterfaz() {
        setSize(780, 520);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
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
        add(panelBusqueda, BorderLayout.NORTH);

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
        JButton btnDeshacer = new com.servitech.util.BotonRedondeado("Deshacer ultimo cambio de estado");
        btnDeshacer.addActionListener(e -> deshacerUltimoCambio());
        panelLinea.add(btnDeshacer, BorderLayout.SOUTH);
        centro.add(panelLinea);

        add(centro, BorderLayout.CENTER);

        JPanel panelAutorizacion = new com.servitech.util.PanelRedondeado(new Color(0xEEF3F9), 18, new BorderLayout());
        panelAutorizacion.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10), BorderFactory.createTitledBorder("Autorizacion del presupuesto")));
        JButton btnAutorizar = new com.servitech.util.BotonRedondeado("Autorizar reparacion");
        btnAutorizar.setBackground(new Color(0x27AE60));
        btnAutorizar.setForeground(Color.WHITE);
        btnAutorizar.setOpaque(true);
        btnAutorizar.setBorderPainted(false);
        btnAutorizar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnAutorizar.addActionListener(e -> autorizarORechazar(true));
        JButton btnRechazar = new com.servitech.util.BotonRedondeado("Rechazar (cobrar cuota)");
        btnRechazar.setBackground(new Color(0xE05252));
        btnRechazar.setForeground(Color.WHITE);
        btnRechazar.setOpaque(true);
        btnRechazar.setBorderPainted(false);
        btnRechazar.setFont(new Font("SansSerif", Font.BOLD, 13));
        
        btnRechazar.addActionListener(e -> autorizarORechazar(false));
        JPanel botonesAutorizacion = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        botonesAutorizacion.setOpaque(false);
        botonesAutorizacion.add(btnAutorizar);
        botonesAutorizacion.add(btnRechazar);
        panelAutorizacion.add(botonesAutorizacion, BorderLayout.CENTER);
        add(panelAutorizacion, BorderLayout.SOUTH);
    }

    private void buscarOrden() {
        String folio = txtFolio.getText().trim().toUpperCase();
        if (folio.isEmpty()) return;
        try {
            ordenActual = ordenController.buscarPorFolio(folio);
            if (ordenActual == null) {
                JOptionPane.showMessageDialog(this, "No se encontro ninguna orden con el folio " + folio,
                        "Sin resultados", JOptionPane.WARNING_MESSAGE);
                return;
            }
            mostrarOrden();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al buscar la orden:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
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
            // La pila ya tiene el mas reciente hasta arriba; se recorre tal cual (LIFO).
            Iterator<HistorialEstado> it = pilaHistorial.obtenerPila().iterator();
            while (it.hasNext()) {
                HistorialEstado h = it.next();
                modeloLinea.addElement(Formato.fechaHora(h.getFechaCambio()) + "  ->  " + h.getEstado());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar el historial:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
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
            JOptionPane.showMessageDialog(this,
                    autoriza ? "Reparacion autorizada. La orden pasa a En reparacion."
                             : "Reparacion rechazada. Se aplico la cuota de revision.",
                    "Actualizado", JOptionPane.INFORMATION_MESSAGE);
            mostrarOrden();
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
            JOptionPane.showMessageDialog(this, "Se deshizo el ultimo cambio de estado.",
                    "Listo", JOptionPane.INFORMATION_MESSAGE);
            mostrarOrden();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No disponible", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo deshacer el cambio:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

