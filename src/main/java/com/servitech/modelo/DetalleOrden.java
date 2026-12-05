package com.servitech.modelo;

/**
 * Representa una refaccion usada dentro de una orden de servicio
 * (tabla de union entre OrdenServicio y Refaccion).
 * Relacion "requiere": 1 OrdenServicio -> * DetalleOrden.
 * Relacion "contiene": * DetalleOrden -> 1 Refaccion.
 */
public class DetalleOrden {

    private int idDetalle;
    private int idOrden;
    private int idRefaccion;
    private Refaccion refaccion;
    private int cantidad;
    private double precioSubtotal;
    private double manoDeObra;
    private String observaciones;

    public DetalleOrden() { }

    public DetalleOrden(int idRefaccion, Refaccion refaccion, int cantidad, double manoDeObra, String observaciones) {
        this.idRefaccion = idRefaccion;
        this.refaccion = refaccion;
        this.cantidad = cantidad;
        this.manoDeObra = manoDeObra;
        this.observaciones = observaciones;
    }

    public int getIdDetalle() { return idDetalle; }
    public void setIdDetalle(int idDetalle) { this.idDetalle = idDetalle; }

    public int getIdOrden() { return idOrden; }
    public void setIdOrden(int idOrden) { this.idOrden = idOrden; }

    public int getIdRefaccion() { return idRefaccion; }
    public void setIdRefaccion(int idRefaccion) { this.idRefaccion = idRefaccion; }

    public Refaccion getRefaccion() { return refaccion; }
    public void setRefaccion(Refaccion refaccion) {
        this.refaccion = refaccion;
        if (refaccion != null) this.idRefaccion = refaccion.getIdRefaccion();
    }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public double getPrecioSubtotal() { return precioSubtotal; }
    public void setPrecioSubtotal(double precioSubtotal) { this.precioSubtotal = precioSubtotal; }

    public double getManoDeObra() { return manoDeObra; }
    public void setManoDeObra(double manoDeObra) { this.manoDeObra = manoDeObra; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    /**
     * Operacion del diagrama de clases: calcula el subtotal de esta linea
     * (cantidad x precio de venta de la refaccion) mas la mano de obra asociada.
     */
    public double calcularSubtotal() {
        double precioUnitario = (refaccion != null) ? refaccion.getPrecioVenta() : 0;
        this.precioSubtotal = (precioUnitario * cantidad) + manoDeObra;
        return this.precioSubtotal;
    }
}
