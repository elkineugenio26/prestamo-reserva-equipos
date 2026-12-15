package edu.unit5.labloans.domain.model;

public enum RequestAction {
    APROBAR("aprobar"),
    RECHAZAR("rechazar"),
    CANCELAR("cancelar"),
    ENTREGAR("registrar la entrega de"),
    DEVOLVER("registrar la devolución de");

    private final String verb;

    RequestAction(String verb) {
        this.verb = verb;
    }

    public String verb() {
        return verb;
    }
}
