package com.servitech.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.plaf.basic.BasicDesktopIconUI;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class RoundedInternalFrameUI extends BasicInternalFrameUI {

    public RoundedInternalFrameUI(JInternalFrame frame) {
        super(frame);
    }

    @Override
    public void installUI(JComponent componente) {
        super.installUI(componente);
        frame.getDesktopIcon().setUI(new IconoMinimizadoUI());
    }

    private static class IconoMinimizadoUI extends BasicDesktopIconUI {
        @Override
        protected void installComponents() {
            JPanel barra = new JPanel(new BorderLayout(4, 0));
            barra.setBackground(new Color(0x1B3A6B));
            barra.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 4));
            JLabel titulo = new JLabel(frame.getTitle());
            titulo.setForeground(Color.WHITE);
            titulo.setToolTipText(frame.getTitle());
            barra.add(titulo, BorderLayout.CENTER);

            JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
            controles.setOpaque(false);
            Control restaurar = new Control("restaurar", false, () -> {
                try {
                    frame.setIcon(false);
                    frame.setSelected(true);
                    frame.toFront();
                } catch (java.beans.PropertyVetoException ignored) { }
            });
            restaurar.setToolTipText("Restaurar ventana");
            controles.add(restaurar);
            if (frame.isClosable()) {
                Control cerrar = new Control("cerrar", true, frame::doDefaultCloseAction);
                cerrar.setToolTipText("Cerrar ventana");
                controles.add(cerrar);
            }
            barra.add(controles, BorderLayout.EAST);
            iconPane = barra;
            desktopIcon.setBorder(BorderFactory.createEmptyBorder());
            desktopIcon.setLayout(new BorderLayout());
            desktopIcon.add(iconPane, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredSize(JComponent componente) {
            return new Dimension(235, 34);
        }

        @Override
        public Dimension getMinimumSize(JComponent componente) {
            return getPreferredSize(componente);
        }
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        frame.setOpaque(false);
        frame.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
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
            titulo.setBorder(
                    BorderFactory.createEmptyBorder(0, 16, 0, 8)
            );

            add(titulo, BorderLayout.CENTER);

            JPanel controles = new JPanel(
                    new FlowLayout(FlowLayout.RIGHT, 5, 5)
            );
            controles.setOpaque(false);

            if (frame.isIconifiable()) {
                controles.add(new Control("minimizar", false, () -> {
                    try {
                        frame.setIcon(true);
                    } catch (java.beans.PropertyVetoException ignored) {
                    }
                }));
            }

            if (frame.isMaximizable()) {
                controles.add(new Control("maximizar", false, () -> {
                    try {
                        frame.setMaximum(!frame.isMaximum());
                    } catch (java.beans.PropertyVetoException ignored) {
                    }
                }));
            }

            if (frame.isClosable()) {
                controles.add(new Control(
                        "cerrar", true, frame::doDefaultCloseAction
                ));
            }

            add(controles, BorderLayout.EAST);

            setPreferredSize(new Dimension(0, 40));

            // Permitir arrastrar desde la barra y el titulo.
            instalarArrastre(titulo);
        }

        private void instalarArrastre(JLabel titulo) {

            MouseAdapter arrastre = new MouseAdapter() {

                private Point posicionInicial;
                private Point ventanaInicial;

                @Override
                public void mousePressed(MouseEvent e) {

                    if (frame.isMaximum()) {
                        return;
                    }

                    posicionInicial = e.getLocationOnScreen();
                    ventanaInicial = frame.getLocation();
                }

                @Override
                public void mouseDragged(MouseEvent e) {

                    if (posicionInicial == null
                            || ventanaInicial == null
                            || frame.isMaximum()) {
                        return;
                    }

                    Point actual = e.getLocationOnScreen();

                    int x = ventanaInicial.x
                            + actual.x - posicionInicial.x;

                    int y = ventanaInicial.y
                            + actual.y - posicionInicial.y;

                    frame.setLocation(x, y);
                }
            };

            addMouseListener(arrastre);
            addMouseMotionListener(arrastre);

            titulo.addMouseListener(arrastre);
            titulo.addMouseMotionListener(arrastre);
        }

        @Override
        protected void paintComponent(Graphics grafico) {

            Graphics2D g = (Graphics2D) grafico.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g.setColor(new Color(0x1B3A6B));

            g.fillRoundRect(
                    0, 0, getWidth(), getHeight() + 12, 18, 18
            );

            g.fillRect(
                    0, getHeight() - 12, getWidth(), 12
            );

            g.dispose();

            super.paintComponent(grafico);
        }
    }

    private static class Control extends JButton {

        private final boolean cerrar;
        private boolean hover;

        private Control(String tipo, boolean cerrar, Runnable accion) {

            this.cerrar = cerrar;
            String nombreAccesible = switch (tipo) {
                case "minimizar" -> "minimizar";
                case "maximizar" -> "maximizar";
                case "restaurar" -> "restaurar";
                default -> "cerrar";
            };
            getAccessibleContext().setAccessibleName(nombreAccesible);

            setPreferredSize(new Dimension(28, 28));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);

            setIcon(Iconos.control(tipo, Color.WHITE));

            setCursor(Cursor.getPredefinedCursor(
                    Cursor.HAND_CURSOR
            ));

            addActionListener(e -> accion.run());

            addMouseListener(new MouseAdapter() {

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics grafico) {

            Graphics2D g = (Graphics2D) grafico.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            if (hover) {

                g.setColor(
                        cerrar
                                ? new Color(0xE05252)
                                : new Color(0x2E6FBA)
                );

                g.fillRoundRect(
                        0, 0, getWidth(), getHeight(), 10, 10
                );
            }

            g.dispose();

            super.paintComponent(grafico);
        }
    }

    public static void redondearContenido(JInternalFrame ventana) {
        redondearContenido(ventana, Color.WHITE);
    }

    public static void redondearContenido(
            JInternalFrame ventana, Color fondo) {

        javax.swing.JComponent contenido =
                (javax.swing.JComponent) ventana.getContentPane();

        ajustarTablas(contenido);

        contenido.setOpaque(false);

        PanelRedondeado superficie =
                new PanelRedondeado(fondo, 18);

        superficie.setLayout(new BorderLayout());

        superficie.setBorder(
                BorderFactory.createEmptyBorder(4, 6, 6, 6)
        );

        superficie.add(contenido, BorderLayout.CENTER);

        ventana.setContentPane(superficie);
    }

    private static void ajustarTablas(
            java.awt.Container contenedor) {

        for (java.awt.Component componente :
                contenedor.getComponents()) {

            if (componente instanceof javax.swing.JTable tabla
                    && (tabla.getDefaultRenderer(Object.class)
                    instanceof javax.swing.plaf.UIResource
                    || tabla.getDefaultRenderer(Object.class)
                    .getClass().getName().startsWith("javax.swing."))) {

                tabla.setDefaultRenderer(
                        Object.class, new CeldaTabla()
                );
            }

            if (componente instanceof java.awt.Container interior) {
                ajustarTablas(interior);
            }
        }
    }
}
