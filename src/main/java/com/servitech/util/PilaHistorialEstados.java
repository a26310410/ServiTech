package com.servitech.util;

import com.servitech.modelo.HistorialEstado;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * ESTRUCTURA DE DATOS 2: Pila (LIFO).
 *
 * Se usa para reconstruir la linea de tiempo de cambios de estado de una
 * orden de servicio (pantalla "Consulta y seguimiento de orden por folio")
 * y para permitir deshacer el ultimo cambio de estado registrado.
 */
public class PilaHistorialEstados {

    private final Deque<HistorialEstado> pila = new ArrayDeque<>();

    /** Apila un nuevo cambio de estado (queda hasta arriba = el mas reciente). */
    public void apilar(HistorialEstado historial) {
        pila.push(historial);
    }

    /** Quita y devuelve el cambio de estado mas reciente (para "deshacer"). */
    public HistorialEstado desapilar() {
        return pila.pop();
    }

    /** Consulta el cambio de estado mas reciente sin quitarlo de la pila. */
    public HistorialEstado verUltimo() {
        return pila.peek();
    }

    public boolean estaVacia() {
        return pila.isEmpty();
    }

    public int tamanio() {
        return pila.size();
    }

    public Deque<HistorialEstado> obtenerPila() {
        return pila;
    }

    public void limpiar() {
        pila.clear();
    }

    /** Carga el historial (ordenado ascendente por fecha) apilando en ese orden,
     *  de modo que el ultimo evento cronologico quede hasta arriba de la pila. */
    public void cargarDesdeHistorialCronologico(List<HistorialEstado> historialAscendente) {
        pila.clear();
        for (HistorialEstado h : historialAscendente) {
            pila.push(h);
        }
    }
}
