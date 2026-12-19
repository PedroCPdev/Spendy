package dev.pedro.gastos.savings;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavingsService {

    private final SavingsRepository repository;
    private final SavingsMovementRepository movements;
    private final Clock clock;

    public SavingsService(SavingsRepository repository, SavingsMovementRepository movements, Clock clock) {
        this.repository = repository;
        this.movements = movements;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Savings get(UUID userId) {
        return repository.findById(userId).orElseGet(() -> Savings.empty(userId, YearMonth.now(clock)));
    }

    /** O mês de início é o do primeiro salvamento: trocar o investimento depois não move o valor inicial. */
    @Transactional
    public Savings update(UUID userId, SavingsRequest request) {
        var option = parseOption(request.option());
        if (option == SavingsOption.CUSTOM && request.customRate() == null) {
            throw new FieldValidationException("customRate", "Informe a taxa ao ano");
        }
        var savings = repository.findById(userId).orElseGet(() -> new Savings(userId));
        savings.update(request.amount(), option, request.customRate(), YearMonth.now(clock));
        return repository.save(savings);
    }

    @Transactional(readOnly = true)
    public List<SavingsMovement> movements(UUID userId) {
        return movements.findByUserIdOrderByDateDescCreatedAtDesc(userId);
    }

    @Transactional
    public SavingsMovement addMovement(UUID userId, MovementRequest request) {
        return movements.save(new SavingsMovement(userId, request.type(), request.amount(), request.date()));
    }

    @Transactional
    public void deleteMovement(UUID userId, UUID id) {
        var movement = movements
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Movimento não encontrado"));
        movements.delete(movement);
    }

    /** Aportes menos resgates do mês: o resumo desconta do saldo. */
    @Transactional(readOnly = true)
    public BigDecimal savedIn(UUID userId, YearMonth month) {
        return movements.netBetween(userId, month.atDay(1), month.atEndOfMonth());
    }

    private static SavingsOption parseOption(String raw) {
        return Arrays.stream(SavingsOption.values())
                .filter(o -> o.name().equals(raw))
                .findFirst()
                .orElseThrow(() -> new FieldValidationException("option", "Investimento desconhecido"));
    }
}
