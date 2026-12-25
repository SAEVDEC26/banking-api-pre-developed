package gt.edu.cunoc.banking.customers.usecases.uploadphoto.core;

// Tipo y contenido de la imagen: el caso de uso no conoce MultipartFile.
public record UploadCustomerPhotoCommand(Long customerId, String contentType, byte[] content) {
}
