package com.servitech.util;

import com.servitech.modelo.DetalleOrden;
import com.servitech.modelo.OrdenServicio;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Genera el PDF de la "orden interna de trabajo" (RQNF06: los comprobantes
 * deben poder generarse en un formato estandar como PDF para su impresion).
 *
 * Requiere la dependencia de Apache PDFBox en el pom.xml:
 *   <dependency>
 *       <groupId>org.apache.pdfbox</groupId>
 *       <artifactId>pdfbox</artifactId>
 *       <version>2.0.29</version>
 *   </dependency>
 */
public class GeneradorReportePDF {

    private static final float MARGEN = 50f;
    private static final float ALTO_LINEA = 16f;

    /** Genera el PDF en el archivo destino y lo retorna. */
    public static File generarOrdenInterna(OrdenServicio orden, File destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            EscritorPagina escritor = new EscritorPagina(documento);

            escritor.escribir("ServiTech Taller - Orden interna de trabajo", PDType1Font.HELVETICA_BOLD, 16);
            escritor.espacio(6);
            escritor.escribir("Folio: " + seguro(orden.getFolio()), PDType1Font.HELVETICA_BOLD, 12);
            escritor.escribir("Fecha de ingreso: " + seguro(orden.getFechaIngreso()), PDType1Font.HELVETICA, 11);
            escritor.escribir("Cliente: " + (orden.getCliente() != null ? seguro(orden.getCliente().getNombreCompleto()) : "N/D"),
                    PDType1Font.HELVETICA, 11);
            escritor.escribir("Equipo: " + seguro(orden.getTipoEquipo()) + " " + seguro(orden.getMarcaModelo()),
                    PDType1Font.HELVETICA, 11);
            escritor.escribir("Estado actual: " + seguro(orden.getEstado()), PDType1Font.HELVETICA, 11);
            escritor.espacio(10);

            escritor.escribir("Diagnostico tecnico:", PDType1Font.HELVETICA_BOLD, 12);
            String diagnostico = orden.getDiagnosticoTecnico();
            if (diagnostico == null || diagnostico.isBlank()) {
                escritor.escribir("(Sin diagnostico registrado)", PDType1Font.HELVETICA, 11);
            } else {
                for (String linea : envolver(diagnostico, 90)) {
                    escritor.escribir(linea, PDType1Font.HELVETICA, 11);
                }
            }
            escritor.espacio(10);

            escritor.escribir("Costo de mano de obra: " + Formato.moneda(orden.getCostoManoObra()), PDType1Font.HELVETICA, 11);
            escritor.espacio(10);

            escritor.escribir("Refacciones utilizadas:", PDType1Font.HELVETICA_BOLD, 12);
            List<DetalleOrden> detalles = orden.getDetalles();
            if (detalles == null || detalles.isEmpty()) {
                escritor.escribir("(Ninguna)", PDType1Font.HELVETICA, 11);
            } else {
                for (DetalleOrden d : detalles) {
                    String nombre = d.getRefaccion() != null ? d.getRefaccion().getNombre() : "N/D";
                    escritor.escribir(
                            String.format("  - %s   x%d   %s", nombre, d.getCantidad(), Formato.moneda(d.getPrecioSubtotal())),
                            PDType1Font.HELVETICA, 11);
                }
            }
            escritor.espacio(14);

            double costoTotal = orden.getCostoManoObra();
            if (detalles != null) {
                for (DetalleOrden d : detalles) costoTotal += d.getPrecioSubtotal();
            }
            boolean entregada = "Entregado".equalsIgnoreCase(orden.getEstado());
            escritor.escribir((entregada ? "Total cobrado: " : "Costo total estimado: ")
                    + Formato.moneda(entregada ? orden.getCostoTotal() : costoTotal), PDType1Font.HELVETICA_BOLD, 13);

            escritor.cerrar();
            documento.save(destino);
        }
        return destino;
    }

    private static String seguro(Object valor) {
        return valor == null ? "N/D" : String.valueOf(valor);
    }

    /** Parte un texto largo en lineas que quepan en el ancho de la hoja. */
    private static List<String> envolver(String texto, int maxCaracteres) {
        List<String> lineas = new ArrayList<>();
        String[] palabras = texto.trim().split("\\s+");
        StringBuilder actual = new StringBuilder();
        for (String palabra : palabras) {
            if (actual.length() + palabra.length() + 1 > maxCaracteres && actual.length() > 0) {
                lineas.add(actual.toString());
                actual = new StringBuilder();
            }
            if (actual.length() > 0) actual.append(" ");
            actual.append(palabra);
        }
        if (actual.length() > 0) lineas.add(actual.toString());
        return lineas;
    }

    /** Maneja la posicion vertical y crea paginas nuevas automaticamente cuando ya no cabe texto. */
    private static class EscritorPagina {
        private final PDDocument documento;
        private PDPage pagina;
        private PDPageContentStream flujo;
        private float y;

        EscritorPagina(PDDocument documento) throws IOException {
            this.documento = documento;
            nuevaPagina();
        }

        private void nuevaPagina() throws IOException {
            if (flujo != null) flujo.close();
            pagina = new PDPage(PDRectangle.LETTER);
            documento.addPage(pagina);
            flujo = new PDPageContentStream(documento, pagina);
            y = pagina.getMediaBox().getHeight() - MARGEN;
        }

        void escribir(String texto, PDType1Font fuente, float tamano) throws IOException {
            StringBuilder linea = new StringBuilder();
            float ancho = 0;
            float anchoMaximo = PDRectangle.LETTER.getWidth() - 2 * MARGEN;
            String contenido = texto == null ? "" : texto;
            for (int i = 0; i < contenido.length();) {
                int codigo = contenido.codePointAt(i);
                i += Character.charCount(codigo);
                String caracter = Character.isWhitespace(codigo) || Character.isISOControl(codigo)
                        ? " " : new String(Character.toChars(codigo));
                float anchoCaracter;
                try {
                    anchoCaracter = fuente.getStringWidth(caracter) * tamano / 1000;
                } catch (IllegalArgumentException ex) {
                    caracter = "?";
                    anchoCaracter = fuente.getStringWidth(caracter) * tamano / 1000;
                }
                if (ancho + anchoCaracter > anchoMaximo && !linea.isEmpty()) {
                    escribirLinea(linea.toString(), fuente, tamano);
                    linea.setLength(0);
                    ancho = 0;
                }
                linea.append(caracter);
                ancho += anchoCaracter;
            }
            escribirLinea(linea.toString(), fuente, tamano);
        }

        private void escribirLinea(String texto, PDType1Font fuente, float tamano) throws IOException {
            if (y < MARGEN) nuevaPagina();
            flujo.beginText();
            flujo.setFont(fuente, tamano);
            flujo.newLineAtOffset(MARGEN, y);
            flujo.showText(texto);
            flujo.endText();
            y -= ALTO_LINEA;
        }

        void espacio(float puntos) { y -= puntos; }

        void cerrar() throws IOException { if (flujo != null) flujo.close(); }
    }
}
