package com.servitech.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utilidad para cifrar contrasenas antes de guardarlas en la base de datos
 * (RQNF03: las contrasenas deben almacenarse de forma cifrada).
 */
public class Seguridad {

    private Seguridad() { }

    /** Genera el hash SHA-256 (en hexadecimal) de un texto. */
    public static String hashPassword(String textoPlano) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(textoPlano.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("No se pudo cifrar la contrasena", e);
        }
    }
}
