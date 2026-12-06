package com.servitech.util;

import java.awt.Graphics;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicPasswordFieldUI;

public class ContrasenaRedondeadaUI extends BasicPasswordFieldUI {
    public static ComponentUI createUI(JComponent componente) {
        return new ContrasenaRedondeadaUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        getComponent().setOpaque(false);
        getComponent().setBorder(new EmptyBorder(7, 10, 7, 10));
    }

    @Override
    protected void paintSafely(Graphics grafico) {
        CampoRedondeadoUI.pintarFondo(grafico, getComponent());
        super.paintSafely(grafico);
    }
}
