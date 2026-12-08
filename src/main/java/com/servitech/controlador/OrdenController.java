package com.servitech.controlador;

import com.servitech.datos.DetalleOrdenDAO;
import com.servitech.datos.HistorialEstadoDAO;
import com.servitech.datos.OrdenServicioDAO;
import com.servitech.modelo.*;
import com.servitech.util.ColaEquiposPendientes;
import com.servitech.util.PilaHistorialEstados;
import com.servitech.util.Validaciones;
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
        if (orden == null) throw new IllegalArgumentException("Captura los datos de la orden.");
        if (orden.getCliente() == null || orden.getCliente().getIdCliente() <= 0) {
            throw new IllegalArgumentException("Debes seleccionar un cliente.");
        }
        if (!List.of("Computadora de escritorio", "Laptop", "Smartphone", "Tablet", "Impresora", "Otro")
                .contains(orden.getTipoEquipo())) {
            throw new IllegalArgumentException("Selecciona un tipo de equipo valido.");
        }
        orden.setMarcaModelo(Validaciones.textoObligatorio(orden.getMarcaModelo(), "La marca o modelo", 100));
        orden.setFallaReportada(Validaciones.textoObligatorio(orden.getFallaReportada(), "La falla reportada", 255));
        if (orden.getCondicionesIniciales() != null && orden.getCondicionesIniciales().length() > 255)
            throw new IllegalArgumentException("Las condiciones iniciales admiten hasta 255 caracteres.");
        Validaciones.monto(orden.getCuotaRevision(), "La cuota de revision");
        ordenDAO.insertar(orden);
        return orden;
    }

    public OrdenServicio buscarPorFolio(String folio) throws SQLException {
        return ordenDAO.buscarPorFolio(folio);
    }

    public String consultarProximoFolio() throws SQLException {
        return ordenDAO.consultarProximoFolio();
    }

    /** Autoriza o rechaza el presupuesto de reparacion (RQF09, RQF10). */
    public void registrarAutorizacion(OrdenServicio orden, boolean autoriza, double cuotaRevision) throws SQLException {
        if (orden == null || orden.getIdOrden() <= 0) throw new IllegalArgumentException("Selecciona una orden registrada.");
        if (!autoriza) Validaciones.monto(cuotaRevision, "La cuota de revision");
        if (autoriza) {
            orden.cambiarEstado("En reparacion");
        } else {
            ordenDAO.cambiarEstadoConHistorial(orden.getIdOrden(), orden.getEstado(), "Rechazado", LocalDateTime.now(), cuotaRevision);
            orden.setCuotaRevision(cuotaRevision);
            orden.setCostoTotal(cuotaRevision);
            orden.setEstado("Rechazado");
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
        java.util.Iterator<HistorialEstado> estados = pila.obtenerPila().iterator();
        HistorialEstado ultimo = estados.next();
        HistorialEstado anterior = estados.next();
        double costo = ordenDAO.deshacerEstado(orden.getIdOrden(), ultimo.getIdHistorial(), anterior.getIdHistorial(), anterior.getEstado());
        pila.desapilar();
        orden.setEstado(anterior.getEstado());
        orden.setCostoTotal(costo);
    }

    /** Asocia una refaccion a la orden, descuenta inventario y recalcula el costo total (RQF17, RQF19). */
    public void asociarRefaccion(OrdenServicio orden, Refaccion refaccion, int cantidad, String observaciones) throws SQLException {
        if (orden == null || orden.getIdOrden() <= 0) throw new IllegalArgumentException("Selecciona una orden registrada.");
        if (refaccion == null || refaccion.getIdRefaccion() <= 0) throw new IllegalArgumentException("Selecciona una refaccion registrada.");
        if ("Entregado".equals(orden.getEstado()) || "Rechazado".equals(orden.getEstado())) {
            throw new IllegalStateException("No se pueden agregar refacciones a una orden cerrada.");
        }
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        if (cantidad > refaccion.getStockActual()) {
            throw new IllegalStateException("No hay existencias suficientes de " + refaccion.getNombre() + ".");
        }
        DetalleOrden detalle = new DetalleOrden(refaccion.getIdRefaccion(), refaccion, cantidad, 0, observaciones);
        detalle.setIdOrden(orden.getIdOrden());
        detalle.calcularSubtotal();
        detalleDAO.insertar(detalle);
        orden.getDetalles().add(detalle);
    }

    public List<DetalleOrden> listarDetalles(int idOrden) throws SQLException {
        return detalleDAO.listarPorOrden(idOrden);
    }

    /** Guarda el diagnostico tecnico y recalcula el costo total de la orden (RQF14-RQF16). */
    public void guardarDiagnostico(Tecnico tecnico, OrdenServicio orden, String diagnostico, double manoObra, String nuevoEstado) throws SQLException {
        if (tecnico == null || tecnico.getIdTecnico() <= 0) throw new IllegalArgumentException("Selecciona un tecnico registrado.");
        if (orden == null || orden.getIdOrden() <= 0) throw new IllegalArgumentException("Selecciona una orden registrada.");
        diagnostico = Validaciones.textoObligatorio(diagnostico, "El diagnostico tecnico", 4000);
        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            throw new IllegalArgumentException("Selecciona un estado para la reparacion.");
        }
        if (!List.of("En diagnostico", "Esperando autorizacion", "Esperando pieza", "En reparacion", "Listo")
                .contains(nuevoEstado)) {
            throw new IllegalArgumentException("Selecciona un estado de reparacion valido.");
        }
        if ("Entregado".equals(orden.getEstado()) || "Rechazado".equals(orden.getEstado())) {
            throw new IllegalStateException("No se puede modificar el diagnostico de una orden cerrada.");
        }
        Validaciones.monto(manoObra, "El costo de mano de obra");
        OrdenServicio actualizada = new OrdenServicio();
        actualizada.setIdOrden(orden.getIdOrden());
        actualizada.setDiagnosticoTecnico(diagnostico);
        actualizada.setCostoManoObra(manoObra);
        actualizada.setIdTecnico(tecnico.getIdTecnico());
        actualizada.setDetalles(listarDetalles(orden.getIdOrden()));
        actualizada.calcularCosto();
        actualizada.setEstado(nuevoEstado);
        ordenDAO.guardarDiagnosticoConHistorial(actualizada, LocalDateTime.now(), orden.getEstado());
        orden.setDiagnosticoTecnico(diagnostico);
        orden.setCostoManoObra(manoObra);
        orden.setIdTecnico(tecnico.getIdTecnico());
        orden.setDetalles(actualizada.getDetalles());
        orden.setCostoTotal(actualizada.getCostoTotal());
        orden.setEstado(nuevoEstado);
    }

    /** Cierra la orden cobrando el total y formalizando la entrega (RQF11, RQF12). */
    public void cobrarYEntregar(OrdenServicio orden, String metodoPago) throws SQLException {
        cobrarYEntregar(orden, metodoPago, Double.NaN);
    }

    public void cobrarYEntregar(OrdenServicio orden, String metodoPago, double totalConfirmado) throws SQLException {
        if (orden == null || orden.getIdOrden() <= 0) throw new IllegalArgumentException("Selecciona una orden registrada.");
        if (metodoPago == null || !List.of("Efectivo", "Tarjeta", "Transferencia").contains(metodoPago)) throw new IllegalArgumentException("Selecciona un metodo de pago valido.");
        if ("Entregado".equalsIgnoreCase(orden.getEstado())) throw new IllegalStateException("La orden ya fue entregada.");
        if (!"Listo".equalsIgnoreCase(orden.getEstado()) && !"Rechazado".equalsIgnoreCase(orden.getEstado())) {
            throw new IllegalStateException("La orden debe estar lista o rechazada antes de cobrar y entregar el equipo.");
        }
        OrdenServicio entrega = new OrdenServicio();
        entrega.setIdOrden(orden.getIdOrden());
        entrega.setEstado(orden.getEstado());
        entrega.setCuotaRevision(orden.getCuotaRevision());
        entrega.setCostoTotal(orden.getCostoTotal());
        entrega.setCostoManoObra(orden.getCostoManoObra());
        entrega.setDetalles(listarDetalles(orden.getIdOrden()));
        entrega.calcularMontoCobro();
        Validaciones.monto(entrega.getCostoTotal(), "El total a cobrar");
        if (!Double.isNaN(totalConfirmado) && Math.abs(entrega.getCostoTotal() - totalConfirmado) > 0.004) {
            throw new IllegalStateException("El total de la orden cambio. Busca el folio nuevamente antes de cobrar.");
        }
        entrega.setMetodoPago(metodoPago);
        entrega.setEstado("Entregado");
        entrega.setFechaEntrega(LocalDateTime.now());
        ordenDAO.registrarCobroYEntrega(entrega, orden.getEstado());
        orden.setDetalles(entrega.getDetalles());
        orden.setCostoTotal(entrega.getCostoTotal());
        orden.setMetodoPago(entrega.getMetodoPago());
        orden.setEstado(entrega.getEstado());
        orden.setFechaEntrega(entrega.getFechaEntrega());
    }

    public List<OrdenServicio> listarRecientes(int limite) throws SQLException {
        return ordenDAO.listarRecientes(limite);
    }

    public List<OrdenServicio> listarTodas() throws SQLException {
        return ordenDAO.listarTodas();
    }

    public int contarAbiertas() throws SQLException {
        return ordenDAO.contarPorEstado("Recibido", "En diagnostico", "Esperando autorizacion", "Esperando pieza", "En reparacion");
    }

    public int contarListas() throws SQLException {
        return ordenDAO.contarPorEstado("Listo");
    }

    public double ingresosDelDia() throws SQLException {
        return ordenDAO.sumarIngresosDelDia();
    }
}