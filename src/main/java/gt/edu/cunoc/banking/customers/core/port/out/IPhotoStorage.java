package gt.edu.cunoc.banking.customers.core.port.out;

import java.util.Optional;

// Puerto: guarda y lee la fotografía de un cliente en un almacenamiento de objetos.
// Lo usan dos casos de uso (subir y descargar), por eso vive en core/port/out.
// Recibe bytes y tipo: el MultipartFile se queda en la capa web.
public interface IPhotoStorage {

    // Devuelve la referencia (clave del objeto) con la que se lee después.
    String store(Long customerId, String contentType, byte[] content);

    Optional<StoredPhoto> load(String reference);
}
