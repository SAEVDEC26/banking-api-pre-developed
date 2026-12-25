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
            .query(String.class).single()).isEqualTo("4");
    }

    @Test
    void rejectsNegativeBalance() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance) VALUES (1, 'SAVINGS', -0.01)
                """).update())
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasMessageContaining("ck_accounts_balance");
    }

    @Test
    void rejectsUnknownCurrency() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance, currency)
                VALUES (1, 'SAVINGS', 0, 'EUR')
                """).update())
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasMessageContaining("ck_accounts_currency");
    }

    @Test
    void rejectsHoldingMoreThanTheBalance() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO accounts (customer_id, account_type, balance, held) VALUES (1, 'SAVINGS', 10, 10.01)
                """).update())
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasMessageContaining("ck_accounts_held");
    }
}
