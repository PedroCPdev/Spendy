package dev.pedro.gastos.transactions;

import static dev.pedro.gastos.transactions.TransactionType.EXPENSE;
import static dev.pedro.gastos.transactions.TransactionType.INCOME;

/** Lista fixa de categorias; cada uma pertence a um tipo de lançamento. */
public enum Category {
    COMIDA(EXPENSE, "Comida"),
    TRANSPORTE(EXPENSE, "Transporte"),
    LAZER(EXPENSE, "Lazer"),
    EDUCACAO(EXPENSE, "Educação"),
    SAUDE(EXPENSE, "Saúde"),
    MORADIA(EXPENSE, "Moradia"),
    CONTAS(EXPENSE, "Contas"),
    COMPRAS(EXPENSE, "Compras"),
    OUTROS(EXPENSE, "Outros"),
    FREELANCE(INCOME, "Freelance"),
    INVESTIMENTOS(INCOME, "Investimentos"),
    PRESENTE(INCOME, "Presente"),
    REEMBOLSO(INCOME, "Reembolso"),
    OUTRAS_ENTRADAS(INCOME, "Outros");

    private final TransactionType type;
    private final String label;

    Category(TransactionType type, String label) {
        this.type = type;
        this.label = label;
    }

    public TransactionType type() {
        return type;
    }

    public String label() {
        return label;
    }
}
