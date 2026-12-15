package edu.unit5.labloans.ports.out;

import java.time.Instant;

/** Fuente del "ahora". En producción es el reloj del sistema; en pruebas, uno fijo/controlable. */
@FunctionalInterface
public interface ClockPort {

    Instant now();
}
