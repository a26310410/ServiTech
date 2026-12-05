package com.servitech.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Utilidades de formato para mostrar fechas y montos en las vistas. */
public class Formato {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    private Formato() { }

    public static String fecha(LocalDate f) {
        return f == null ? "" : f.format(FECHA);
    }

    public static String fechaHora(LocalDateTime f) {
        return f == null ? "" : f.format(FECHA_HORA);
    }

    public static String moneda(double monto) {
        return String.format(Locale.forLanguageTag("es-MX"), "$%,.2f MXN", monto);
    }
}
