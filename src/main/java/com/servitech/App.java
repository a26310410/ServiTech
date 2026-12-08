package com.servitech;

import com.servitech.util.BordeRedondeado;
import com.servitech.vista.LoginFrame;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;
import javax.swing.Painter;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/** Punto de entrada de la aplicacion ServiTech Taller. */
public class App {
    public static void main(String[] args) {
        configurarInterfaz();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    public static void configurarInterfaz() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            javax.swing.Icon iconoOpcion = UIManager.getIcon("RadioButton.icon");
            for (UIManager.LookAndFeelInfo estilo : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(estilo.getName())) {
                    UIManager.setLookAndFeel(estilo.getClassName());
                    break;
                }
            }
            if (iconoOpcion != null) {
                UIManager.put("ServiTech.radioIcon", iconoOpcion);
            }
            UIManager.put("control", new ColorUIResource(0xEEF3F9));
            UIManager.put("nimbusBase", new ColorUIResource(0x1B3A6B));
            UIManager.put("nimbusBlueGrey", new ColorUIResource(0xEEF3F9));
            UIManager.put("nimbusFocus", new ColorUIResource(0x2E6FBA));
            UIManager.put("text", new ColorUIResource(0x1B3A6B));
            UIManager.put("nimbusDisabledText", new ColorUIResource(0x7B8A9E));
            UIManager.put("defaultFont", new FontUIResource("Segoe UI", java.awt.Font.PLAIN, 13));

            UIManager.put("TextFieldUI", "com.servitech.util.CampoRedondeadoUI");
            UIManager.put("PasswordFieldUI", "com.servitech.util.ContrasenaRedondeadaUI");

            ColorUIResource fondoSeleccionTexto = new ColorUIResource(0x1B3A6B);
            ColorUIResource textoSeleccionado = new ColorUIResource(Color.WHITE);
            for (String tipo : new String[]{"TextField", "PasswordField", "FormattedTextField", "TextArea"}) {
                UIManager.put(tipo + ".selectionBackground", fondoSeleccionTexto);
                UIManager.put(tipo + ".selectionForeground", textoSeleccionado);
                UIManager.put(tipo + "[Selected].textBackground", fondoSeleccionTexto);
                UIManager.put(tipo + "[Selected].textForeground", textoSeleccionado);
            }

            UIManager.put("ComboBoxUI", "com.servitech.util.SelectorRedondeadoUI");
            UIManager.put("ButtonUI", "com.servitech.util.BotonRedondeadoUI");
            UIManager.put("Button[Disabled].textForeground", new ColorUIResource(0x7B8A9E));
            UIManager.put("RadioButton[Disabled].textForeground", new ColorUIResource(0x7B8A9E));
            UIManager.put("CheckBox[Disabled].textForeground", new ColorUIResource(0x7B8A9E));

            UIManager.put("OptionPaneUI", "com.servitech.util.DialogoRedondeadoUI");
            UIManager.put("PopupMenuUI", "com.servitech.util.MenuRedondeadoUI");
            UIManager.put("MenuUI", "com.servitech.util.MenuPrincipalUI");
            UIManager.put("Menu.selectionForeground", new ColorUIResource(Color.WHITE));

            UIManager.put("Table.rowHeight", 32);
            UIManager.put("Table.alternateRowColor", new ColorUIResource(0xF5F8FC));
            UIManager.put("Table.showGrid", false);
            UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
            UIManager.put("Table.selectionBackground", new ColorUIResource(0xD5E4F7));
            UIManager.put("Table.selectionForeground", new ColorUIResource(0x1B3A6B));
            UIManager.put("TableHeader.font", new FontUIResource("Segoe UI", java.awt.Font.BOLD, 12));

            UIManager.put("List.selectionBackground", new ColorUIResource(0xD5E4F7));
            UIManager.put("List.selectionForeground", new ColorUIResource(0x1B3A6B));

            UIManager.put("TitledBorder.border", javax.swing.BorderFactory.createEmptyBorder(4, 0, 8, 0));
            UIManager.put("TitledBorder.titleColor", new ColorUIResource(0x1B3A6B));
            UIManager.put("TitledBorder.font", new FontUIResource("Segoe UI", java.awt.Font.BOLD, 13));
            UIManager.put("PopupMenu.border", new BordeRedondeado(new Color(0x5C6B7A), 14));
            UIManager.put("ScrollPane.border", javax.swing.BorderFactory.createEmptyBorder());
            UIManager.put("ScrollBarUI", "com.servitech.util.BarraDesplazamientoUI");

