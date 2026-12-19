package com.app.financeiro.dailybudget.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "daily_budgets")
public class DailyBudget {

    @Id
    private String id;

    @Indexed
    private String userId;

    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal personalBalance;
    private BigDecimal plannedExpenses;
    private int daysRemaining;
    private BigDecimal limit;
    private String notes;
    private Instant calculatedAt = Instant.now();

    public DailyBudget() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public BigDecimal getPersonalBalance() { return personalBalance; }
    public void setPersonalBalance(BigDecimal personalBalance) { this.personalBalance = personalBalance; }
    public BigDecimal getPlannedExpenses() { return plannedExpenses; }
    public void setPlannedExpenses(BigDecimal plannedExpenses) { this.plannedExpenses = plannedExpenses; }
    public int getDaysRemaining() { return daysRemaining; }
    public void setDaysRemaining(int daysRemaining) { this.daysRemaining = daysRemaining; }
    public BigDecimal getLimit() { return limit; }
    public void setLimit(BigDecimal limit) { this.limit = limit; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
}
