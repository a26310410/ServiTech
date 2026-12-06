package com.servitech.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPopupMenu;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;

public class MenuRedondeadoUI extends BasicPopupMenuUI {
    public static ComponentUI createUI(JComponent componente) {
        return new MenuRedondeadoUI();
    }

    @Override
    public void installUI(JComponent componente) {
        super.installUI(componente);
        JPopupMenu menu = (JPopupMenu) componente;
        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
    }

    @Override
    public void paint(Graphics grafico, JComponent componente) {
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRoundRect(0, 0, componente.getWidth(), componente.getHeight(), 16, 16);
        g.setColor(new Color(0x5C6B7A));
        g.drawRoundRect(0, 0, componente.getWidth() - 1, componente.getHeight() - 1, 16, 16);
        g.dispose();
    }
}
