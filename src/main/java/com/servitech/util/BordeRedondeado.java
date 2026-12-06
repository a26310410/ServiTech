package com.servitech.util;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.border.AbstractBorder;

public class BordeRedondeado extends AbstractBorder {
    private final Color color;
    private final int radio;

    public BordeRedondeado(Color color, int radio) {
        this.color = color;
        this.radio = radio;
    }

    @Override
    public void paintBorder(Component componente, Graphics grafico, int x, int y, int ancho, int alto) {
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.draw(new RoundRectangle2D.Float(x, y, ancho - 1, alto - 1, radio, radio));
        g.dispose();
    }

    @Override
    public Insets getBorderInsets(Component componente) {
        return new Insets(6, 12, 6, 12);
    }

    @Override
    public Insets getBorderInsets(Component componente, Insets insets) {
        insets.set(6, 12, 6, 12);
        return insets;
    }
}
