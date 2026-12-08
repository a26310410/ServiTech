package com.servitech;

import com.servitech.controlador.ClienteController;
import com.servitech.controlador.LoginController;
import com.servitech.controlador.OrdenController;
import com.servitech.controlador.RefaccionController;
import com.servitech.modelo.*;
import com.servitech.util.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

class LogicaTest {
    private String urlAnterior;

    @BeforeEach void impedirAccesoABaseReal() {
        urlAnterior = System.getProperty("servitech.db.url");
        System.setProperty("servitech.db.url", "jdbc:mysql://127.0.0.1:1/servitech_unit?connectTimeout=500");
    }

    @AfterEach void restaurarConexion() {
        if (urlAnterior == null) System.clearProperty("servitech.db.url");
        else System.setProperty("servitech.db.url", urlAnterior);
    }
    @Test void colaRespetaOrdenYRecarga() {
        ColaEquiposPendientes cola = new ColaEquiposPendientes();
        OrdenServicio primera = new OrdenServicio();
        OrdenServicio segunda = new OrdenServicio();
        assertTrue(cola.estaVacia());
        assertNull(cola.atenderSiguiente());
        cola.cargar(List.of(primera, segunda));
        assertSame(primera, cola.verSiguiente());
        assertSame(primera, cola.atenderSiguiente());
        assertSame(segunda, cola.atenderSiguiente());
        assertTrue(cola.estaVacia());
        cola.encolar(primera);
        cola.limpiar();
        assertEquals(0, cola.tamanio());
    }

    @Test void pilaMantieneElCambioMasReciente() {
        PilaHistorialEstados pila = new PilaHistorialEstados();
        HistorialEstado primero = new HistorialEstado(1, 1, "Recibido", LocalDateTime.now());
        HistorialEstado segundo = new HistorialEstado(2, 1, "Listo", LocalDateTime.now());
        pila.cargarDesdeHistorialCronologico(List.of(primero, segundo));
        assertSame(segundo, pila.verUltimo());
        assertSame(segundo, pila.desapilar());
        assertSame(primero, pila.desapilar());
        assertTrue(pila.estaVacia());
    }

    @Test void calculaSubtotalesYTotal() {
        Refaccion pieza = new Refaccion(4, "R4", "Pieza", 125.5, 3, 2);
        DetalleOrden detalle = new DetalleOrden(4, pieza, 2, 15, "");
        assertEquals(266.0, detalle.calcularSubtotal(), 0.001);
        OrdenServicio orden = new OrdenServicio();
        orden.setCostoManoObra(100);
        orden.getDetalles().add(detalle);
        assertEquals(366.0, orden.calcularCosto(), 0.001);
        assertEquals(366.0, orden.getCostoTotal(), 0.001);
        assertFalse(pieza.isStockBajo());
        pieza.setStockActual(2);
        assertTrue(pieza.isStockBajo());
    }

    @Test void reemplazarDetallesConLaMismaListaNoLosBorra() {
        OrdenServicio orden = new OrdenServicio();
        orden.getDetalles().add(new DetalleOrden());
        orden.setDetalles(orden.getDetalles());
        assertEquals(1, orden.getDetalles().size());
    }

    @Test void ordenRechazadaConservaLaCuotaAlCalcularCobro() {
        OrdenServicio orden = new OrdenServicio();
        orden.setEstado("Rechazado");
        orden.setCostoTotal(150);
        orden.setCostoManoObra(20);
        assertEquals(150, orden.calcularMontoCobro(), 0.001);
        assertEquals(150, orden.getCostoTotal(), 0.001);
    }

