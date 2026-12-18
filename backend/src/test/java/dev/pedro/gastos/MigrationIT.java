package dev.pedro.gastos;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Roda a V1, grava dados no formato antigo e confere que a V2 converte as categorias. */
@Testcontainers
class MigrationIT {

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    private Flyway flyway(String target) {
        return Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .target(target)
                .load();
    }

    @Test
    @DisplayName("CAT-07: lançamentos antigos mantêm a categoria após a V2")
    void cat07_migracaoPreservaCategoria() throws Exception {
        flyway("1").migrate();
        var userId = UUID.randomUUID();
        try (var conn = DriverManager.getConnection(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
                var st = conn.createStatement()) {
            st.execute("insert into users (id, name, email, password_hash) values ('%s', 'P', 'p@m.com', 'h')"
                    .formatted(userId));
            st.execute("""
                    insert into transactions (id, user_id, type, category, description, amount, occurred_on) values
                    ('%s', '%s', 'EXPENSE', 'EDUCACAO', 'Curso', 10, '2026-12-01'),
                    ('%s', '%s', 'INCOME', 'OUTRAS_ENTRADAS', 'Venda', 20, '2026-12-02')
                    """.formatted(UUID.randomUUID(), userId, UUID.randomUUID(), userId));

            flyway("latest").migrate();

            var rs = st.executeQuery("""
                    select t.description, c.name, c.type from transactions t
                    join categories c on c.id = t.category_id order by t.occurred_on
                    """);
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString("name")).isEqualTo("Educação");
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString("name")).isEqualTo("Outros");
            assertThat(rs.getString("type")).isEqualTo("INCOME");
            assertThat(rs.next()).isFalse();
        }
    }
}
