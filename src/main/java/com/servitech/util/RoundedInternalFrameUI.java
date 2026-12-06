package com.servitech.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class RoundedInternalFrameUI extends BasicInternalFrameUI {
    public RoundedInternalFrameUI(JInternalFrame frame) {
        super(frame);
    }

    @Override
    protected JComponent createNorthPane(JInternalFrame ventana) {
        return new TitlePane();
    }

    private class TitlePane extends JPanel {
        private TitlePane() {
            setOpaque(false);
            setLayout(new BorderLayout());
            JLabel titulo = new JLabel(frame.getTitle());
            titulo.setForeground(Color.WHITE);
            titulo.setFont(new Font("Segoe UI", Font.BOLD, 13));
            titulo.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 8));
            add(titulo, BorderLayout.CENTER);

            JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));
            controles.setOpaque(false);
            if (frame.isIconifiable()) {
                controles.add(new Control("minimizar", false, () -> {
                    try { frame.setIcon(true); } catch (java.beans.PropertyVetoException ignored) { }
                }));
            }
            if (frame.isMaximizable()) {
                controles.add(new Control("maximizar", false, () -> {
                    try { frame.setMaximum(!frame.isMaximum()); } catch (java.beans.PropertyVetoException ignored) { }
                }));
            }
            if (frame.isClosable()) {
                controles.add(new Control("cerrar", true, frame::doDefaultCloseAction));
            }
            add(controles, BorderLayout.EAST);
            setPreferredSize(new Dimension(0, 40));
        }

        @Override
        protected void paintComponent(Graphics grafico) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x1B3A6B));
            g.fillRoundRect(0, 0, getWidth(), getHeight() + 12, 18, 18);
            g.fillRect(0, getHeight() - 12, getWidth(), 12);
            g.dispose();
            super.paintComponent(grafico);
        }
    }

    private static class Control extends JButton {
        private final boolean cerrar;
        private boolean hover;

        private Control(String tipo, boolean cerrar, Runnable accion) {
            this.cerrar = cerrar;
            setPreferredSize(new Dimension(28, 28));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setIcon(Iconos.control(tipo, Color.WHITE));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> accion.run());
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics grafico) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (hover) {
                g.setColor(cerrar ? new Color(0xE05252) : new Color(0x2E6FBA));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g.dispose();
            super.paintComponent(grafico);
        }
    }

    public static void redondearContenido(JInternalFrame ventana) {
        redondearContenido(ventana, Color.WHITE);
    }

    public static void redondearContenido(JInternalFrame ventana, Color fondo) {
        javax.swing.JComponent contenido = (javax.swing.JComponent) ventana.getContentPane();
        ajustarTablas(contenido);
        contenido.setOpaque(false);
        PanelRedondeado superficie = new PanelRedondeado(fondo, 18);
        superficie.setLayout(new BorderLayout());
        superficie.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
        superficie.add(contenido, BorderLayout.CENTER);
        ventana.setContentPane(superficie);
        ventana.setBorder(BorderFactory.createEmptyBorder());
    }

    private static void ajustarTablas(java.awt.Container contenedor) {
        for (java.awt.Component componente : contenedor.getComponents()) {
            if (componente instanceof javax.swing.JTable tabla
                    && (tabla.getDefaultRenderer(Object.class) instanceof javax.swing.plaf.UIResource
                    || tabla.getDefaultRenderer(Object.class).getClass().getName().startsWith("javax.swing."))) {
                tabla.setDefaultRenderer(Object.class, new CeldaTabla());
            }
            if (componente instanceof java.awt.Container interior) ajustarTablas(interior);
        }
    }
}
