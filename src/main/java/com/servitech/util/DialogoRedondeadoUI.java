package com.servitech.util;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.BorderFactory;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicOptionPaneUI;

public class DialogoRedondeadoUI extends BasicOptionPaneUI {
    public static ComponentUI createUI(JComponent componente) {
        return new DialogoRedondeadoUI();
    }

    @Override
    public void installUI(JComponent componente) {
        super.installUI(componente);
        componente.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
    }

    @Override
    protected Container createButtonArea() {
        Container area = super.createButtonArea();
        if (area instanceof JComponent componente) {
            componente.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        }
        return area;
    }

    @Override
    protected void addButtonComponents(Container contenedor, Object[] botones, int inicial) {
        super.addButtonComponents(contenedor, botones, inicial);
        for (int i = 0; i < contenedor.getComponentCount(); i++) {
            Component componente = contenedor.getComponent(i);
            if (componente instanceof JButton original && !(original instanceof BotonRedondeado)) {
                BotonRedondeado reemplazo = new BotonRedondeado(original.getText(), original.getIcon());
                reemplazo.setEnabled(original.isEnabled());
                reemplazo.setMnemonic(original.getMnemonic());
                reemplazo.setToolTipText(original.getToolTipText());
                for (ActionListener accion : original.getActionListeners()) reemplazo.addActionListener(accion);
                if (initialFocusComponent == original) initialFocusComponent = reemplazo;
                contenedor.remove(i);
                contenedor.add(reemplazo, i);
            }
        }
    }
}
