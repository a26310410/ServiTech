package com.servitech.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

public class PanelRedondeado extends JPanel {
    private final Color color;
    private final int radio;

    public PanelRedondeado(Color color, int radio) {
        this.color = color;
        this.radio = radio;
        setOpaque(false);
    }

    public PanelRedondeado(Color color, int radio, java.awt.LayoutManager distribucion) {
        this(color, radio);
        setLayout(distribucion);
    }

    @Override
    protected void paintComponent(Graphics grafico) {
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), radio, radio);
        g.dispose();
        super.paintComponent(grafico);
    }
}
