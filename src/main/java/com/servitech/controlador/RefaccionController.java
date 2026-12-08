package com.servitech.controlador;

import com.servitech.datos.RefaccionDAO;
import com.servitech.modelo.Refaccion;
import com.servitech.util.Validaciones;
import java.sql.SQLException;
import java.util.List;

/** Controlador de inventario de refacciones (RQF18-RQF21). */
public class RefaccionController {

    private final RefaccionDAO refaccionDAO = new RefaccionDAO();

    public void guardar(Refaccion r) throws SQLException {
        validar(r);
        if (r.getIdRefaccion() == 0) {
            refaccionDAO.insertar(r);
        } else {
            refaccionDAO.actualizar(r);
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

    private void validar(Refaccion r) {
        if (r == null) throw new IllegalArgumentException("Captura los datos de la refaccion.");
        r.setCodigo(Validaciones.codigoRefaccion(r.getCodigo()));
        r.setNombre(Validaciones.textoObligatorio(r.getNombre(), "El nombre de la refaccion", 100));
        Validaciones.monto(r.getPrecioVenta(), "El precio");
        if (r.getStockActual() < 0 || r.getStockMinimo() < 0
                || r.getStockActual() > 1_000_000 || r.getStockMinimo() > 1_000_000) {
            throw new IllegalArgumentException("El stock debe estar entre 0 y 1,000,000 unidades.");
        }
    }
}
