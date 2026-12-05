package com.servitech.util;

import com.servitech.modelo.OrdenServicio;
import java.util.LinkedList;
import java.util.Queue;

/**
 * ESTRUCTURA DE DATOS 1: Cola (FIFO).
 *
 * Gestiona el orden de atencion de los equipos pendientes de diagnostico o
 * reparacion (RQF13) en la vista del Tecnico. El primer equipo que llega al
 * taller es el primero en ser atendido, tal como ocurre en la realidad.
 */
public class ColaEquiposPendientes {

    private final Queue<OrdenServicio> cola = new LinkedList<>();

    /** Agrega una orden al final de la cola de espera. */
    public void encolar(OrdenServicio orden) {
        cola.offer(orden);
    }

    /** Saca de la cola la orden que le toca atender (la mas antigua) y la devuelve. */
    public OrdenServicio atenderSiguiente() {
        return cola.poll();
    }

    /** Consulta cual es la siguiente orden a atender sin sacarla de la cola. */
    public OrdenServicio verSiguiente() {
        return cola.peek();
    }

    public boolean estaVacia() {
        return cola.isEmpty();
    }

    public int tamanio() {
        return cola.size();
    }

    public Queue<OrdenServicio> obtenerCola() {
        return cola;
    }

    public void limpiar() {
        cola.clear();
    }

    /** Reemplaza el contenido de la cola con una nueva lista de ordenes (recarga desde BD). */
    public void cargar(Iterable<OrdenServicio> ordenes) {
        cola.clear();
        for (OrdenServicio o : ordenes) cola.offer(o);
    }
}
