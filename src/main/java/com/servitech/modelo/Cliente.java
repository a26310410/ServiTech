package com.servitech.modelo;

import com.servitech.datos.ClienteDAO;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Representa a un cliente del taller.
 * Relacion con OrdenServicio: un Cliente "solicita" una o varias OrdenServicio.
 */
public class Cliente {

    private int idCliente;
    private String nombreCompleto;
    private String telefono;
    private String correo;
    private LocalDate fechaRegistro;

    public Cliente() {
        this.fechaRegistro = LocalDate.now();
    }

    public Cliente(int idCliente, String nombreCompleto, String telefono, String correo, LocalDate fechaRegistro) {
        this.idCliente = idCliente;
        this.nombreCompleto = nombreCompleto;
        this.telefono = telefono;
        this.correo = correo;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public LocalDate getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDate fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    /** Operacion del diagrama de clases: da de alta este cliente en la base de datos. */
    public void registrarCliente() throws SQLException {
        new ClienteDAO().insertar(this);
    }

    /** Operacion del diagrama de clases: guarda los cambios de contacto de este cliente. */
    public void actualizarDatos() throws SQLException {
        new ClienteDAO().actualizar(this);
    }

    @Override
    public String toString() {
        return nombreCompleto;
    }
}
