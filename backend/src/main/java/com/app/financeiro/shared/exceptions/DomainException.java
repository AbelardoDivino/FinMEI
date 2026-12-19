package com.app.financeiro.shared.exceptions;

/** Exceção de domínio com código estável para o contrato de erro da API. */
public class DomainException extends RuntimeException {

    private final String code;

    public DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static DomainException emailAlreadyUsed() {
        return new DomainException("EMAIL_ALREADY_USED", "E-mail já cadastrado");
    }

    public static DomainException invalidCredentials() {
        return new DomainException("INVALID_CREDENTIALS", "E-mail ou senha inválidos");
    }

    public static DomainException invalidToken() {
        return new DomainException("INVALID_TOKEN", "Token inválido ou expirado");
    }

    public static DomainException tooManyAttempts() {
        return new DomainException("TOO_MANY_ATTEMPTS", "Muitas tentativas. Tente novamente mais tarde");
    }

    public static DomainException userNotFound() {
        return new DomainException("USER_NOT_FOUND", "Usuário não encontrado");
    }
}
