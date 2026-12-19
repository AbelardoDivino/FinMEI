package com.app.financeiro.receivables.dto;

import com.app.financeiro.receivables.model.Receivable;
import com.app.financeiro.receivables.model.ReceivableStatus;

import java.math.RoundingMode;
import java.time.LocalDate;

public record ReceivableResponse(
    String id,
    String clientId,
    String clientName,
    String description,
    String amount,
    String dueDate,
    ReceivableStatus status,
    String linkedTransactionId,
    String updatedBy,
    String updatedAt,
    String whatsappUrl,
    String note
) {
    public static ReceivableResponse from(Receivable rec) {
        ReceivableStatus status = rec.getStatus();
        if (status == ReceivableStatus.PENDING && rec.getDueDate() != null
            && rec.getDueDate().isBefore(LocalDate.now(java.time.ZoneOffset.UTC))) {
            status = ReceivableStatus.OVERDUE; // calculado na leitura, sem mutar o documento
        }
        String message = "Olá! Segue a cobrança referente a \"" + rec.getDescription()
            + "\", no valor de R$ " + rec.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString()
            + ", com vencimento em " + rec.getDueDate() + ". Por favor, confirme o recebimento. Obrigado!";
        String url = "https://wa.me/?text=" + java.net.URLEncoder.encode(
            message, java.nio.charset.StandardCharsets.UTF_8);

        return new ReceivableResponse(
            rec.getId(), rec.getClientId(), rec.getClientName(), rec.getDescription(),
            rec.getAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
            rec.getDueDate() == null ? null : rec.getDueDate().toString(),
            status, rec.getLinkedTransactionId(), rec.getUpdatedBy(),
            rec.getUpdatedAt() == null ? null : rec.getUpdatedAt().toString(),
            url,
            "O link abre uma conversa com mensagem preparada; a mensagem NÃO é enviada automaticamente."
        );
    }
}
