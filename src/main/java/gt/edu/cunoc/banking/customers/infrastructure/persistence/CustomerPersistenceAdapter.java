package gt.edu.cunoc.banking.customers.infrastructure.persistence;

import gt.edu.cunoc.banking.customers.core.readmodel.CustomerDetails;
import gt.edu.cunoc.banking.customers.core.readmodel.CustomerPage;
import gt.edu.cunoc.banking.customers.core.readmodel.CustomerSearchFilter;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.ICustomerLookup;
import gt.edu.cunoc.banking.customers.core.exception.DuplicateCustomerEmailException;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerQueryRepository;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.domain.Customer;
import java.util.Locale;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

// Adaptador de salida: implementa el puerto con Spring Data JPA.
@Component
class CustomerPersistenceAdapter implements ICustomerRepository, ICustomerQueryRepository, ICustomerLookup {
    private final CustomerJpaRepository jpa;

    CustomerPersistenceAdapter(CustomerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Customer save(Customer customer) {
        try {
            CustomerJpaEntity saved = jpa.save(CustomerPersistenceMapper.toEntity(customer));
            return CustomerPersistenceMapper.toDomain(saved);
        } catch (DataIntegrityViolationException ex) {
            if (violatesEmailUniqueness(ex)) {
                throw new DuplicateCustomerEmailException(customer.getEmail());
            }
            throw ex;
        }
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return jpa.findById(id).map(CustomerPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpa.existsByEmail(email);
    }

    @Override
    public boolean existsById(Long id) {
        return jpa.existsById(id);
    }

    @Override
    public Optional<CustomerSummary> findSummaryById(Long id) {
        return jpa.findById(id).map(e -> new CustomerSummary(e.getId(), e.getName(), e.getEmail()));
    }

    @Override
    public Optional<CustomerDetails> findDetailsById(Long id) {
        return jpa.findById(id).map(CustomerPersistenceMapper::toDetails);
    }

    @Override
    public CustomerPage findDetails(CustomerSearchFilter search) {
        Sort.Direction direction = search.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, search.sortProperty());
        if (!"id".equals(search.sortProperty())) {
            sort = sort.and(Sort.by("id"));   // desempate: el orden es estable entre páginas
        }
        Pageable pageable = PageRequest.of(search.page(), search.size(), sort);
        Page<CustomerJpaEntity> result = search.name() == null
            ? jpa.findAll(pageable)
            : jpa.findByNameContainingIgnoreCase(search.name(), pageable);
        return new CustomerPage(
            result.getContent().stream().map(CustomerPersistenceMapper::toDetails).toList(),
            result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    // Solo la restricción única del correo se traduce a una excepción del core.
    private static boolean violatesEmailUniqueness(DataIntegrityViolationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && violation.getConstraintName() != null
                    && violation.getConstraintName().toLowerCase(Locale.ROOT)
                        .contains(CustomerJpaEntity.EMAIL_UNIQUE_CONSTRAINT)) {
                return true;
            }
        }
        return false;
    }
}
