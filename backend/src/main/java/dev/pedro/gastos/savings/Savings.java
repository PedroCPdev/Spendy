package dev.pedro.gastos.savings;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Entity
@Table(name = "savings")
public class Savings {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    private BigDecimal amount;

    @Column(name = "monthly_deposit")
    private BigDecimal monthlyDeposit;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment")
    private SavingsOption option;

    @Column(name = "custom_rate")
    private BigDecimal customRate;

    /** Primeiro dia do mês em que o valor foi informado: a projeção conta a partir dele. */
    @Column(name = "start_month")
    private LocalDate startMonth;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Savings() {}

    public Savings(UUID userId) {
        this.userId = userId;
    }

    /** Valores de quem nunca salvou: nada guardado, Caixinha Nubank, começando no mês atual. */
    static Savings empty(UUID userId, YearMonth month) {
        var savings = new Savings(userId);
        savings.update(BigDecimal.ZERO, BigDecimal.ZERO, SavingsOption.NUBANK_CAIXINHA, null, month);
        return savings;
    }

    void update(
            BigDecimal amount,
            BigDecimal monthlyDeposit,
            SavingsOption option,
            BigDecimal customRate,
            YearMonth startMonth) {
        this.amount = amount;
        this.monthlyDeposit = monthlyDeposit;
        this.option = option;
        this.customRate = option == SavingsOption.CUSTOM ? customRate : null;
        this.startMonth = startMonth.atDay(1);
        this.updatedAt = Instant.now();
    }

    public UUID getUserId() {
        return userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getMonthlyDeposit() {
        return monthlyDeposit;
    }

    public SavingsOption getOption() {
        return option;
    }

    public BigDecimal getCustomRate() {
        return customRate;
    }

    public YearMonth getStartMonth() {
        return YearMonth.from(startMonth);
    }

    /** Taxa anual efetiva: a do investimento ou a digitada em CUSTOM. */
    public BigDecimal annualRate() {
        return option == SavingsOption.CUSTOM ? customRate : option.annualRate();
    }
}
