package com.servitech.util;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;
import javax.swing.AbstractButton;
import javax.swing.JMenuItem;

public final class Iconos {
    private Iconos() { }

    public static Icon archivo(String nombre) {
        String tipo = nombre.replace(".png", "");
        return new Dibujo(tipo, new Color(0x1B3A6B), 18);
    }
    public static Icon logoTaller(int lado) {
    return new Dibujo("logo_taller", Color.WHITE, lado);
}

    public static Icon control(String tipo, Color color) {
        return new Dibujo(tipo, color, 16);
    }

    private static class Dibujo implements Icon {
        private final String tipo;
        private final Color color;
        private final int lado;

        private Dibujo(String tipo, Color color, int lado) {
            this.tipo = tipo;
            this.color = color;
            this.lado = lado;
        }

        @Override public int getIconWidth() { return lado; }
        @Override public int getIconHeight() { return lado; }

        @Override
        public void paintIcon(Component componente, Graphics grafico, int x, int y) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.translate(x, y);
            g.scale(lado / 20.0, lado / 20.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean botonDeColor = componente instanceof AbstractButton boton
                    && BotonRedondeadoUI.tieneFondoDeColor(boton);
            boolean seleccionado = componente instanceof JMenuItem item
                    && (item.getModel().isArmed() || item.getModel().isRollover() || item.getModel().isSelected());
            g.setColor(seleccionado || botonDeColor ? Color.WHITE : color);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (tipo) {
                case "app_icon_32" -> {
                    g.fillRoundRect(1, 1, 18, 18, 5, 5);
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Ellipse2D.Double(5, 5, 5, 5));
                    g.drawLine(9, 9, 15, 15);
                    g.drawLine(13, 13, 16, 12);
                    g.drawLine(15, 15, 14, 18);
                }
                case "minimizar" -> g.drawLine(5, 10, 15, 10);
                case "maximizar" -> g.drawRoundRect(5, 5, 10, 10, 2, 2);
                case "restaurar" -> {
                    g.drawRoundRect(4, 7, 9, 9, 2, 2);
                    g.drawLine(7, 4, 16, 4);
                    g.drawLine(16, 4, 16, 13);
                    g.drawLine(16, 13, 13, 13);
                }
                case "cerrar" -> { g.drawLine(6, 6, 14, 14); g.drawLine(14, 6, 6, 14); }
                case "buscar" -> { g.draw(new Ellipse2D.Double(3, 3, 10, 10)); g.drawLine(11, 11, 17, 17); }
                case "usuario" -> { g.draw(new Ellipse2D.Double(7, 3, 6, 6)); g.draw(new RoundRectangle2D.Double(3, 11, 14, 7, 4, 4)); }
                case "orden" -> { g.drawRoundRect(4, 2, 12, 16, 2, 2); g.drawLine(7, 7, 13, 7); g.drawLine(7, 10, 13, 10); g.drawLine(7, 13, 11, 13); }
                case "cobro" -> { g.drawRoundRect(2, 5, 16, 11, 3, 3); g.drawLine(3, 9, 17, 9); g.drawLine(6, 13, 9, 13); }
                case "diagnostico" -> { g.draw(new Ellipse2D.Double(3, 3, 8, 8)); g.drawLine(9, 10, 17, 18); g.drawLine(13, 14, 16, 11); }
                case "inventario" -> { g.drawLine(2, 6, 10, 2); g.drawLine(10, 2, 18, 6); g.drawLine(2, 6, 10, 10); g.drawLine(18, 6, 10, 10); g.drawLine(2, 6, 2, 15); g.drawLine(18, 6, 18, 15); g.drawLine(2, 15, 10, 19); g.drawLine(18, 15, 10, 19); g.drawLine(10, 10, 10, 19); }
                case "agregar" -> { g.draw(new Ellipse2D.Double(2, 2, 16, 16)); g.drawLine(10, 6, 10, 14); g.drawLine(6, 10, 14, 10); }
                case "guardar" -> { g.drawRoundRect(3, 2, 14, 16, 2, 2); g.drawLine(6, 2, 6, 7); g.drawLine(14, 2, 14, 7); g.drawRoundRect(6, 11, 8, 5, 1, 1); }
                case "eliminar" -> { g.drawLine(4, 5, 16, 5); g.drawLine(7, 5, 7, 3); g.drawLine(13, 5, 13, 3); g.drawRoundRect(5, 6, 10, 11, 2, 2); g.drawLine(8, 9, 8, 14); g.drawLine(12, 9, 12, 14); }
                case "refrescar" -> { g.drawArc(3, 3, 14, 14, 45, 250); g.drawLine(14, 3, 17, 4); g.drawLine(17, 4, 16, 8); g.drawArc(3, 3, 14, 14, 225, 250); g.drawLine(6, 17, 3, 16); g.drawLine(3, 16, 4, 12); }
                case "salir" -> { g.drawRoundRect(2, 3, 8, 14, 2, 2); g.drawLine(7, 10, 18, 10); g.drawLine(14, 6, 18, 10); g.drawLine(14, 14, 18, 10); }
                case "logo_taller" -> {
                // Insignia circular en azul medio
                g.setColor(new Color(0x2E6FBA));
                g.fill(new Ellipse2D.Double(0.5, 0.5, 19, 19));
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Ellipse2D.Double(0.5, 0.5, 19, 19));
                // Llave de tuerca en diagonal
                g.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(6, 15, 13, 8);
                g.draw(new Ellipse2D.Double(4.2, 13.2, 3.6, 3.6));
                g.draw(new Ellipse2D.Double(11.2, 4.2, 3.6, 3.6));
                // Chispa (lo "electronico" del taller)
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(14, 10, 11, 13);
                g.drawLine(11, 13, 13, 13);
                g.drawLine(13, 13, 10, 16);
                }
                
                default -> g.drawRoundRect(4, 4, 12, 12, 4, 4);
            }
            g.dispose();
        }
    }
}
