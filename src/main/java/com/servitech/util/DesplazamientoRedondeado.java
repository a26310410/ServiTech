package com.servitech.util;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JScrollPane;

public class DesplazamientoRedondeado extends JScrollPane {
    public DesplazamientoRedondeado(Component contenido) {
        super(contenido);
        setBorder(BorderFactory.createEmptyBorder());
        setViewportBorder(BorderFactory.createEmptyBorder());
        setOpaque(false);
    }

    @Override
    public void paint(Graphics grafico) {
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.clip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
        super.paint(g);
        g.dispose();
    }
}
