package com.app.financeiro.shared.api;

/**
 * Envelope único de resposta, conforme contrato da especificação.
 * Valores monetários são serializados como strings decimais (nunca float/double).
 */
public record ApiResponse<T>(
    boolean success,
    T data,
    String message,
    ApiError error
) {

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, null);
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ok(data, "Operação realizada com sucesso");
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return new ApiResponse<>(false, null, null, new ApiError(code, message));
    }

    public record ApiError(String code, String message) {
    }
}
