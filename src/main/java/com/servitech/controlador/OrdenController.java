package com.servitech.controlador;

import com.servitech.datos.DetalleOrdenDAO;
import com.servitech.datos.HistorialEstadoDAO;
import com.servitech.datos.OrdenServicioDAO;
import com.servitech.modelo.*;
import com.servitech.util.ColaEquiposPendientes;
import com.servitech.util.PilaHistorialEstados;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Controlador de ordenes de servicio: cubre recepcion, diagnostico, cobro y
 * entrega, y es quien alimenta la Cola de pendientes y la Pila de historial.
 */
public class OrdenController {

    private final OrdenServicioDAO ordenDAO = new OrdenServicioDAO();
    private final DetalleOrdenDAO detalleDAO = new DetalleOrdenDAO();
    private final HistorialEstadoDAO historialDAO = new HistorialEstadoDAO();

    /** Crea una nueva orden de servicio y registra el primer estado en el historial (RQF05-RQF07). */
    public OrdenServicio crearOrden(OrdenServicio orden) throws SQLException {
        if (orden.getCliente() == null) {
            throw new IllegalArgumentException("Debes seleccionar un cliente.");
        }
        if (orden.getFallaReportada() == null || orden.getFallaReportada().isBlank()) {
            throw new IllegalArgumentException("Describe la falla reportada por el cliente.");
        }
        ordenDAO.insertar(orden);
        historialDAO.insertar(orden.getIdOrden(), orden.getEstado(), orden.getFechaIngreso());
        return orden;
    }

    public OrdenServicio buscarPorFolio(String folio) throws SQLException {
        return ordenDAO.buscarPorFolio(folio);
    }

    /** Autoriza o rechaza el presupuesto de reparacion (RQF09, RQF10). */
    public void registrarAutorizacion(OrdenServicio orden, boolean autoriza, double cuotaRevision) throws SQLException {
        if (autoriza) {
            orden.cambiarEstado("En reparacion");
        } else {
            if (cuotaRevision < 0) {
                throw new IllegalArgumentException("La cuota de revision no puede ser negativa.");
            }
            LocalDateTime ahora = LocalDateTime.now();
            orden.setCuotaRevision(cuotaRevision);
            orden.setCostoTotal(cuotaRevision);
            orden.setEstado("Rechazado");
            orden.setFechaEntrega(ahora);
            ordenDAO.registrarRechazo(orden);
            historialDAO.insertar(orden.getIdOrden(), "Rechazado", ahora);
        }
    }

    /** Llena la Cola de equipos pendientes con las ordenes aun no finalizadas. */
    public void cargarPendientes(ColaEquiposPendientes cola) throws SQLException {
        List<OrdenServicio> pendientes = ordenDAO.listarPendientes();
        cola.cargar(pendientes);
    }

    /** Reconstruye la Pila de historial de estados de una orden especifica. */
    public void cargarHistorial(PilaHistorialEstados pila, int idOrden) throws SQLException {
        List<HistorialEstado> historial = historialDAO.listarPorOrden(idOrden);
        pila.cargarDesdeHistorialCronologico(historial);
    }

    /** Deshace el ultimo cambio de estado registrado para la orden (desapila y actualiza). */
    public void deshacerUltimoCambio(PilaHistorialEstados pila, OrdenServicio orden) throws SQLException {
        if (pila.tamanio() < 2) {
            throw new IllegalStateException("No hay un cambio de estado previo al cual regresar.");
        }
        pila.desapilar(); // quita el estado actual
        historialDAO.eliminarUltimo(orden.getIdOrden());
        HistorialEstado anterior = pila.verUltimo();
        orden.setEstado(anterior.getEstado());

        // Si se revierte un cierre ("Entregado" o "Rechazado"), se limpia la fecha de entrega
        // para que deje de contarse en los ingresos del dia y se recalcula el costo estimado.
        if (!"Entregado".equalsIgnoreCase(orden.getEstado())
                && !"Rechazado".equalsIgnoreCase(orden.getEstado())) {
            orden.setFechaEntrega(null);
            orden.setMetodoPago(null);
            orden.setDetalles(listarDetalles(orden.getIdOrden()));
            orden.calcularCosto();
        }
        ordenDAO.actualizarTrasDeshacer(orden);
    }

    /** Asocia una refaccion a la orden, descuenta inventario y recalcula el costo total (RQF17, RQF19). */
    public void asociarRefaccion(OrdenServicio orden, Refaccion refaccion, int cantidad, String observaciones) throws SQLException {
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        if (cantidad > refaccion.getStockActual()) {
            throw new IllegalStateException("No hay existencias suficientes de " + refaccion.getNombre() + ".");
        }
        DetalleOrden detalle = new DetalleOrden(refaccion.getIdRefaccion(), refaccion, cantidad, 0, observaciones);
        detalle.setIdOrden(orden.getIdOrden());
        detalle.calcularSubtotal();
        detalleDAO.insertar(detalle);
        refaccion.descontarStock(cantidad);
        orden.getDetalles().add(detalle);
    }

    public List<DetalleOrden> listarDetalles(int idOrden) throws SQLException {
        return detalleDAO.listarPorOrden(idOrden);
    }

    /** Guarda el diagnostico tecnico y recalcula el costo total de la orden (RQF14-RQF16). */
    public void guardarDiagnostico(Tecnico tecnico, OrdenServicio orden, String diagnostico, double manoObra, String nuevoEstado) throws SQLException {
        tecnico.diagnosticarEquipo(orden, diagnostico, manoObra);
        orden.setDetalles(listarDetalles(orden.getIdOrden()));
        orden.calcularCosto();
        ordenDAO.actualizarCostoTotal(orden);
        orden.cambiarEstado(nuevoEstado);
    }

    /** Cierra la orden cobrando el total y formalizando la entrega (RQF11, RQF12). */
    public void cobrarYEntregar(OrdenServicio orden, String metodoPago) throws SQLException {
        orden.setDetalles(listarDetalles(orden.getIdOrden()));
        orden.calcularCosto();
        orden.setMetodoPago(metodoPago);
        if (!"Rechazado".equalsIgnoreCase(orden.getEstado())) {
            orden.setEstado("Entregado");
        }
        if (orden.getFechaEntrega() == null) {
            orden.setFechaEntrega(LocalDateTime.now());
        }
        ordenDAO.registrarCobroYEntrega(orden);
        historialDAO.insertar(orden.getIdOrden(), orden.getEstado(), orden.getFechaEntrega());
    }

    public List<OrdenServicio> listarRecientes(int limite) throws SQLException {
        return ordenDAO.listarRecientes(limite);
    }

    public int contarAbiertas() throws SQLException {
        return ordenDAO.contarPorEstado("Recibido", "En diagnostico", "Esperando autorizacion", "En reparacion");
    }

    public int contarListas() throws SQLException {
        return ordenDAO.contarPorEstado("Listo");
    }

    public double ingresosDelDia() throws SQLException {
        return ordenDAO.sumarIngresosDelDia();
    }
}