package dev.pedro.gastos;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Roda as migrações até uma versão, grava dados no formato antigo e confere a conversão das seguintes. */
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

    @Test
    @DisplayName("GUA-20: a reserva vira a primeira caixinha e os movimentos apontam para ela após a V7")
    void gua20_migracaoCaixinhas() throws Exception {
        // Schema próprio: o teste da V2 migra o "public" até a última versão.
        var flyway = Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .schemas("gua20");
        flyway.target("6").load().migrate();
        var withSavings = UUID.randomUUID();
        var onlyMovements = UUID.randomUUID();
        try (var conn = DriverManager.getConnection(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
                var st = conn.createStatement()) {
            st.execute("set search_path to gua20");
            st.execute("""
                    insert into users (id, name, email, password_hash) values
                    ('%s', 'A', 'a@m.com', 'h'), ('%s', 'B', 'b@m.com', 'h')
                    """.formatted(withSavings, onlyMovements));
            st.execute("""
                    insert into savings (user_id, amount, investment, custom_rate, start_month) values
                    ('%s', 2000.50, 'CUSTOM', 12.50, '2026-10-01')
                    """.formatted(withSavings));
            st.execute("""
                    insert into savings_movements (id, user_id, type, amount, occurred_on) values
                    ('%s', '%s', 'DEPOSIT', 500, '2026-11-10'),
                    ('%s', '%s', 'WITHDRAWAL', 100, '2026-12-02'),
                    ('%s', '%s', 'DEPOSIT', 300, '2026-09-15')
                    """.formatted(
                            UUID.randomUUID(), withSavings,
                            UUID.randomUUID(), withSavings,
                            UUID.randomUUID(), onlyMovements));

            flyway.target("latest").load().migrate();

            var rs = st.executeQuery("""
                    select b.user_id, b.name, b.amount, b.investment, b.custom_rate, b.start_month,
                           (select count(*) from savings_movements m where m.box_id = b.id) as moves
                    from savings_boxes b order by b.start_month desc
                    """);
            assertThat(rs.next()).isTrue();
            assertThat(rs.getObject("user_id")).isEqualTo(withSavings);
            assertThat(rs.getString("name")).isNull();
            assertThat(rs.getBigDecimal("amount")).isEqualByComparingTo(new BigDecimal("2000.50"));
            assertThat(rs.getString("investment")).isEqualTo("CUSTOM");
            assertThat(rs.getBigDecimal("custom_rate")).isEqualByComparingTo(new BigDecimal("12.50"));
            assertThat(rs.getObject("start_month", LocalDate.class)).isEqualTo(LocalDate.of(2026, 10, 1));
            assertThat(rs.getInt("moves")).isEqualTo(2);
            assertThat(rs.next()).isTrue();
            assertThat(rs.getObject("user_id")).isEqualTo(onlyMovements);
            assertThat(rs.getBigDecimal("amount")).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(rs.getString("investment")).isEqualTo("NUBANK_CAIXINHA");
            assertThat(rs.getObject("start_month", LocalDate.class)).isEqualTo(LocalDate.of(2026, 9, 1));
            assertThat(rs.getInt("moves")).isEqualTo(1);
            assertThat(rs.next()).isFalse();

            var orphans = st.executeQuery("select count(*) from savings_movements where box_id is null");
            orphans.next();
            assertThat(orphans.getInt(1)).isZero();
            var table = st.executeQuery("select to_regclass('gua20.savings')");
            table.next();
            assertThat(table.getObject(1)).isNull();
        }
    }
}
