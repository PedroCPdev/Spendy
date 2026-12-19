package dev.pedro.gastos.savings;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavingsBoxRepository extends JpaRepository<SavingsBox, UUID> {

    List<SavingsBox> findByUserIdOrderByCreatedAtAsc(UUID userId);

    Optional<SavingsBox> findByIdAndUserId(UUID id, UUID userId);
}