            Painter<JComponent> boton = (g, componente, ancho, alto) -> pintarBoton(g, componente, ancho, alto);
            for (String estado : new String[]{"Enabled", "MouseOver", "Pressed", "Focused", "Focused+MouseOver", "Focused+Pressed", "Default", "Default+Focused", "Default+MouseOver", "Default+Focused+MouseOver", "Default+Pressed", "Default+Focused+Pressed", "Disabled"}) {
                UIManager.put("Button[" + estado + "].backgroundPainter", boton);
                UIManager.put("Button[" + estado + "].borderPainter", (Painter<JComponent>) (g, componente, ancho, alto) -> { });
            }

            Painter<JComponent> campo = (g, componente, ancho, alto) -> pintarCampo(g, componente, ancho, alto);
            for (String tipo : new String[]{"TextField", "PasswordField", "FormattedTextField"}) {
                for (String estado : new String[]{"Enabled", "Focused", "Disabled"}) {
                    UIManager.put(tipo + "[" + estado + "].backgroundPainter", campo);
                    UIManager.put(tipo + "[" + estado + "].borderPainter", (Painter<JComponent>) (g, componente, ancho, alto) -> { });
                }
            }
            for (String estado : new String[]{"Enabled", "Focused", "MouseOver", "Pressed", "Disabled", "Focused+MouseOver", "Focused+Pressed"}) {
                UIManager.put("ComboBox[" + estado + "].backgroundPainter", campo);
            }

            Painter<JComponent> seleccionMenu = (g, componente, ancho, alto) -> {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0x1B3A6B));
                g.fillRoundRect(3, 1, ancho - 6, alto - 2, 10, 10);
            };
            for (String estado : new String[]{"MouseOver", "Selected", "Pressed"}) {
                UIManager.put("Menu[" + estado + "].backgroundPainter", seleccionMenu);
                UIManager.put("MenuItem[" + estado + "].backgroundPainter", seleccionMenu);
                UIManager.put("MenuItem[" + estado + "].textForeground", new ColorUIResource(Color.WHITE));
            }
            UIManager.put("MenuItem.selectionBackground", new ColorUIResource(0x1B3A6B));
            UIManager.put("MenuItem.selectionForeground", new ColorUIResource(Color.WHITE));
            UIManager.put("Button.contentMargins", new javax.swing.plaf.InsetsUIResource(8, 14, 8, 14));
            UIManager.put("TextField.contentMargins", new javax.swing.plaf.InsetsUIResource(7, 10, 7, 10));
            UIManager.put("PasswordField.contentMargins", new javax.swing.plaf.InsetsUIResource(7, 10, 7, 10));
        } catch (Exception ignored) {
            // si falla, se usa el Look and Feel por defecto de Swing
        }
    }

    private static void pintarBoton(Graphics2D g, JComponent componente, int ancho, int alto) {
        if (componente instanceof javax.swing.AbstractButton boton && !boton.isContentAreaFilled()) {
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (!componente.isEnabled()) {
            g.setColor(new Color(0xDCE4EE));
            g.fillRoundRect(0, 0, ancho - 1, alto - 1, 12, 12);
            g.setColor(new Color(0xC5D1E0));
            g.drawRoundRect(0, 0, ancho - 1, alto - 1, 12, 12);
            return;
        }

        Color fondo = componente.getBackground();
        if (fondo == null || fondo instanceof javax.swing.plaf.UIResource) {
            fondo = Color.WHITE;
        }
        g.setColor(fondo);
        g.fillRoundRect(0, 0, ancho - 1, alto - 1, 12, 12);
        if (Color.WHITE.equals(fondo)) {
            g.setColor(new Color(0xC5D1E0));
            g.drawRoundRect(0, 0, ancho - 1, alto - 1, 12, 12);
        }
    }

    private static void pintarCampo(Graphics2D g, JComponent componente, int ancho, int alto) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(componente.isEnabled() ? Color.WHITE : new Color(0xE1E8F2));
        g.fillRoundRect(0, 0, ancho - 1, alto - 1, 10, 10);
        g.setColor(new Color(componente.hasFocus() ? 0x2E6FBA : 0xC5D1E0));
        g.drawRoundRect(0, 0, ancho - 1, alto - 1, 10, 10);
    }
}