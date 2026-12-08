package com.servitech.modelo;

import com.servitech.datos.OrdenServicioDAO;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Representa una orden de servicio del taller.
 * Relacion "requiere" con DetalleOrden (1 orden -> muchos detalles).
 */
public class OrdenServicio {

    private int idOrden;
    private String folio;
    private LocalDateTime fechaIngreso;
    private String estado;
    private double costoTotal;
    private double cuotaRevision = 150.0;

    private int idCliente;
    private Cliente cliente;
    private Integer idTecnico;
    private String tipoEquipo;
    private String marcaModelo;
    private String fallaReportada;
    private String condicionesIniciales;
    private String diagnosticoTecnico;
    private double costoManoObra;
    private String metodoPago;
    private LocalDateTime fechaEntrega;

    private final List<DetalleOrden> detalles = new ArrayList<>();

    public OrdenServicio() {
        this.fechaIngreso = LocalDateTime.now();
        this.estado = "Recibido";
    }

    public int getIdOrden() { return idOrden; }
    public void setIdOrden(int idOrden) { this.idOrden = idOrden; }

    public String getFolio() { return folio; }
    public void setFolio(String folio) { this.folio = folio; }

    public LocalDateTime getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(LocalDateTime fechaIngreso) { this.fechaIngreso = fechaIngreso; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public double getCostoTotal() { return costoTotal; }
    public void setCostoTotal(double costoTotal) { this.costoTotal = costoTotal; }

    public double getCuotaRevision() { return cuotaRevision; }
    public void setCuotaRevision(double cuotaRevision) { this.cuotaRevision = cuotaRevision; }

    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
        if (cliente != null) this.idCliente = cliente.getIdCliente();
    }

    public Integer getIdTecnico() { return idTecnico; }
    public void setIdTecnico(Integer idTecnico) { this.idTecnico = idTecnico; }

    public String getTipoEquipo() { return tipoEquipo; }
    public void setTipoEquipo(String tipoEquipo) { this.tipoEquipo = tipoEquipo; }

    public String getMarcaModelo() { return marcaModelo; }
    public void setMarcaModelo(String marcaModelo) { this.marcaModelo = marcaModelo; }

    public String getFallaReportada() { return fallaReportada; }
    public void setFallaReportada(String fallaReportada) { this.fallaReportada = fallaReportada; }

    public String getCondicionesIniciales() { return condicionesIniciales; }
    public void setCondicionesIniciales(String condicionesIniciales) { this.condicionesIniciales = condicionesIniciales; }

    public String getDiagnosticoTecnico() { return diagnosticoTecnico; }
    public void setDiagnosticoTecnico(String diagnosticoTecnico) { this.diagnosticoTecnico = diagnosticoTecnico; }

    public double getCostoManoObra() { return costoManoObra; }
    public void setCostoManoObra(double costoManoObra) { this.costoManoObra = costoManoObra; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public LocalDateTime getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDateTime fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public List<DetalleOrden> getDetalles() { return detalles; }

    /** Reemplaza la lista de detalles en memoria (por ejemplo, tras recargarlos desde la BD). */
    public void setDetalles(List<DetalleOrden> nuevosDetalles) {
        if (nuevosDetalles == detalles) return;
        detalles.clear();
        if (nuevosDetalles != null) detalles.addAll(nuevosDetalles);
    }

    /**
     * Operacion del diagrama de clases: cambia el estado de la orden, lo
     * persiste y apila el cambio en el historial (usado por la Pila de
     * historial de estados).
     */
    public void cambiarEstado(String nuevoEstado) throws SQLException {
        this.costoTotal = new OrdenServicioDAO().cambiarEstadoConHistorial(this.idOrden, this.estado, nuevoEstado, LocalDateTime.now());
        this.estado = nuevoEstado;
    }

    /**
     * Operacion del diagrama de clases: calcula el costo total de la orden.
     * Si la orden fue rechazada, el costo total corresponde a la cuota de revision.
     */
    public double calcularCosto() {
        if ("Rechazado".equalsIgnoreCase(this.estado)) {
            this.costoTotal = this.cuotaRevision;
            return this.costoTotal;
        }
        double total = costoManoObra;
        for (DetalleOrden d : detalles) {
            total += d.getIdDetalle() > 0 ? d.getPrecioSubtotal() : d.calcularSubtotal();
        }
        this.costoTotal = total;
        return total;
    }

    public double calcularMontoCobro() {
        if ("Rechazado".equalsIgnoreCase(estado)) {
            if (costoTotal <= 0 && cuotaRevision > 0) {
                costoTotal = cuotaRevision;
            }
            return costoTotal;
        }
        return calcularCosto();
    }

    @Override
    public String toString() {
        return folio;
    }
}