package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.banking.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

// Las restricciones de las migraciones, probadas en PostgreSQL y sin pasar por el dominio:
// son la última defensa si un error en el código intenta guardar datos inválidos.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseConstraintsIT {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void flywayAppliesEveryMigrationOnPostgres() {
        assertThat(jdbc.sql("SELECT MAX(CAST(version AS INTEGER)) FROM flyway_schema_history WHERE success")
            .query(String.class).single()).isEqualTo("11");
    }

    @Test
    void rejectsNegativeBalance() {
        long customer = insertCustomer("saldo.negativo@example.test");

        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance) VALUES (:customer, 'SAVINGS', -0.01)
                """).param("customer", customer).update())
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasMessageContaining("ck_accounts_balance");
    }

    @Test
    void rejectsUnknownCurrency() {
        long customer = insertCustomer("moneda.desconocida@example.test");

        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance, currency)
                VALUES (:customer, 'SAVINGS', 0, 'EUR')
                """).param("customer", customer).update())
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasMessageContaining("ck_accounts_currency");
    }

    @Test
    void rejectsDuplicateEmail() {
        insertCustomer("correo.repetido@example.test");

        assertThatThrownBy(() -> insertCustomer("correo.repetido@example.test"))
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasMessageContaining("uk_customers_email");
    }

    private long insertCustomer(String email) {
        return jdbc.sql("INSERT INTO customers (name, email) VALUES ('Cliente Restricciones', :email) RETURNING id")
            .param("email", email).query(Long.class).single();
    }
}
