package com.servitech.util;

import java.awt.Color;
import java.awt.Component;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

public class CeldaTabla extends DefaultTableCellRenderer.UIResource {
    @Override
    public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionado,
            boolean foco, int fila, int columna) {
        Component componente = super.getTableCellRendererComponent(tabla, valor, seleccionado, foco, fila, columna);
        if (!seleccionado) {
            componente.setBackground(fila % 2 == 0 ? Color.WHITE : new Color(0xEEF3F9));
            componente.setForeground(new Color(0x1B3A6B));
        } else {
            componente.setBackground(new Color(0x2E6FBA));
            componente.setForeground(Color.WHITE);
        }
        return componente;
    }
}
