package dev.pedro.gastos.shared;

/** Regra de negócio violada num campo específico; vira 400 com o erro no campo. */
public class FieldValidationException extends RuntimeException {

    private final String field;

    public FieldValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
