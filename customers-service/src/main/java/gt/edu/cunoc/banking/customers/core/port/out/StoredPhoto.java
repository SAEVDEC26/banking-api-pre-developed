package gt.edu.cunoc.banking.customers.core.port.out;

// Lo que devuelve el almacenamiento al leer una fotografía.
public record StoredPhoto(String contentType, byte[] content) {
}
