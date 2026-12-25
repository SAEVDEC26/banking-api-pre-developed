package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import gt.edu.cunoc.banking.notifications.core.port.out.IContactRepository;
import gt.edu.cunoc.banking.notifications.domain.Contact;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ContactJdbcAdapter implements IContactRepository {

    private final JdbcClient jdbc;

    ContactJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(Contact contact) {
        int updated = jdbc.sql("""
                UPDATE contacts SET name = :name, email = :email, updated_at = :updatedAt
                WHERE customer_id = :id AND updated_at <= :updatedAt
                """)
            .params(paramsOf(contact)).update();
        if (updated == 0) {
            // No existía, o el que hay es más reciente: en ese caso ON CONFLICT lo deja como está.
            jdbc.sql("""
                    INSERT INTO contacts (customer_id, name, email, updated_at)
                    VALUES (:id, :name, :email, :updatedAt) ON CONFLICT DO NOTHING
                    """)
                .params(paramsOf(contact)).update();
        }
    }

    @Override
    public Optional<Contact> findByCustomerId(Long customerId) {
        return jdbc.sql("SELECT customer_id, name, email, updated_at FROM contacts WHERE customer_id = :id")
            .param("id", customerId)
            .query((row, n) -> new Contact(row.getLong("customer_id"), row.getString("name"), row.getString("email"),
                row.getObject("updated_at", OffsetDateTime.class).toInstant()))
            .optional();
    }

    private static Map<String, Object> paramsOf(Contact contact) {
        return Map.of("id", contact.customerId(), "name", contact.name(), "email", contact.email(),
            "updatedAt", contact.updatedAt().atOffset(ZoneOffset.UTC));
    }
}