    @Test void validaEntradaAntesDeAccederABaseDeDatos() {
        assertThrows(IllegalArgumentException.class, () -> new LoginController().iniciarSesion(" ", "1234"));
        assertThrows(IllegalArgumentException.class, () -> new LoginController().iniciarSesion("usuario", ""));
        assertThrows(IllegalArgumentException.class, () -> new ClienteController().guardar(new Cliente()));
        assertThrows(IllegalArgumentException.class, () -> new RefaccionController().guardar(new Refaccion()));
        assertThrows(IllegalArgumentException.class, () -> new OrdenController().crearOrden(new OrdenServicio()));
        assertThrows(IllegalArgumentException.class, () -> new OrdenController().registrarAutorizacion(new OrdenServicio(), false, -1));
        assertThrows(IllegalArgumentException.class, () -> new OrdenController().registrarAutorizacion(new OrdenServicio(), false, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new OrdenController().registrarAutorizacion(new OrdenServicio(), false, Double.POSITIVE_INFINITY));
    }

    @Test void inventarioRechazaPrecioNoFinito() {
        Refaccion pieza = new Refaccion(0, "R1", "Pieza", Double.NaN, 1, 0);
        assertThrows(IllegalArgumentException.class, () -> new RefaccionController().guardar(pieza));
        pieza.setPrecioVenta(Double.POSITIVE_INFINITY);
        assertThrows(IllegalArgumentException.class, () -> new RefaccionController().guardar(pieza));
    }

    @Test void validaDatosCapturadosDeClienteYRefaccion() {
        ClienteController clientes = new ClienteController();
        Cliente cliente = new Cliente();
        cliente.setNombreCompleto("Brandon Adair Lopez");
        cliente.setTelefono("3312345678");
        cliente.setCorreo("brandon@example.com");
        assertThrows(IllegalArgumentException.class, () -> {
            cliente.setTelefono("331234567");
            clientes.guardar(cliente);
        });
        cliente.setTelefono("33123456789");
        assertThrows(IllegalArgumentException.class, () -> clientes.guardar(cliente));
        cliente.setTelefono("3312345678");
        cliente.setCorreo("sin-arroba.example.com");
        assertThrows(IllegalArgumentException.class, () -> clientes.guardar(cliente));
        cliente.setCorreo("persona@dominio");
        assertThrows(IllegalArgumentException.class, () -> clientes.guardar(cliente));

        RefaccionController inventario = new RefaccionController();
        Refaccion pieza = new Refaccion(0, "R-TEST", "Pieza de prueba", 10.25, 4, 1);
        pieza.setCodigo("codigo con espacios");
        assertThrows(IllegalArgumentException.class, () -> inventario.guardar(pieza));
        pieza.setCodigo("R-TEST");
        pieza.setNombre("");
        assertThrows(IllegalArgumentException.class, () -> inventario.guardar(pieza));
        pieza.setNombre("Pieza de prueba");
        pieza.setPrecioVenta(10.257);
        assertThrows(IllegalArgumentException.class, () -> inventario.guardar(pieza));
    }

    @Test void diagnosticoRechazaManoDeObraInvalida() {
        OrdenController controlador = new OrdenController();
        for (double monto : new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> controlador.guardarDiagnostico(new Tecnico(), new OrdenServicio(), "Revision", monto, "Listo"));
        }
    }

    @Test void operacionesDeOrdenRechazanReferenciasYEstadosInvalidosAntesDeConectar() {
        OrdenController controlador = new OrdenController();
        assertThrows(IllegalArgumentException.class,
                () -> controlador.guardarDiagnostico(null, new OrdenServicio(), "Revision", 10, "Listo"));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.guardarDiagnostico(new Tecnico(), null, "Revision", 10, "Listo"));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.guardarDiagnostico(new Tecnico(), new OrdenServicio(), " ", 10, "Listo"));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.guardarDiagnostico(new Tecnico(), new OrdenServicio(), "Revision", 10, " "));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.registrarAutorizacion(null, true, 0));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.cobrarYEntregar(null, "Efectivo"));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.cobrarYEntregar(new OrdenServicio(), "Bitcoin"));
        OrdenServicio ordenSinMetodo = new OrdenServicio();
        ordenSinMetodo.setIdOrden(1);
        assertThrows(IllegalArgumentException.class,
                () -> controlador.cobrarYEntregar(ordenSinMetodo, null));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.asociarRefaccion(null, new Refaccion(1, "R1", "Pieza", 5, 1, 0), 1, ""));
        assertThrows(IllegalArgumentException.class,
                () -> controlador.asociarRefaccion(new OrdenServicio(), null, 1, ""));
    }

    @Test void formatoYHashSonEstables() {
        assertEquals("03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4", Seguridad.hashPassword("1234"));
        assertEquals("02/01/2026", Formato.fecha(LocalDate.of(2026, 1, 2)));
        assertEquals("", Formato.fecha(null));
        assertEquals("$1,234.50 MXN", Formato.moneda(1234.5));
    }

    @Test void generaPdfDeOrdenConSusDatosYRefacciones() throws Exception {
        OrdenServicio orden = new OrdenServicio();
        orden.setFolio("OS-TEST");
        orden.setCliente(new Cliente());
        orden.getCliente().setNombreCompleto("Cliente PDF");
        orden.setTipoEquipo("Laptop");
        orden.setMarcaModelo("Equipo PDF");
        orden.setEstado("Entregado");
        orden.setCostoTotal(150);
        orden.setDiagnosticoTecnico("Cambio de bateria 🔧 " + "W".repeat(180));
        orden.setCostoManoObra(100);
        Refaccion pieza = new Refaccion(1, "BAT-1", "Bateria laptop", 80, 2, 1);
        orden.getDetalles().add(new DetalleOrden(1, pieza, 1, 0, ""));
        orden.getDetalles().get(0).calcularSubtotal();
        java.io.File pdf = java.nio.file.Files.createTempFile("servitech-unit-", ".pdf").toFile();
        try {
            com.servitech.util.GeneradorReportePDF.generarOrdenInterna(orden, pdf);
            try (org.apache.pdfbox.pdmodel.PDDocument documento = org.apache.pdfbox.pdmodel.PDDocument.load(pdf)) {
                String texto = new org.apache.pdfbox.text.PDFTextStripper().getText(documento);
                assertTrue(texto.contains("OS-TEST"));
                assertTrue(texto.contains("Cliente PDF"));
                assertTrue(texto.contains("Cambio de bateria"));
                assertTrue(texto.contains("Bateria laptop"));
                assertTrue(texto.contains("Total cobrado: $150.00 MXN"));
                assertEquals(180, texto.chars().filter(letra -> letra == 'W').count());
            }
        } finally {
            java.nio.file.Files.deleteIfExists(pdf.toPath());
        }
    }
}
