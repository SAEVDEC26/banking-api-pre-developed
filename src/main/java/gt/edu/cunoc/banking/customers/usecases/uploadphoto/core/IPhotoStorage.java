package gt.edu.cunoc.banking.customers.usecases.uploadphoto.core;

// Puerto: guarda la fotografía de un cliente y devuelve una referencia para consultarla.
// Recibe solo metadatos: el MultipartFile se queda en la capa web.
public interface IPhotoStorage {

    String store(Long customerId, String contentType, long size);
}
