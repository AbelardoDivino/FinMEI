package com.app.financeiro.mei.service;

import com.app.financeiro.mei.dto.MeiDashboardResponse;
import com.app.financeiro.mei.model.MeiProfile;
import com.app.financeiro.mei.repository.MeiProfileRepository;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** Radar do MEI: limite vem de configuração versionada, nunca fixado no código. */
@Service
public class MeiService {

    private final MeiProfileRepository profileRepository;
    private final TransactionRepository transactionRepository;
    private final BigDecimal configuredLimit;
    private final List<Integer> thresholds;

    public MeiService(
        MeiProfileRepository profileRepository,
        TransactionRepository transactionRepository,
        @Value("${mei.annual-limit:}") String limitRaw,
        @Value("${mei.alert-thresholds:70,90,100}") String thresholdsRaw
    ) {
        this.profileRepository = profileRepository;
        this.transactionRepository = transactionRepository;
        this.configuredLimit = (limitRaw == null || limitRaw.isBlank())
            ? null : new BigDecimal(limitRaw.trim());
        this.thresholds = new ArrayList<>();
        for (String part : thresholdsRaw.split(",")) {
            try { this.thresholds.add(Integer.parseInt(part.trim())); }
            catch (NumberFormatException ignored) { /* ignora valor inválido */ }
        }
    }

    public MeiDashboardResponse dashboard(String workspaceId) {
        int year = Year.now(ZoneOffset.UTC).getValue();
        MeiProfile profile = ensureProfile(workspaceId, year);
        BigDecimal accumulated = accumulated(workspaceId, year);

        BigDecimal limit = profile.getAnnualLimit();
        String percent = "0.00";
        String projection = null;
        boolean configured = limit != null && limit.compareTo(BigDecimal.ZERO) > 0;

        int elapsed = Math.max(1, LocalDate.now(ZoneOffset.UTC).getMonthValue());
        if (configured) {
            percent = accumulated.multiply(BigDecimal.valueOf(100))
                .divide(limit, 2, RoundingMode.DOWN).toPlainString();
            projection = accumulated.divide(BigDecimal.valueOf(elapsed), 2, RoundingMode.DOWN)
                .multiply(BigDecimal.valueOf(12)).setScale(2, RoundingMode.DOWN).toPlainString();
        }

        final BigDecimal percentValue = new BigDecimal(percent);
        List<MeiDashboardResponse.Alert> alerts = thresholds.stream()
            .map(t -> new MeiDashboardResponse.Alert(
                t, configured && percentValue.compareTo(BigDecimal.valueOf(t)) >= 0))
            .toList();

        String note = "Projeção aproximada baseada apenas nos registros informados. " +
            "Não é declaração nem orientação fiscal oficial. " +
            (configured ? "" : "Limite anual não configurado para este exercício.");

        return new MeiDashboardResponse(
            year, MeiDashboardResponse.dec(accumulated),
            configured ? MeiDashboardResponse.dec(limit) : null,
            percent, projection, profile.getSource(), profile.getVersion(),
            configured, alerts, note
        );
    }

    public List<MonthlyRevenue> revenue(String workspaceId) {
        int year = Year.now(ZoneOffset.UTC).getValue();
        BigDecimal[] months = new BigDecimal[12];
        for (int i = 0; i < 12; i++) months[i] = BigDecimal.ZERO;

        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = LocalDate.of(year, 12, 31);
        for (Transaction tx : transactionRepository.findByUserIdAndTransactionDateBetween(workspaceId, from, to)) {
            if (tx.getType() == TransactionType.INCOME && tx.getStatus() == TransactionStatus.RECEIVED) {
                months[tx.getTransactionDate().getMonthValue() - 1] =
                    months[tx.getTransactionDate().getMonthValue() - 1].add(tx.getAmount());
            }
        }

        List<MonthlyRevenue> result = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            result.add(new MonthlyRevenue(String.format("%02d", i + 1), MeiDashboardResponse.dec(months[i])));
        }
        return result;
    }

    public String projection(String workspaceId) {
        return dashboard(workspaceId).projection();
    }

    private BigDecimal accumulated(String workspaceId, int year) {
        BigDecimal total = BigDecimal.ZERO;
        for (MonthlyRevenue month : revenue(workspaceId)) {
            total = total.add(new BigDecimal(month.amount()));
        }
        return total;
    }

    private MeiProfile ensureProfile(String workspaceId, int year) {
        return profileRepository.findByWorkspaceIdAndTaxYear(workspaceId, year)
            .orElseGet(() -> profileRepository.save(new MeiProfile(
                workspaceId, year, configuredLimit,
                "Configuração de ambiente — validar com contador",
                configuredLimit == null ? "sem-regra" : "1.0-configuravel")));
    }

    public record MonthlyRevenue(String month, String amount) {
    }
}
