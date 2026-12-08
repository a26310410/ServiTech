package com.servitech.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.FontMetrics;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;

public class BotonRedondeadoUI extends BasicButtonUI {
    public static ComponentUI createUI(JComponent componente) {
        return new BotonRedondeadoUI();
    }

    @Override
    protected void installDefaults(AbstractButton boton) {
        super.installDefaults(boton);
        boton.setOpaque(false);
        if (boton.getMargin() == null || boton.getMargin() instanceof UIResource) {
            boton.setMargin(new javax.swing.plaf.InsetsUIResource(8, 14, 8, 14));
        }
        if (boton.isContentAreaFilled()) {
            boton.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
            boton.setBorderPainted(true);
        }
        // Swing/Nimbus genera iconos desaturados para botones deshabilitados.
        // Conservamos el icono original; Iconos elige blanco sobre fondos de color.
        if (boton.getIcon() != null) {
            boton.setDisabledIcon(boton.getIcon());
        }
    }

    @Override
    public void update(Graphics grafico, JComponent componente) {
        AbstractButton boton = (AbstractButton) componente;
        if (boton.isContentAreaFilled()) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color color = boton.getBackground();
            if (color == null || color instanceof UIResource) color = Color.WHITE;
            g.setColor(color);
            g.fillRoundRect(0, 0, boton.getWidth() - 1, boton.getHeight() - 1, 12, 12);
            g.dispose();
        }
        paint(grafico, componente);
    }

    @Override
    protected void paintFocus(Graphics grafico, AbstractButton boton, Rectangle vista,
            Rectangle texto, Rectangle icono) {
    }

    @Override
    protected void paintText(Graphics grafico, javax.swing.JComponent componente,
            Rectangle texto, String etiqueta) {
        AbstractButton boton = (AbstractButton) componente;
        if (!tieneFondoDeColor(boton)) {
            super.paintText(grafico, componente, texto, etiqueta);
            return;
        }
        Color anterior = grafico.getColor();
        grafico.setColor(Color.WHITE);
        FontMetrics metricas = grafico.getFontMetrics(boton.getFont());
        int desplazamiento = getTextShiftOffset();
        BasicGraphicsUtils.drawStringUnderlineCharAt(grafico, etiqueta,
                boton.getDisplayedMnemonicIndex(), texto.x + desplazamiento,
                texto.y + metricas.getAscent() + desplazamiento);
        grafico.setColor(anterior);
    }

    static boolean tieneFondoDeColor(AbstractButton boton) {
        if (!boton.isContentAreaFilled() || boton.getBackground() == null) return false;
        Color fondo = boton.getBackground();
        int max = Math.max(fondo.getRed(), Math.max(fondo.getGreen(), fondo.getBlue()));
        int min = Math.min(fondo.getRed(), Math.min(fondo.getGreen(), fondo.getBlue()));
        return max - min > 35 && (0.299 * fondo.getRed() + 0.587 * fondo.getGreen()
                + 0.114 * fondo.getBlue()) < 205;
    }
}
