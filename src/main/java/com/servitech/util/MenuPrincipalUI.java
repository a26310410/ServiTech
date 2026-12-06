package com.servitech.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicMenuUI;

public class MenuPrincipalUI extends BasicMenuUI {
    public static ComponentUI createUI(JComponent componente) {
        return new MenuPrincipalUI();
    }

    @Override
    protected void paintBackground(Graphics grafico, JMenuItem menu, Color fondo) {
        if (menu.isSelected() || menu.getModel().isRollover()) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x1B3A6B));
            g.fillRoundRect(1, 1, menu.getWidth() - 2, menu.getHeight() - 2, 10, 10);
            g.dispose();
        }
    }
}
