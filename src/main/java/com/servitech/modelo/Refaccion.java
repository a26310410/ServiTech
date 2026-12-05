package com.servitech.modelo;

import com.servitech.datos.RefaccionDAO;
import java.sql.SQLException;

/**
 * Representa una refaccion del inventario del taller.
 * Relacion "contiene": * DetalleOrden -> 1 Refaccion.
 */
public class Refaccion {

    private int idRefaccion;
    private String codigo;
    private String nombre;
    private double precioVenta;
    private int stockActual;
    private int stockMinimo;

    public Refaccion() { }

    public Refaccion(int idRefaccion, String codigo, String nombre, double precioVenta, int stockActual, int stockMinimo) {
        this.idRefaccion = idRefaccion;
        this.codigo = codigo;
        this.nombre = nombre;
        this.precioVenta = precioVenta;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
    }

    public int getIdRefaccion() { return idRefaccion; }
    public void setIdRefaccion(int idRefaccion) { this.idRefaccion = idRefaccion; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public double getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(double precioVenta) { this.precioVenta = precioVenta; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }

    /** Indica si el stock actual ya llego al minimo configurado (RQF20). */
    public boolean isStockBajo() {
        return stockActual <= stockMinimo;
    }

    /**
     * Operacion del diagrama de clases: descuenta existencias del inventario
     * al usarse en una reparacion (RQF19) y persiste el cambio.
     */
    public void descontarStock(int cantidad) throws SQLException {
        this.stockActual -= cantidad;
        if (this.stockActual < 0) this.stockActual = 0;
        new RefaccionDAO().actualizarStock(this.idRefaccion, this.stockActual);
    }

    /**
     * Operacion del diagrama de clases: actualiza el precio de venta de la
     * refaccion y persiste el cambio.
     */
    public void actualizarPrecio(double nuevoPrecio) throws SQLException {
        this.precioVenta = nuevoPrecio;
        new RefaccionDAO().actualizar(this);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
