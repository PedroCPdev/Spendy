package dev.pedro.gastos.savings;

import dev.pedro.gastos.shared.FieldValidationException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavingsService {

    private final SavingsRepository repository;
    private final Clock clock;

    public SavingsService(SavingsRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Savings get(UUID userId) {
        return repository.findById(userId).orElseGet(() -> Savings.empty(userId, YearMonth.now(clock)));
    }

    /** Salvar reinicia a projeção no mês atual: o valor informado é o saldo de hoje. */
    @Transactional
    public Savings update(UUID userId, SavingsRequest request) {
        var option = parseOption(request.option());
        if (option == SavingsOption.CUSTOM && request.customRate() == null) {
            throw new FieldValidationException("customRate", "Informe a taxa ao ano");
        }
        var deposit = request.monthlyDeposit() == null ? BigDecimal.ZERO : request.monthlyDeposit();
        var savings = repository.findById(userId).orElseGet(() -> new Savings(userId));
        savings.update(request.amount(), deposit, option, request.customRate(), YearMonth.now(clock));
        return repository.save(savings);
    }

    private static SavingsOption parseOption(String raw) {
        return Arrays.stream(SavingsOption.values())
                .filter(o -> o.name().equals(raw))
                .findFirst()
                .orElseThrow(() -> new FieldValidationException("option", "Investimento desconhecido"));
    }
}
