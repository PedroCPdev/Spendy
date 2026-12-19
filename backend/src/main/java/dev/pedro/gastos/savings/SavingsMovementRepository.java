package dev.pedro.gastos.savings;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SavingsMovementRepository extends JpaRepository<SavingsMovement, UUID> {

    List<SavingsMovement> findByUserIdOrderByDateDescCreatedAtDesc(UUID userId);

    void deleteByBoxId(UUID boxId);

    Optional<SavingsMovement> findByIdAndUserId(UUID id, UUID userId);

    /** Aportes menos resgates no período; zero sem movimentos. */
    @Query("""
            select coalesce(sum(case when m.type = dev.pedro.gastos.savings.MovementType.DEPOSIT
                                     then m.amount else -m.amount end), 0)
            from SavingsMovement m
            where m.userId = :userId and m.date between :from and :to""")
    BigDecimal netBetween(@Param("userId") UUID userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
