package com.servitech.controlador;

import com.servitech.datos.RefaccionDAO;
import com.servitech.modelo.Refaccion;
import com.servitech.util.Validaciones;
import java.sql.SQLException;
import java.util.List;

/** Controlador de inventario de refacciones (RQF18-RQF21). */
public class RefaccionController {

    private final RefaccionDAO refaccionDAO = new RefaccionDAO();

    public String consultarProximoCodigo() throws SQLException {
        return refaccionDAO.consultarProximoCodigo();
    }

    public void guardar(Refaccion r) throws SQLException {
        validarDatos(r);
        if (r.getIdRefaccion() != 0) {
            refaccionDAO.actualizar(r);
        } else if (r.getCodigo() == null || r.getCodigo().isBlank()) {
            refaccionDAO.insertarConCodigoAutomatico(r);
        } else {
            r.setCodigo(Validaciones.codigoRefaccion(r.getCodigo()));
            refaccionDAO.insertar(r);
        }
    }

    public void eliminar(int idRefaccion) throws SQLException {
        refaccionDAO.eliminar(idRefaccion);
    }

    public List<Refaccion> listar() throws SQLException {
        return refaccionDAO.listarTodos();
    }

    public List<Refaccion> listarBajoMinimo() throws SQLException {
        return refaccionDAO.listarBajoMinimo();
    }

    private void validarDatos(Refaccion r) {
        if (r == null) throw new IllegalArgumentException("Captura los datos de la refaccion.");
        r.setNombre(Validaciones.textoObligatorio(r.getNombre(), "El nombre de la refaccion", 100));
        Validaciones.monto(r.getPrecioVenta(), "El precio");
        if (r.getStockActual() < 0 || r.getStockMinimo() < 0
                || r.getStockActual() > 1_000_000 || r.getStockMinimo() > 1_000_000) {
            throw new IllegalArgumentException("El stock debe estar entre 0 y 1,000,000 unidades.");
        }
    }
}
