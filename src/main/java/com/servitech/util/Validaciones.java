package com.servitech.util;

import java.util.regex.Pattern;

/** Reglas comunes para validar datos antes de escribirlos en la base. */
public final class Validaciones {
    private static final Pattern NOMBRE = Pattern.compile("[\\p{L}\\p{M}][\\p{L}\\p{M} .’'-]*");
    private static final Pattern TELEFONO = Pattern.compile("\\d{10}");
    private static final Pattern CORREO = Pattern.compile(
            "(?i)[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+");
    private static final Pattern CODIGO = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");
    public static final double MONTO_MAXIMO = 99_999_999.99;

    private Validaciones() { }

    public static String nombre(String valor, String etiqueta, int maximo) {
        String texto = valor == null ? "" : valor.trim().replaceAll("\\s+", " ");
        if (texto.length() < 2 || texto.length() > maximo || !NOMBRE.matcher(texto).matches()) {
            throw new IllegalArgumentException(("El nombre".equals(etiqueta) ? "El nombre completo" : etiqueta)
                    + " debe tener entre 2 y " + maximo
                    + " caracteres y contener solo letras, espacios, apostrofes, puntos o guiones.");
        }
        return texto;
    }

    public static String telefono(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (!TELEFONO.matcher(texto).matches()) {
            throw new IllegalArgumentException("El telefono debe contener exactamente 10 digitos.");
        }
        return texto;
    }

    public static String correo(String valor) {
        String texto = valor == null ? "" : valor.trim();
        int arroba = texto.indexOf('@');
        String usuario = arroba < 0 ? "" : texto.substring(0, arroba);
        String dominio = arroba < 0 ? "" : texto.substring(arroba + 1);
        int ultimoPunto = dominio.lastIndexOf('.');
        if (texto.length() > 100 || !CORREO.matcher(texto).matches()
                || texto.contains("..") || usuario.startsWith(".") || usuario.endsWith(".")
                || ultimoPunto < 1 || dominio.length() - ultimoPunto - 1 < 2) {
            throw new IllegalArgumentException("Escribe un correo valido, por ejemplo nombre@dominio.com.");
        }
        return texto;
    }

    public static String codigoRefaccion(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > 20 || !CODIGO.matcher(texto).matches()) {
            throw new IllegalArgumentException("El codigo es obligatorio, admite hasta 20 letras, numeros, punto, guion o guion bajo.");
        }
        return texto;
    }

    public static double monto(double valor, String etiqueta) {
        if (!Double.isFinite(valor) || valor < 0 || valor > MONTO_MAXIMO
                || Math.abs(valor * 100 - Math.rint(valor * 100)) > 0.00001) {
            throw new IllegalArgumentException(etiqueta + " debe ser un monto entre 0 y "
                    + String.format(java.util.Locale.ROOT, "%.2f", MONTO_MAXIMO) + " con maximo dos decimales.");
        }
        return valor;
    }

    public static String textoObligatorio(String valor, String etiqueta, int maximo) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > maximo) {
            throw new IllegalArgumentException(etiqueta + " es obligatorio y admite hasta " + maximo + " caracteres.");
        }
        return texto;
    }
}
