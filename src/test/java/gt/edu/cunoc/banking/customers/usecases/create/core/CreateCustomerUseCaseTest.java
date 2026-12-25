package gt.edu.cunoc.banking.customers.usecases.create.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerRegistered;
import gt.edu.cunoc.banking.customers.core.exception.DuplicateCustomerEmailException;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.domain.Customer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

// Pruebas unitarias sin Spring: el puerto y el publicador son dobles escritos a mano.
class CreateCustomerUseCaseTest {

    private final FakeCustomerRepository customers = new FakeCustomerRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final CreateCustomerUseCase useCase = new CreateCustomerUseCase(customers, events);

    @Test
    void registersCustomerWithNormalizedEmailAndPublishesEvent() {
        CreateCustomerResult result = useCase.execute(
            new CreateCustomerCommand("  Ana Lopez  ", "  ANA.LOPEZ@EXAMPLE.COM "));

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("Ana Lopez");
        assertThat(result.email()).isEqualTo("ana.lopez@example.com");
        assertThat(result.photoReference()).isNull();
        assertThat(customers.saved).hasSize(1);
        assertThat(customers.saved.getFirst().getEmail()).isEqualTo("ana.lopez@example.com");
        assertThat(events.published)
            .singleElement().isInstanceOfSatisfying(CustomerRegistered.class, event -> {
                assertThat(event.customerId()).isEqualTo(1L);
                assertThat(event.email()).isEqualTo("ana.lopez@example.com");
            });
    }

    @Test
    void rejectsDuplicateEmailWithoutSavingOrPublishing() {
        customers.save(new Customer("Bruno Diaz", "bruno.diaz@example.com"));

        assertThatThrownBy(() -> useCase.execute(
                new CreateCustomerCommand("Bruno Duplicado", "Bruno.Diaz@Example.com")))
            .isInstanceOf(DuplicateCustomerEmailException.class);

        assertThat(customers.saved).hasSize(1);
        assertThat(events.published).isEmpty();
    }

    private static final class FakeCustomerRepository implements ICustomerRepository {
        private final List<Customer> saved = new ArrayList<>();

        @Override
        public Customer save(Customer customer) {
            Customer stored = new Customer((long) saved.size() + 1, customer.getName(),
                customer.getEmail(), customer.getPhotoReference());
            saved.add(stored);
            return stored;
        }

        @Override
        public Optional<Customer> findById(Long id) {
            return saved.stream().filter(c -> c.getId().equals(id)).findFirst();
        }

        @Override
        public boolean existsByEmail(String email) {
            return saved.stream().anyMatch(c -> c.getEmail().equals(email));
        }
    }

    private static final class RecordingEventPublisher implements ApplicationEventPublisher {
        private final List<Object> published = new ArrayList<>();

        @Override
        public void publishEvent(Object event) {
            published.add(event);
        }
    }
}
