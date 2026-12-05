package com.servitech.modelo;

import com.servitech.datos.OrdenServicioDAO;
import com.servitech.datos.RefaccionDAO;
import java.sql.SQLException;

/**
 * Representa al personal tecnico encargado de diagnostico, reparacion e inventario.
 * Relacion con OrdenServicio: un Tecnico es "asignado" a una o varias OrdenServicio.
 */
public class Tecnico {

    private int idTecnico;
    private String nombre;
    private String especialidad;
    private String telefono;
    private String usuarioApp;

    public Tecnico() { }

    public Tecnico(int idTecnico, String nombre, String especialidad, String telefono, String usuarioApp) {
        this.idTecnico = idTecnico;
        this.nombre = nombre;
        this.especialidad = especialidad;
        this.telefono = telefono;
        this.usuarioApp = usuarioApp;
    }

    public int getIdTecnico() { return idTecnico; }
    public void setIdTecnico(int idTecnico) { this.idTecnico = idTecnico; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getUsuarioApp() { return usuarioApp; }
    public void setUsuarioApp(String usuarioApp) { this.usuarioApp = usuarioApp; }

    /**
     * Operacion del diagrama de clases: el tecnico registra el diagnostico y el
     * costo de mano de obra de una orden de servicio (RQF15, RQF16).
     */
    public void diagnosticarEquipo(OrdenServicio orden, String diagnostico, double costoManoObra) throws SQLException {
        orden.setDiagnosticoTecnico(diagnostico);
        orden.setCostoManoObra(costoManoObra);
        orden.setIdTecnico(this.idTecnico);
        new OrdenServicioDAO().actualizarDiagnostico(orden);
    }

    /**
     * Operacion del diagrama de clases: el tecnico da de alta o actualiza una
     * refaccion del inventario (RQF18, RQF21).
     */
    public void gestionarInventario(Refaccion refaccion) throws SQLException {
        RefaccionDAO dao = new RefaccionDAO();
        if (refaccion.getIdRefaccion() == 0) {
            dao.insertar(refaccion);
        } else {
            dao.actualizar(refaccion);
        }
    }

    @Override
    public String toString() {
        return nombre;
    }
}
