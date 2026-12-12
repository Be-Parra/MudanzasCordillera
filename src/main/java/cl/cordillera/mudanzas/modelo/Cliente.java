package cl.cordillera.mudanzas.modelo;

/**
 * Entidad relacionada (C4). Un cliente puede tener varios servicios;
 * cada Servicio guarda una REFERENCIA a su Cliente (colaboración entre objetos).
 */
public class Cliente {

    // Atributos privados y tipados (encapsulamiento)
    private final String rut;          // final: es el identificador, no cambia
    private String nombreCompleto;
    private String telefono;

    public Cliente(String rut, String nombreCompleto, String telefono) {
        if (rut == null || rut.isBlank()) {
            throw new IllegalArgumentException("El RUT es obligatorio");
        }
        this.rut = rut;
        setNombreCompleto(nombreCompleto);
        setTelefono(telefono);
    }

    public String getRut() {
        return rut;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        this.nombreCompleto = nombreCompleto.trim();
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        // El setter protege el estado del objeto: 9 dígitos y comienza con 9
        if (telefono == null || !telefono.matches("9\\d{8}")) {
            throw new IllegalArgumentException("Teléfono inválido");
        }
        this.telefono = telefono;
    }

    // Dos clientes son el mismo si tienen el mismo RUT
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Cliente)) {
            return false;
        }
        return rut.equals(((Cliente) otro).rut);
    }

    @Override
    public int hashCode() {
        return rut.hashCode();
    }

    @Override
    public String toString() {
        return nombreCompleto + " (" + rut + ")"; // texto que se ve en el ComboBox
    }
}
