package com.app.financeiro.virtualsalary.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

/** Snapshot auditável: versão da fórmula + valores de entrada permitem reproduzir o cálculo. */
@Document(collection = "virtual_salaries")
public class VirtualSalaryCalculation {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String formulaVersion;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal averageIncome;
    private BigDecimal operationalExpenses;
    private BigDecimal estimatedTaxes;
    private BigDecimal safetyReserve;
    private BigDecimal availableCash;
    private BigDecimal result;
    private int monthsConsidered;
    private boolean lowHistory;
    private Map<String, String> inputs;
    private String notes;
    private Instant calculatedAt = Instant.now();

    public VirtualSalaryCalculation() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getFormulaVersion() { return formulaVersion; }
    public void setFormulaVersion(String formulaVersion) { this.formulaVersion = formulaVersion; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public BigDecimal getAverageIncome() { return averageIncome; }
    public void setAverageIncome(BigDecimal averageIncome) { this.averageIncome = averageIncome; }
    public BigDecimal getOperationalExpenses() { return operationalExpenses; }
    public void setOperationalExpenses(BigDecimal operationalExpenses) { this.operationalExpenses = operationalExpenses; }
    public BigDecimal getEstimatedTaxes() { return estimatedTaxes; }
    public void setEstimatedTaxes(BigDecimal estimatedTaxes) { this.estimatedTaxes = estimatedTaxes; }
    public BigDecimal getSafetyReserve() { return safetyReserve; }
    public void setSafetyReserve(BigDecimal safetyReserve) { this.safetyReserve = safetyReserve; }
    public BigDecimal getAvailableCash() { return availableCash; }
    public void setAvailableCash(BigDecimal availableCash) { this.availableCash = availableCash; }
    public BigDecimal getResult() { return result; }
    public void setResult(BigDecimal result) { this.result = result; }
    public int getMonthsConsidered() { return monthsConsidered; }
    public void setMonthsConsidered(int monthsConsidered) { this.monthsConsidered = monthsConsidered; }
    public boolean isLowHistory() { return lowHistory; }
    public void setLowHistory(boolean lowHistory) { this.lowHistory = lowHistory; }
    public Map<String, String> getInputs() { return inputs; }
    public void setInputs(Map<String, String> inputs) { this.inputs = inputs; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
}
