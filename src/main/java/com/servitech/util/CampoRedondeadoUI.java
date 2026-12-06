package com.servitech.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicTextFieldUI;

public class CampoRedondeadoUI extends BasicTextFieldUI {
    public static ComponentUI createUI(JComponent componente) {
        return new CampoRedondeadoUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        getComponent().setOpaque(false);
        getComponent().setBorder(new EmptyBorder(7, 10, 7, 10));
    }

    @Override
    protected void paintSafely(Graphics grafico) {
        pintarFondo(grafico, getComponent());
        super.paintSafely(grafico);
    }

    static void pintarFondo(Graphics grafico, JComponent componente) {
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(componente.isEnabled() ? Color.WHITE : new Color(0xEEF3F9));
        g.fillRoundRect(0, 0, componente.getWidth() - 1, componente.getHeight() - 1, 12, 12);
        g.setColor(new Color(componente.hasFocus() ? 0x2E6FBA : 0x5C6B7A));
        g.drawRoundRect(0, 0, componente.getWidth() - 1, componente.getHeight() - 1, 12, 12);
        g.dispose();
    }
}
