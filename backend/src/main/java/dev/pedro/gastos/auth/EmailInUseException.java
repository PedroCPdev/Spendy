package dev.pedro.gastos.auth;

public class EmailInUseException extends RuntimeException {

    public EmailInUseException() {
        super("E-mail já cadastrado");
    }
}
