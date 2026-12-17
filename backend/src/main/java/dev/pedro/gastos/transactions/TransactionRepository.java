package dev.pedro.gastos.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    List<Transaction> findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescCreatedAtDesc(
            UUID userId, LocalDate start, LocalDate end);

    Optional<Transaction> findByIdAndUserId(UUID id, UUID userId);

    @Query("""
            select t.category as category, sum(t.amount) as total
            from Transaction t
            where t.userId = :userId and t.occurredOn between :start and :end
            group by t.category
            """)
    List<CategoryTotal> totalsByCategory(
            @Param("userId") UUID userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    interface CategoryTotal {
        Category getCategory();

        BigDecimal getTotal();
    }
}
