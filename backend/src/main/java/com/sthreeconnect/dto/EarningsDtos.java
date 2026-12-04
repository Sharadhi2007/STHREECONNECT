package com.sthreeconnect.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class EarningsDtos {

    public static class CreateExpenseRequest {
        @NotBlank(message = "Expense category is required")
        @Size(max = 80)
        private String category;

        @NotBlank(message = "Description is required")
        @Size(max = 255)
        private String description;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Expense amount must be positive")
        private BigDecimal amount;

        private LocalDate expenseDate;

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public LocalDate getExpenseDate() { return expenseDate; }
        public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    }

    public static class ExpenseResponse {
        private Long id;
        private String category;
        private String description;
        private BigDecimal amount;
        private LocalDate expenseDate;
        private String recordedByName;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public LocalDate getExpenseDate() { return expenseDate; }
        public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
        public String getRecordedByName() { return recordedByName; }
        public void setRecordedByName(String recordedByName) { this.recordedByName = recordedByName; }
    }

    public static class EarningsRecordResponse {
        private Long id;
        private Long orderId;
        private String orderNumber;
        private String description;
        private BigDecimal amount;
        private LocalDate recordedDate;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public LocalDate getRecordedDate() { return recordedDate; }
        public void setRecordedDate(LocalDate recordedDate) { this.recordedDate = recordedDate; }
    }

    public static class ProductSalesRow {
        private String productName;
        private Integer unitsSold;
        private BigDecimal revenue;

        public ProductSalesRow(String productName, Integer unitsSold, BigDecimal revenue) {
            this.productName = productName;
            this.unitsSold = unitsSold;
            this.revenue = revenue;
        }
        public String getProductName() { return productName; }
        public Integer getUnitsSold() { return unitsSold; }
        public BigDecimal getRevenue() { return revenue; }
    }

    public static class MonthlySummaryRow {
        private String month;
        private BigDecimal revenue;
        private BigDecimal expenses;
        private BigDecimal profit;

        public MonthlySummaryRow(String month, BigDecimal revenue, BigDecimal expenses, BigDecimal profit) {
            this.month = month;
            this.revenue = revenue;
            this.expenses = expenses;
            this.profit = profit;
        }
        public String getMonth() { return month; }
        public BigDecimal getRevenue() { return revenue; }
        public BigDecimal getExpenses() { return expenses; }
        public BigDecimal getProfit() { return profit; }
    }

    public static class MemberContributionRow {
        private Long memberId;
        private String memberName;
        private Integer allocatedUnits;
        private Integer completedUnits;
        private Integer completedTasks;
        private BigDecimal estimatedShare;

        public MemberContributionRow(Long memberId, String memberName, Integer allocatedUnits,
                                     Integer completedUnits, Integer completedTasks, BigDecimal estimatedShare) {
            this.memberId = memberId;
            this.memberName = memberName;
            this.allocatedUnits = allocatedUnits;
            this.completedUnits = completedUnits;
            this.completedTasks = completedTasks;
            this.estimatedShare = estimatedShare;
        }
        public Long getMemberId() { return memberId; }
        public String getMemberName() { return memberName; }
        public Integer getAllocatedUnits() { return allocatedUnits; }
        public Integer getCompletedUnits() { return completedUnits; }
        public Integer getCompletedTasks() { return completedTasks; }
        public BigDecimal getEstimatedShare() { return estimatedShare; }
    }

    public static class EarningsReportResponse {
        private BigDecimal totalRevenue;
        private BigDecimal totalExpenses;
        private BigDecimal netProfit;
        private List<EarningsRecordResponse> orderEarnings;
        private List<ExpenseResponse> expenses;
        private List<ProductSalesRow> productSales;
        private List<MonthlySummaryRow> monthlySummary;
        private List<MemberContributionRow> memberContributions;

        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
        public BigDecimal getTotalExpenses() { return totalExpenses; }
        public void setTotalExpenses(BigDecimal totalExpenses) { this.totalExpenses = totalExpenses; }
        public BigDecimal getNetProfit() { return netProfit; }
        public void setNetProfit(BigDecimal netProfit) { this.netProfit = netProfit; }
        public List<EarningsRecordResponse> getOrderEarnings() { return orderEarnings; }
        public void setOrderEarnings(List<EarningsRecordResponse> orderEarnings) { this.orderEarnings = orderEarnings; }
        public List<ExpenseResponse> getExpenses() { return expenses; }
        public void setExpenses(List<ExpenseResponse> expenses) { this.expenses = expenses; }
        public List<ProductSalesRow> getProductSales() { return productSales; }
        public void setProductSales(List<ProductSalesRow> productSales) { this.productSales = productSales; }
        public List<MonthlySummaryRow> getMonthlySummary() { return monthlySummary; }
        public void setMonthlySummary(List<MonthlySummaryRow> monthlySummary) { this.monthlySummary = monthlySummary; }
        public List<MemberContributionRow> getMemberContributions() { return memberContributions; }
        public void setMemberContributions(List<MemberContributionRow> memberContributions) { this.memberContributions = memberContributions; }
    }
}
