package com.servitech.util;

import javax.swing.text.JTextComponent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/** Limita longitud incluso al pegar texto en un campo; el controlador valida su contenido. */
public final class FiltroCampo {
    private FiltroCampo() { }

    public static void aplicar(JTextComponent campo, int maximo) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String texto, AttributeSet attrs)
                    throws BadLocationException {
                replace(fb, offset, 0, texto, attrs);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int longitud, String texto, AttributeSet attrs)
                    throws BadLocationException {
                String nuevo = texto == null ? "" : texto;
                int longitudFinal = fb.getDocument().getLength() - longitud + nuevo.length();
                if (longitudFinal <= maximo) {
                    fb.replace(offset, longitud, nuevo, attrs);
                }
            }
        });
    }
}
