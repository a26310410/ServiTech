package com.servitech.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicComboBoxUI;

public class SelectorRedondeadoUI extends BasicComboBoxUI {
    public static ComponentUI createUI(JComponent componente) {
        return new SelectorRedondeadoUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        comboBox.setOpaque(false);
        comboBox.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 4));
    }

    @Override
    protected javax.swing.ListCellRenderer<Object> createRenderer() {
        return new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> lista, Object valor,
                    int indice, boolean seleccionado, boolean foco) {
                java.awt.Component componente = super.getListCellRendererComponent(lista, valor, indice, seleccionado, foco);
                if (indice < 0) componente.setBackground(Color.WHITE);
                return componente;
            }
        };
    }

    @Override
    protected JButton createArrowButton() {
        JButton flecha = new JButton("⌄");
        flecha.setForeground(new Color(0x1B3A6B));
        flecha.setContentAreaFilled(false);
        flecha.setBorderPainted(false);
        flecha.setFocusPainted(false);
        return flecha;
    }

    @Override
    public void paint(Graphics grafico, JComponent componente) {
        Graphics2D g = (Graphics2D) grafico.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRoundRect(0, 0, componente.getWidth() - 1, componente.getHeight() - 1, 12, 12);
        g.setColor(new Color(0x5C6B7A));
        g.drawRoundRect(0, 0, componente.getWidth() - 1, componente.getHeight() - 1, 12, 12);
        g.dispose();
        super.paint(grafico, componente);
    }

    @Override
    public void paintCurrentValueBackground(Graphics grafico, Rectangle area, boolean tieneFoco) {
        grafico.setColor(Color.WHITE);
        grafico.fillRect(area.x, area.y, area.width, area.height);
    }

    @Override
    public void paintCurrentValue(Graphics grafico, Rectangle area, boolean tieneFoco) {
        javax.swing.ListCellRenderer<Object> renderizador = comboBox.getRenderer();
        java.awt.Component elemento = renderizador.getListCellRendererComponent(listBox,
                comboBox.getSelectedItem(), -1, false, false);
        elemento.setBackground(Color.WHITE);
        elemento.setForeground(new Color(0x1B3A6B));
        currentValuePane.paintComponent(grafico, elemento, comboBox,
                area.x, area.y, area.width, area.height, true);
    }
}
