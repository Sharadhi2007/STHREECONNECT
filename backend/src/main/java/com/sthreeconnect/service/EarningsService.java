package com.sthreeconnect.service;

import com.sthreeconnect.dto.DashboardDtos.LeaderDashboardSummary;
import com.sthreeconnect.dto.DashboardDtos.MemberDashboardSummary;
import com.sthreeconnect.dto.EarningsDtos.*;
import com.sthreeconnect.entity.*;
import com.sthreeconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class EarningsService {

    private final EarningsRecordRepository earningsRepository;
    private final ExpenseRepository expenseRepository;
    private final OrderRepository orderRepository;
    private final OrderAllocationRepository allocationRepository;
    private final ProductionTaskRepository taskRepository;
    private final GroupMemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final GroupAccessService groupAccessService;
    private final NotificationService notificationService;

    public EarningsService(EarningsRecordRepository earningsRepository,
                           ExpenseRepository expenseRepository,
                           OrderRepository orderRepository,
                           OrderAllocationRepository allocationRepository,
                           ProductionTaskRepository taskRepository,
                           GroupMemberRepository memberRepository,
                           ProductRepository productRepository,
                           GroupAccessService groupAccessService,
                           NotificationService notificationService) {
        this.earningsRepository = earningsRepository;
        this.expenseRepository = expenseRepository;
        this.orderRepository = orderRepository;
        this.allocationRepository = allocationRepository;
        this.taskRepository = taskRepository;
        this.memberRepository = memberRepository;
        this.productRepository = productRepository;
        this.groupAccessService = groupAccessService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ExpenseResponse recordExpense(User leader, CreateExpenseRequest req) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        Expense expense = new Expense();
        expense.setGroup(group);
        expense.setRecordedBy(leader);
        expense.setCategory(req.getCategory().trim());
        expense.setDescription(req.getDescription().trim());
        expense.setAmount(req.getAmount());
        expense.setExpenseDate(req.getExpenseDate() != null ? req.getExpenseDate() : LocalDate.now());
        expense = expenseRepository.save(expense);
        return toExpenseResponse(expense);
    }

    @Transactional(readOnly = true)
    public EarningsReportResponse getGroupEarningsReport(User leader, LocalDate startDate, LocalDate endDate) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);

        List<EarningsRecord> earnings = (startDate != null && endDate != null)
                ? earningsRepository.findByGroupIdAndRecordedDateBetweenOrderByRecordedDateDesc(group.getId(), startDate, endDate)
                : earningsRepository.findByGroupIdOrderByRecordedDateDescCreatedAtDesc(group.getId());

        List<Expense> expenses = (startDate != null && endDate != null)
                ? expenseRepository.findByGroupIdAndExpenseDateBetweenOrderByExpenseDateDesc(group.getId(), startDate, endDate)
                : expenseRepository.findByGroupIdOrderByExpenseDateDescCreatedAtDesc(group.getId());

        BigDecimal totalRevenue = earnings.stream()
                .map(EarningsRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netProfit = totalRevenue.subtract(totalExpenses);

        // Product-wise sales from completed orders in the date range
        Map<String, int[]> productUnits = new LinkedHashMap<>();
        Map<String, BigDecimal> productRevenue = new LinkedHashMap<>();
        List<Order> completedOrders = orderRepository.findByGroupIdAndStatusOrderByCreatedAtDesc(group.getId(), OrderStatus.COMPLETED);
        for (Order o : completedOrders) {
            LocalDate orderDate = o.getUpdatedAt().toLocalDate();
            if (startDate != null && endDate != null && (orderDate.isBefore(startDate) || orderDate.isAfter(endDate))) {
                continue;
            }
            for (OrderItem item : o.getItems()) {
                productUnits.computeIfAbsent(item.getProductName(), k -> new int[1])[0] += item.getQuantity();
                productRevenue.merge(item.getProductName(), item.getSubtotal(), BigDecimal::add);
            }
        }
        List<ProductSalesRow> productSales = productUnits.entrySet().stream()
                .map(e -> new ProductSalesRow(e.getKey(), e.getValue()[0], productRevenue.get(e.getKey())))
                .toList();

        // Monthly summary (Revenue, Expenses, Profit)
        TreeMap<YearMonth, BigDecimal> monthRev = new TreeMap<>();
        TreeMap<YearMonth, BigDecimal> monthExp = new TreeMap<>();
        for (EarningsRecord er : earnings) {
            YearMonth ym = YearMonth.from(er.getRecordedDate());
            monthRev.merge(ym, er.getAmount(), BigDecimal::add);
        }
        for (Expense ex : expenses) {
            YearMonth ym = YearMonth.from(ex.getExpenseDate());
            monthExp.merge(ym, ex.getAmount(), BigDecimal::add);
        }
        Set<YearMonth> allMonths = new TreeSet<>();
        allMonths.addAll(monthRev.keySet());
        allMonths.addAll(monthExp.keySet());
        List<MonthlySummaryRow> monthlySummary = allMonths.stream().map(ym -> {
            BigDecimal r = monthRev.getOrDefault(ym, BigDecimal.ZERO);
            BigDecimal e = monthExp.getOrDefault(ym, BigDecimal.ZERO);
            return new MonthlySummaryRow(ym.toString(), r, e, r.subtract(e));
        }).toList();

        // Member contributions
        List<GroupMember> approvedMembers = memberRepository.findByGroupIdAndStatusOrderByCreatedAtDesc(group.getId(), MembershipStatus.APPROVED);
        int groupTotalCompletedUnits = 0;
        Map<Long, Integer> allocatedByMember = new HashMap<>();
        Map<Long, Integer> completedByMember = new HashMap<>();
        for (GroupMember gm : approvedMembers) {
            Long uid = gm.getUser().getId();
            List<OrderAllocation> allocs = allocationRepository.findByMemberIdOrderByCreatedAtDesc(uid);
            int allocSum = allocs.stream().mapToInt(OrderAllocation::getAssignedQuantity).sum();
            int compSum = allocs.stream().mapToInt(OrderAllocation::getCompletedQuantity).sum();
            allocatedByMember.put(uid, allocSum);
            completedByMember.put(uid, compSum);
            groupTotalCompletedUnits += compSum;
        }

        final int denominator = groupTotalCompletedUnits;
        List<MemberContributionRow> memberContributions = approvedMembers.stream().map(gm -> {
            Long uid = gm.getUser().getId();
            int alloc = allocatedByMember.getOrDefault(uid, 0);
            int comp = completedByMember.getOrDefault(uid, 0);
            int tasksDone = (int) taskRepository.countByAssignedToIdAndStatus(uid, TaskStatus.COMPLETED);
            BigDecimal share = (denominator > 0 && totalRevenue.compareTo(BigDecimal.ZERO) > 0)
                    ? totalRevenue.multiply(BigDecimal.valueOf(comp)).divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            return new MemberContributionRow(uid, gm.getUser().getFullName(), alloc, comp, tasksDone, share);
        }).toList();

        EarningsReportResponse report = new EarningsReportResponse();
        report.setTotalRevenue(totalRevenue);
        report.setTotalExpenses(totalExpenses);
        report.setNetProfit(netProfit);
        report.setOrderEarnings(earnings.stream().map(this::toEarningsResponse).toList());
        report.setExpenses(expenses.stream().map(this::toExpenseResponse).toList());
        report.setProductSales(productSales);
        report.setMonthlySummary(monthlySummary);
        report.setMemberContributions(memberContributions);
        return report;
    }

    @Transactional(readOnly = true)
    public String exportReportCsv(User leader, LocalDate startDate, LocalDate endDate) {
        EarningsReportResponse report = getGroupEarningsReport(leader, startDate, endDate);
        StringBuilder sb = new StringBuilder();
        sb.append("SthreeConnect Earnings & Financial Report\n");
        sb.append("Total Revenue,Total Expenses,Net Profit\n");
        sb.append(report.getTotalRevenue()).append(",")
          .append(report.getTotalExpenses()).append(",")
          .append(report.getNetProfit()).append("\n\n");

        sb.append("Order-Wise Earnings\n");
        sb.append("Date,Order Number,Description,Amount\n");
        for (EarningsRecordResponse er : report.getOrderEarnings()) {
            sb.append(er.getRecordedDate()).append(",")
              .append(csvEscape(er.getOrderNumber() != null ? er.getOrderNumber() : "-")).append(",")
              .append(csvEscape(er.getDescription())).append(",")
              .append(er.getAmount()).append("\n");
        }

        sb.append("\nExpenses\n");
        sb.append("Date,Category,Description,Amount,Recorded By\n");
        for (ExpenseResponse ex : report.getExpenses()) {
            sb.append(ex.getExpenseDate()).append(",")
              .append(csvEscape(ex.getCategory())).append(",")
              .append(csvEscape(ex.getDescription())).append(",")
              .append(ex.getAmount()).append(",")
              .append(csvEscape(ex.getRecordedByName())).append("\n");
        }

        sb.append("\nMember Contributions\n");
        sb.append("Member Name,Allocated Units,Completed Units,Completed Tasks,Estimated Share\n");
        for (MemberContributionRow mc : report.getMemberContributions()) {
            sb.append(csvEscape(mc.getMemberName())).append(",")
              .append(mc.getAllocatedUnits()).append(",")
              .append(mc.getCompletedUnits()).append(",")
              .append(mc.getCompletedTasks()).append(",")
              .append(mc.getEstimatedShare()).append("\n");
        }

        return sb.toString();
    }

    @Transactional(readOnly = true)
    public LeaderDashboardSummary getLeaderDashboardSummary(User leader) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        List<EarningsRecord> earnings = earningsRepository.findByGroupIdOrderByRecordedDateDescCreatedAtDesc(group.getId());
        List<Expense> expenses = expenseRepository.findByGroupIdOrderByExpenseDateDescCreatedAtDesc(group.getId());
        BigDecimal revenue = earnings.stream().map(EarningsRecord::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExp = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        LeaderDashboardSummary dto = new LeaderDashboardSummary();
        dto.setLeaderName(leader.getFullName());
        dto.setGroupName(group.getName());
        dto.setTotalMembers(memberRepository.countByGroupIdAndStatus(group.getId(), MembershipStatus.APPROVED));
        dto.setPendingJoinRequests(memberRepository.countByGroupIdAndStatus(group.getId(), MembershipStatus.PENDING));
        dto.setActiveProducts(productRepository.countByGroupIdAndIsAvailableTrue(group.getId()));
        dto.setTotalOrders(orderRepository.countByGroupId(group.getId()));
        dto.setPendingOrders(orderRepository.countByGroupIdAndStatus(group.getId(), OrderStatus.NEW_ORDER)
                + orderRepository.countByGroupIdAndStatus(group.getId(), OrderStatus.CONFIRMED));
        dto.setOrdersInProduction(orderRepository.countByGroupIdAndStatus(group.getId(), OrderStatus.IN_PRODUCTION));
        dto.setCompletedOrders(orderRepository.countByGroupIdAndStatus(group.getId(), OrderStatus.COMPLETED));
        dto.setPendingTasks(taskRepository.countByGroupIdAndStatusNot(group.getId(), TaskStatus.COMPLETED));
        dto.setTotalRevenue(revenue);
        dto.setTotalExpenses(totalExp);
        dto.setNetProfit(revenue.subtract(totalExp));
        dto.setUnreadNotifications(notificationService.getUnreadCount(leader));
        return dto;
    }

    @Transactional(readOnly = true)
    public MemberDashboardSummary getMemberDashboardSummary(User member) {
        GroupMember gm = groupAccessService.findMembershipOrNull(member);
        List<ProductionTask> tasks = taskRepository.findByAssignedToIdOrderByCreatedAtDesc(member.getId());
        List<OrderAllocation> allocs = allocationRepository.findByMemberIdOrderByCreatedAtDesc(member.getId());

        long pendingTasks = tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED).count();
        long completedTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        int completedUnits = allocs.stream().mapToInt(OrderAllocation::getCompletedQuantity).sum();

        BigDecimal estimatedEarnings = allocs.stream()
                .map(a -> a.getOrderItem().getUnitPrice().multiply(BigDecimal.valueOf(a.getCompletedQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        MemberDashboardSummary dto = new MemberDashboardSummary();
        dto.setMemberName(member.getFullName());
        dto.setGroupName(gm != null ? gm.getGroup().getName() : "Unassigned");
        dto.setMembershipStatus(gm != null ? gm.getStatus().name() : "NONE");
        dto.setAssignedTasks(tasks.size());
        dto.setPendingTasks(pendingTasks);
        dto.setCompletedTasks(completedTasks);
        dto.setAssignedAllocations(allocs.size());
        dto.setTotalCompletedUnits(completedUnits);
        dto.setEstimatedEarnings(estimatedEarnings);
        dto.setUnreadNotifications(notificationService.getUnreadCount(member));
        return dto;
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private ExpenseResponse toExpenseResponse(Expense e) {
        ExpenseResponse dto = new ExpenseResponse();
        dto.setId(e.getId());
        dto.setCategory(e.getCategory());
        dto.setDescription(e.getDescription());
        dto.setAmount(e.getAmount());
        dto.setExpenseDate(e.getExpenseDate());
        dto.setRecordedByName(e.getRecordedBy().getFullName());
        return dto;
    }

    private EarningsRecordResponse toEarningsResponse(EarningsRecord er) {
        EarningsRecordResponse dto = new EarningsRecordResponse();
        dto.setId(er.getId());
        if (er.getOrder() != null) {
            dto.setOrderId(er.getOrder().getId());
            dto.setOrderNumber(er.getOrder().getOrderNumber());
        }
        dto.setDescription(er.getDescription());
        dto.setAmount(er.getAmount());
        dto.setRecordedDate(er.getRecordedDate());
        return dto;
    }
}
