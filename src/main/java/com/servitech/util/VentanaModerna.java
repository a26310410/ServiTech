package com.servitech.util;

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public final class VentanaModerna {
    private static final Color AZUL_MARINO = new Color(0x1B3A6B);
    private static final Color AZUL = new Color(0x2E6FBA);
    private static final Color ROJO = new Color(0xE05252);
    private static final int RADIO = 16;

    private VentanaModerna() { }

    public static void instalar(JFrame ventana) {
        ventana.setUndecorated(true);
        JComponent contenido = (JComponent) ventana.getContentPane();
        contenido.setOpaque(false);

        JPanel superficie = new JPanel(new BorderLayout());
        superficie.setOpaque(false);
        superficie.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        superficie.add(new BarraTitulo(ventana), BorderLayout.NORTH);
        superficie.add(contenido, BorderLayout.CENTER);
        ventana.setContentPane(superficie);
        ventana.setBackground(Color.WHITE);
        ventana.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { actualizarForma(ventana); }
            @Override public void componentMoved(ComponentEvent e) { actualizarForma(ventana); }
        });
        actualizarForma(ventana);
        if (ventana.isResizable()) instalarRedimensionado(ventana);
    }

    private static void actualizarForma(JFrame ventana) {
        if ((ventana.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
            try { ventana.setShape(null); } catch (UnsupportedOperationException ignored) { }
        } else if (ventana.getWidth() > 0 && ventana.getHeight() > 0) {
            try {
                ventana.setShape(new RoundRectangle2D.Double(0, 0,
                        ventana.getWidth(), ventana.getHeight(), RADIO, RADIO));
            } catch (UnsupportedOperationException ignored) { }
        }
    }

    private static class BarraTitulo extends JPanel {
        private final boolean redimensionable;
        private final java.util.Map<String, Runnable> acciones = new java.util.HashMap<>();
        private Point posicionArrastre;
        private String controlActivo;
        private JLabel titulo;

        private BarraTitulo(JFrame ventana) {
            redimensionable = ventana.isResizable();
            setOpaque(false);
            setLayout(null);
            titulo = new JLabel(ventana.getTitle(), SwingConstants.LEFT) {
                @Override protected void paintComponent(Graphics grafico) {
                    super.paintComponent(grafico);
                    Graphics2D g = (Graphics2D) grafico.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int y = Math.max(3, (getHeight() - 28) / 2);
                    dibujarControl(g, "minimizar", getWidth() - (redimensionable ? 94 : 64), y);
                    if (redimensionable) dibujarControl(g, "maximizar", getWidth() - 64, y);
                    dibujarControl(g, "cerrar", getWidth() - 34, y);
                    g.dispose();
                }
                private void dibujarControl(Graphics2D g, String tipo, int x, int y) {
                    if (tipo.equals(controlActivo)) {
                        g.setColor("cerrar".equals(tipo) ? ROJO : AZUL);
                        g.fillRoundRect(x + 1, y + 1, 28, 26, 9, 9);
                    }
                    Iconos.control(tipo, Color.WHITE).paintIcon(this, g, x + 7, y + 6);
                }
            };
            titulo.setOpaque(false);
            titulo.setForeground(Color.WHITE);
            titulo.setFont(new java.awt.Font("Segoe UI Symbol", java.awt.Font.PLAIN, 13));
            titulo.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            titulo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            add(titulo);

            acciones.put("minimizar", () -> ventana.setState(Frame.ICONIFIED));
            if (redimensionable) {
                acciones.put("maximizar", () -> {
                    int estado = ventana.getExtendedState();
                    ventana.setExtendedState((estado & Frame.MAXIMIZED_BOTH) == 0
                            ? Frame.MAXIMIZED_BOTH : Frame.NORMAL);
                });
            }
            acciones.put("cerrar", () -> ventana.dispatchEvent(
                    new WindowEvent(ventana, WindowEvent.WINDOW_CLOSING)));
            setPreferredSize(new Dimension(0, 36));

            MouseAdapter eventos = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (controlEn(posicion(e)) != null) return;
                    posicionArrastre = e.getLocationOnScreen();
                }
                @Override public void mouseDragged(MouseEvent e) {
                    if (posicionArrastre == null) return;
                    if ((ventana.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
                        ventana.setExtendedState(Frame.NORMAL);
                    }
                    Point actual = e.getLocationOnScreen();
                    Rectangle limites = ventana.getBounds();
                    ventana.setLocation(limites.x + actual.x - posicionArrastre.x,
                            limites.y + actual.y - posicionArrastre.y);
                    posicionArrastre = actual;
                }
                @Override public void mouseReleased(MouseEvent e) { posicionArrastre = null; }
                @Override public void mouseMoved(MouseEvent e) {
                    controlActivo = controlEn(posicion(e));
                    titulo.setToolTipText(controlActivo == null ? null : switch (controlActivo) {
                        case "minimizar" -> "Minimizar";
                        case "maximizar" -> "Maximizar";
                        default -> "Cerrar";
                    });
                    titulo.repaint();
                }
                @Override public void mouseClicked(MouseEvent e) {
                    String control = controlEn(posicion(e));
                    if (control != null) {
                        acciones.get(control).run();
                    } else if (e.getClickCount() == 2 && redimensionable) {
                        acciones.get("maximizar").run();
                    }
                }
            };
            addMouseListener(eventos);
            addMouseMotionListener(eventos);
            titulo.addMouseListener(eventos);
            titulo.addMouseMotionListener(eventos);
        }

        @Override public void doLayout() { titulo.setBounds(0, 0, getWidth(), getHeight()); }

        private Point posicion(MouseEvent e) {
            return SwingUtilities.convertPoint((java.awt.Component) e.getSource(), e.getPoint(), this);
        }

        private String controlEn(Point punto) {
            int y = Math.max(3, (getHeight() - 28) / 2);
            if (new Rectangle(getWidth() - 34, y, 30, 28).contains(punto)) return "cerrar";
            if (redimensionable && new Rectangle(getWidth() - 64, y, 30, 28).contains(punto)) return "maximizar";
            int xMin = redimensionable ? getWidth() - 94 : getWidth() - 64;
            return new Rectangle(xMin, y, 30, 28).contains(punto) ? "minimizar" : null;
        }

        @Override protected void paintComponent(Graphics grafico) {
            super.paintComponent(grafico);
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(AZUL_MARINO);
            g.fillRoundRect(0, 0, getWidth(), getHeight() + RADIO, RADIO, RADIO);
            g.fillRect(0, getHeight() - RADIO, getWidth(), RADIO);
            g.dispose();
        }
    }

    private static void instalarRedimensionado(JFrame ventana) {
        final int margen = 6;
        final int minimoAncho = 660;
        final int minimoAlto = 430;
        final int[] borde = {0};
        final Point[] inicio = {null};
        final Rectangle[] limites = {null};
        final AWTEventListener listener = evento -> {
            if (!(evento instanceof MouseEvent e) || !(e.getSource() instanceof java.awt.Component origen)
                    || SwingUtilities.getWindowAncestor(origen) != ventana) return;
            int x = e.getXOnScreen();
            int y = e.getYOnScreen();
            Rectangle r = ventana.getBounds();
            int actual = bordeEn(x, y, r, margen);
            if (e.getID() == MouseEvent.MOUSE_PRESSED && actual != 0) {
                borde[0] = actual;
                inicio[0] = new Point(x, y);
                limites[0] = new Rectangle(r);
                e.consume();
            } else if (e.getID() == MouseEvent.MOUSE_DRAGGED && borde[0] != 0) {
                int dx = x - inicio[0].x;
                int dy = y - inicio[0].y;
                Rectangle nuevo = new Rectangle(limites[0]);
                if ((borde[0] & 1) != 0) { nuevo.x += dx; nuevo.width -= dx; }
                if ((borde[0] & 2) != 0) nuevo.width += dx;
                if ((borde[0] & 4) != 0) { nuevo.y += dy; nuevo.height -= dy; }
                if ((borde[0] & 8) != 0) nuevo.height += dy;
                if (nuevo.width >= minimoAncho && nuevo.height >= minimoAlto) ventana.setBounds(nuevo);
                e.consume();
            } else if (e.getID() == MouseEvent.MOUSE_RELEASED && borde[0] != 0) {
                borde[0] = 0;
                inicio[0] = null;
                limites[0] = null;
                e.consume();
            } else if (e.getID() == MouseEvent.MOUSE_MOVED) {
                ventana.setCursor(Cursor.getPredefinedCursor(actual == 0 ? Cursor.DEFAULT_CURSOR : cursorPara(actual)));
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(listener,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
        ventana.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                Toolkit.getDefaultToolkit().removeAWTEventListener(listener);
            }
        });
    }

    private static int bordeEn(int x, int y, Rectangle r, int margen) {
        int borde = 0;
        if (x >= r.x && x <= r.x + margen) borde |= 1;
        else if (x <= r.x + r.width && x >= r.x + r.width - margen) borde |= 2;
        if (y >= r.y && y <= r.y + margen) borde |= 4;
        else if (y <= r.y + r.height && y >= r.y + r.height - margen) borde |= 8;
        return borde;
    }

    private static int cursorPara(int borde) {
        if (borde == 1 || borde == 2) return Cursor.E_RESIZE_CURSOR;
        if (borde == 4 || borde == 8) return Cursor.N_RESIZE_CURSOR;
        if (borde == (1 | 4) || borde == (2 | 8)) return Cursor.NW_RESIZE_CURSOR;
        return Cursor.NE_RESIZE_CURSOR;
    }
}
