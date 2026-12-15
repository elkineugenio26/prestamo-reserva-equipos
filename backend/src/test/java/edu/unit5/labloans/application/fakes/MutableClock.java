package edu.unit5.labloans.application.fakes;

import java.time.Duration;
import java.time.Instant;

import edu.unit5.labloans.ports.out.ClockPort;

/** Reloj controlable para pruebas deterministas. */
public class MutableClock implements ClockPort {

    private Instant now;

    public MutableClock(Instant start) {
        this.now = start;
    }

    @Override
    public Instant now() {
        return now;
    }

    public void set(Instant instant) {
        this.now = instant;
    }

    public void advance(Duration duration) {
        this.now = now.plus(duration);
    }
}
