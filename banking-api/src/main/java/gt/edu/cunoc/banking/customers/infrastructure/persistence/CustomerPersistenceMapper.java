package gt.edu.cunoc.banking.customers.infrastructure.persistence;

import gt.edu.cunoc.banking.customers.core.readmodel.CustomerDetails;
import gt.edu.cunoc.banking.customers.domain.Customer;

// Traduce entre el modelo de dominio y la entidad JPA.
final class CustomerPersistenceMapper {
    private CustomerPersistenceMapper() { }

    static CustomerJpaEntity toEntity(Customer customer) {
        return new CustomerJpaEntity(customer.getId(), customer.getName(),
            customer.getEmail(), customer.getPhotoReference());
    }

    static Customer toDomain(CustomerJpaEntity entity) {
        return new Customer(entity.getId(), entity.getName(),
            entity.getEmail(), entity.getPhotoReference());
    }

    static CustomerDetails toDetails(CustomerJpaEntity entity) {
        return new CustomerDetails(entity.getId(), entity.getName(),
            entity.getEmail(), entity.getPhotoReference());
    }
}
