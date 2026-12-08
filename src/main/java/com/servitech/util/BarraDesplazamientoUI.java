package com.servitech.util;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

public class BarraDesplazamientoUI extends BasicScrollBarUI {
    public static ComponentUI createUI(JComponent componente) {
        return new BarraDesplazamientoUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        scrollBarWidth = 9;
        scrollbar.setOpaque(false);
    }

    @Override
    protected JButton createDecreaseButton(int orientacion) {
        return botonSinEspacio();
    }

    @Override
    protected JButton createIncreaseButton(int orientacion) {
        return botonSinEspacio();
    }

    private JButton botonSinEspacio() {
        JButton boton = new JButton();
        boton.setPreferredSize(new Dimension(0, 0));
        boton.setFocusable(false);
        return boton;
    }

    @Override
    protected void paintTrack(Graphics grafico, JComponent componente, Rectangle area) {
        pintarBarra(grafico, area, new Color(0xEEF3F9));
    }

    @Override
    protected void paintThumb(Graphics grafico, JComponent componente, Rectangle area) {
        if (!componente.isEnabled()) return;
        pintarBarra(grafico, area, new Color(isThumbRollover() || isDragging ? 0x1B3A6B : 0x5C6B7A));
    }

    private void pintarBarra(Graphics grafico, Rectangle area, Color color) {
        // Deja margen en los extremos para que el panel no recorte las curvas.
        boolean vertical = scrollbar.getOrientation() == javax.swing.JScrollBar.VERTICAL;
        int margenX = vertical ? 2 : 4;
        int margenY = vertical ? 4 : 2;
        int ancho = area.width - 2 * margenX;
        int alto = area.height - 2 * margenY;
        if (ancho <= 0 || alto <= 0) return;
        int arco = Math.min(ancho, alto);
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.fillRoundRect(area.x + margenX, area.y + margenY, ancho, alto, arco, arco);
        g.dispose();
    }
}
