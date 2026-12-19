package dev.pedro.gastos.savings;

import java.math.BigDecimal;

/**
 * Investimentos de renda fixa com a taxa anual bruta projetada para 2027.
 * Base: Focus de 14/12/2026 (Selic 13,75% hoje, 13% no fim de 2027), média Selic 13,40% e CDI 13,30%.
 */
public enum SavingsOption {
    NUBANK_CAIXINHA("Caixinha Nubank", "100% do CDI", "13.30"),
    NUBANK_TURBO("Caixinha Turbo Nubank", "115% do CDI, até R$ 5 mil", "15.30"),
    TESOURO_SELIC("Tesouro Selic", "Selic + 0,10% ao ano", "13.50"),
    CDB_110("CDB 110% do CDI", "110% do CDI", "14.63"),
    LCI_LCA_90("LCI/LCA 90% do CDI", "90% do CDI, isenta de IR", "11.97"),
    POUPANCA("Poupança", "0,5% ao mês + TR", "8.20"),
    CUSTOM("Outro", "Taxa digitada por você", null);

    private final String label;
    private final String description;
    private final BigDecimal annualRate;

    SavingsOption(String label, String description, String annualRate) {
        this.label = label;
        this.description = description;
        this.annualRate = annualRate == null ? null : new BigDecimal(annualRate);
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    /** Percentual ao ano; nulo em CUSTOM. */
    public BigDecimal annualRate() {
        return annualRate;
    }
}
