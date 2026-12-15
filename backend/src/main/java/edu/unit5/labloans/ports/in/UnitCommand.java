package edu.unit5.labloans.ports.in;

/** Datos para crear o editar una unidad. */
public record UnitCommand(String code, String name, String type, String description) {
}
