package com.servitech.util;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.JInternalFrame;
import javax.swing.SwingUtilities;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;

/**
 * Bus ligero de eventos para sincronizar en tiempo real todas las ventanas
 * internas abiertas cuando cambian clientes, ordenes o inventario.
 */
public final class EventosSistema {

    public enum Tema {
        CLIENTES,
        ORDENES,
        INVENTARIO
    }

    private static final Map<Tema, List<Runnable>> SUSCRIPTORES = new EnumMap<>(Tema.class);

    static {
        for (Tema tema : Tema.values()) {
            SUSCRIPTORES.put(tema, new CopyOnWriteArrayList<>());
        }
    }

    private EventosSistema() {
    }

    /**
     * Suscribe una ventana interna a uno o varios temas y limpia la suscripcion
     * automaticamente cuando la ventana se cierra.
     */
    public static void suscribir(JInternalFrame ventana, Runnable accion, Tema... temas) {
        Runnable tareaSegura = () -> {
            if (!ventana.isClosed()) {
                accion.run();
            }
        };

        for (Tema tema : temas) {
            SUSCRIPTORES.get(tema).add(tareaSegura);
        }

        ventana.addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                for (Tema tema : temas) {
                    SUSCRIPTORES.get(tema).remove(tareaSegura);
                }
            }
        });
    }

    /** Notifica a todas las ventanas suscritas a los temas indicados. */
    public static void notificar(Tema... temas) {
        Set<Runnable> pendientes = new LinkedHashSet<>();
        for (Tema tema : temas) {
            pendientes.addAll(SUSCRIPTORES.get(tema));
        }
        if (pendientes.isEmpty()) return;

        Runnable ejecucion = () -> {
            for (Runnable r : pendientes) {
                r.run();
            }
        };

        if (SwingUtilities.isEventDispatchThread()) {
            ejecucion.run();
        } else {
            SwingUtilities.invokeLater(ejecucion);
        }
    }
}