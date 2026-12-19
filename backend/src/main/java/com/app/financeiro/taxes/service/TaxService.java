package com.app.financeiro.taxes.service;

import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.taxes.dto.TaxMutationRequest;
import com.app.financeiro.taxes.dto.TaxSummaryResponse;
import com.app.financeiro.taxes.model.TaxReservation;
import com.app.financeiro.taxes.model.TaxRule;
import com.app.financeiro.taxes.repository.TaxReservationRepository;
import com.app.financeiro.taxes.repository.TaxRuleRepository;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

/** Cofre virtual: nunca move ou guarda dinheiro; apenas registra reservas e pagamentos. */
@Service
public class TaxService {

    private final TaxRuleRepository ruleRepository;
    private final TaxReservationRepository reservationRepository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;
    private final Integer dueDay;

    public TaxService(
        TaxRuleRepository ruleRepository,
        TaxReservationRepository reservationRepository,
        TransactionRepository transactionRepository,
        AuditService auditService,
        @Value("${tax.due-day:}") String dueDayRaw
    ) {
        this.ruleRepository = ruleRepository;
        this.reservationRepository = reservationRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.dueDay = (dueDayRaw == null || dueDayRaw.isBlank())
            ? null : Integer.parseInt(dueDayRaw.trim());
    }

    public TaxSummaryResponse summary(String workspaceId) {
        TaxRule rule = currentRule();
        YearMonth competence = YearMonth.now(ZoneOffset.UTC);
        String key = competence.toString();

        LocalDate from = competence.atDay(1);
        LocalDate to = competence.atEndOfMonth();
        List<Transaction> transactions = transactionRepository
            .findByUserIdAndTransactionDateBetween(workspaceId, from, to);
        BigDecimal received = BigDecimal.ZERO;
        for (Transaction tx : transactions) {
            if (tx.getType() == TransactionType.INCOME && tx.getStatus() == TransactionStatus.RECEIVED) {
                received = received.add(tx.getAmount());
            }
        }
        BigDecimal estimated = received.multiply(rule.getRate())
            .setScale(2, RoundingMode.DOWN);

        TaxReservation reservation = reservationRepository
            .findByWorkspaceIdAndCompetence(workspaceId, key)
            .orElseGet(() -> new TaxReservation(workspaceId, key));
        reservation.setEstimatedAmount(estimated);
        reservation.setRuleCode(rule.getCode());
        reservation.setRuleVersion(rule.getVersion());
        reservation.setRuleSource(rule.getSource());
        reservation.setDueDate(dueDateFor(competence));
        reservationRepository.save(reservation);

        List<TaxSummaryResponse.Competence> history = reservationRepository
            .findByWorkspaceIdOrderByCompetenceDesc(workspaceId).stream()
            .map(r -> new TaxSummaryResponse.Competence(
                r.getCompetence(), TaxSummaryResponse.dec(r.getEstimatedAmount()),
                TaxSummaryResponse.dec(r.getReservedAmount()), TaxSummaryResponse.dec(r.getPaidAmount())))
            .toList();

        boolean validated = rule.getRate().compareTo(BigDecimal.ZERO) > 0;
        String note = "Reserva virtual: não guarda nem movimenta dinheiro. " +
            "Regra " + rule.getVersion() + " com origem: " + rule.getSource() + ". " +
            "Não substitui contador.";

        return new TaxSummaryResponse(
            key,
            TaxSummaryResponse.dec(estimated),
            TaxSummaryResponse.dec(reservation.getReservedAmount()),
            TaxSummaryResponse.dec(reservation.getPaidAmount()),
            rule.getCode(), rule.getVersion(), rule.getSource(),
            rule.getEffectiveFrom() == null ? null : rule.getEffectiveFrom().toString(),
            rule.getEffectiveTo() == null ? null : rule.getEffectiveTo().toString(),
            reservation.getDueDate() == null ? null : reservation.getDueDate().toString(),
            validated, note, history
        );
    }

    public void reserve(String workspaceId, TaxMutationRequest request) {
        TaxReservation reservation = getOrCreate(workspaceId, request.competence());
        reservation.setReservedAmount(reservation.getReservedAmount().add(request.amount()));
        reservationRepository.save(reservation);
        auditService.log(workspaceId, "TAX_RESERVATION_RECORDED");
    }

    public void pay(String workspaceId, TaxMutationRequest request) {
        TaxReservation reservation = getOrCreate(workspaceId, request.competence());
        reservation.setPaidAmount(reservation.getPaidAmount().add(request.amount()));
        if (request.paidDate() != null) reservation.setDueDate(request.paidDate());
        reservationRepository.save(reservation);
        auditService.log(workspaceId, "TAX_PAYMENT_RECORDED");
    }

    public List<TaxRule> rules() {
        ensureRule();
        return ruleRepository.findByActiveTrue();
    }

    private TaxReservation getOrCreate(String workspaceId, String competence) {
        return reservationRepository.findByWorkspaceIdAndCompetence(workspaceId, competence)
            .orElseGet(() -> new TaxReservation(workspaceId, competence));
    }

    private TaxRule currentRule() {
        ensureRule();
        return ruleRepository.findByActiveTrue().stream().findFirst()
            .orElseThrow(() -> new IllegalStateException("Nenhuma regra tributária ativa"));
    }

    private void ensureRule() {
        if (!ruleRepository.findByActiveTrue().isEmpty()) return;
        // Regra ilustrativa, não validada: taxa 0 para não inventar obrigação fiscal.
        ruleRepository.save(new TaxRule(
            "ILLUSTRATIVE", "Regra ilustrativa (não validada)",
            BigDecimal.ZERO, "Configuração local — pendente de validação por contador",
            "1.0-illustrative", LocalDate.of(2020, 1, 1)));
    }

    private LocalDate dueDateFor(YearMonth competence) {
        return dueDay == null ? null : competence.atDay(Math.min(dueDay, competence.lengthOfMonth()));
    }
}
