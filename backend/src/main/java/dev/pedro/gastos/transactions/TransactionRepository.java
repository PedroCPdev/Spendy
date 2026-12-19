package dev.pedro.gastos.transactions;

import dev.pedro.gastos.categories.Category;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    // Carrega a categoria junto: a lista mostra nome e cor sem uma query por lançamento.
    @EntityGraph(attributePaths = "category")
    List<Transaction> findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescCreatedAtDesc(
            UUID userId, LocalDate start, LocalDate end);

    Optional<Transaction> findByIdAndUserId(UUID id, UUID userId);

    List<Transaction> findByRecurrence(Recurrence recurrence);

    List<Transaction> findByRecurrenceAndRecurrenceMonthAfter(Recurrence recurrence, LocalDate month);

    /** Move todos os lançamentos de uma categoria para outra; devolve quantos mudaram. */
    @Modifying
    @Query("update Transaction t set t.category = :to where t.category = :from")
    int moveCategory(@Param("from") Category from, @Param("to") Category to);

    @Query("""
            select c.id as categoryId, c.name as name, c.color as color, c.type as type, sum(t.amount) as total
            from Transaction t join t.category c
            where t.userId = :userId and t.occurredOn between :start and :end
            group by c.id, c.name, c.color, c.type
            """)
    List<CategoryTotal> totalsByCategory(
            @Param("userId") UUID userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    interface CategoryTotal {
        UUID getCategoryId();

        String getName();

        String getColor();

        TransactionType getType();

        BigDecimal getTotal();
    }
}
