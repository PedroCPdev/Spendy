package dev.pedro.gastos.transactions;

import dev.pedro.gastos.categories.Category;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecurrenceRepository extends JpaRepository<Recurrence, UUID> {

    /**
     * Séries do usuário que ainda não chegaram ao mês alvo, travadas com FOR UPDATE. Uma segunda transação
     * espera a primeira terminar e o Postgres reavalia o filtro: a série já avançada não volta.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Recurrence r where r.userId = :userId and r.generatedThrough < :target")
    List<Recurrence> lockPending(@Param("userId") UUID userId, @Param("target") LocalDate target);

    @Modifying
    @Query("update Recurrence r set r.category = :to where r.category = :from")
    int moveCategory(@Param("from") Category from, @Param("to") Category to);
}
