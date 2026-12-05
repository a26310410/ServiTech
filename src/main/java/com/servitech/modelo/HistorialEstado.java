package com.servitech.modelo;

import java.time.LocalDateTime;

/**
 * Un registro del historial de cambios de estado de una orden de servicio.
 * Las instancias de esta clase son las que se apilan en PilaHistorialEstados
 * para construir la linea de tiempo y permitir "deshacer" el ultimo cambio.
 */
public class HistorialEstado {

    private int idHistorial;
    private int idOrden;
    private String estado;
    private LocalDateTime fechaCambio;

    public HistorialEstado() { }

    public HistorialEstado(int idHistorial, int idOrden, String estado, LocalDateTime fechaCambio) {
        this.idHistorial = idHistorial;
        this.idOrden = idOrden;
        this.estado = estado;
        this.fechaCambio = fechaCambio;
    }

    public int getIdHistorial() { return idHistorial; }
    public void setIdHistorial(int idHistorial) { this.idHistorial = idHistorial; }

    public int getIdOrden() { return idOrden; }
    public void setIdOrden(int idOrden) { this.idOrden = idOrden; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaCambio() { return fechaCambio; }
    public void setFechaCambio(LocalDateTime fechaCambio) { this.fechaCambio = fechaCambio; }

    @Override
    public String toString() {
        return estado + " (" + fechaCambio + ")";
    }
}
