package dev.pedro.gastos.transactions;

/** Alcance da exclusão de uma ocorrência recorrente. Em lançamento comum os dois excluem só ele. */
public enum DeleteScope {
    /** Só esta ocorrência; a série continua nos meses seguintes. */
    ONE,
    /** Esta e as seguintes; a série é encerrada. */
    FOLLOWING
}
