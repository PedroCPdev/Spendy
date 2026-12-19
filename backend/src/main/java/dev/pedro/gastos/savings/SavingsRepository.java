package dev.pedro.gastos.savings;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavingsRepository extends JpaRepository<Savings, UUID> {}
