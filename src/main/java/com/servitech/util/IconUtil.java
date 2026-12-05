package com.servitech.util;

import java.awt.*;
import java.net.URL;
import javax.swing.ImageIcon;

/** Utilidad para cargar los iconos e imagenes de /resources/icons desde el classpath. */
public class IconUtil {

    private IconUtil() { }

    public static ImageIcon icono(String nombreArchivo) {
        URL url = IconUtil.class.getResource("/icons/" + nombreArchivo);
        if (url == null) return null;
        return new ImageIcon(url);
    }

    public static Image imagen(String nombreArchivo) {
        ImageIcon ic = icono(nombreArchivo);
        return ic == null ? null : ic.getImage();
    }

    /** Cursor personalizado (llave) usado en la pantalla de Inventario sobre filas en alerta. */
    public static Cursor cursorLlave() {
        Image img = imagen("cursor_llave.png");
        if (img == null) return Cursor.getDefaultCursor();
        Toolkit tk = Toolkit.getDefaultToolkit();
        return tk.createCustomCursor(img, new Point(0, 0), "cursorLlave");
    }
}
