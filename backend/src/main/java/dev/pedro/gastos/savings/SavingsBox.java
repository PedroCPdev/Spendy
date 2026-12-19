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

/** Uma caixinha: valor inicial, investimento e mês de início próprios. */
@Entity
@Table(name = "savings_boxes")
public class SavingsBox {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    private String name;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment")
    private SavingsOption option;

    @Column(name = "custom_rate")
    private BigDecimal customRate;

    /** Primeiro dia do mês de criação: a projeção conta a partir dele. */
    @Column(name = "start_month")
    private LocalDate startMonth;

    @Column(name = "created_at")
    private Instant createdAt;

    protected SavingsBox() {}

    public SavingsBox(UUID userId, YearMonth startMonth) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.startMonth = startMonth.atDay(1);
        this.createdAt = Instant.now();
    }

    /** Nome em branco vira nulo; a taxa digitada só fica em CUSTOM. O mês de início não muda. */
    void update(String name, BigDecimal amount, SavingsOption option, BigDecimal customRate) {
        this.name = name == null || name.isBlank() ? null : name.strip();
        this.amount = amount;
        this.option = option;
        this.customRate = option == SavingsOption.CUSTOM ? customRate : null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getAmount() {
        return amount;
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
