package com.sthreeconnect.controller;

import com.sthreeconnect.dto.DashboardDtos.LeaderDashboardSummary;
import com.sthreeconnect.dto.DashboardDtos.MemberDashboardSummary;
import com.sthreeconnect.dto.EarningsDtos.*;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.EarningsService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class EarningsController {

    private final EarningsService earningsService;
    private final SecurityUtils securityUtils;

    public EarningsController(EarningsService earningsService, SecurityUtils securityUtils) {
        this.earningsService = earningsService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/dashboard/leader")
    public LeaderDashboardSummary getLeaderSummary() {
        User leader = securityUtils.getCurrentUser();
        return earningsService.getLeaderDashboardSummary(leader);
    }

    @GetMapping("/dashboard/member")
    public MemberDashboardSummary getMemberSummary() {
        User member = securityUtils.getCurrentUser();
        return earningsService.getMemberDashboardSummary(member);
    }

    @GetMapping("/earnings/report")
    public EarningsReportResponse getReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        User leader = securityUtils.getCurrentUser();
        return earningsService.getGroupEarningsReport(leader, startDate, endDate);
    }

    @GetMapping("/earnings/export")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        User leader = securityUtils.getCurrentUser();
        String csv = earningsService.exportReportCsv(leader, startDate, endDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sthreeconnect-earnings-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.getBytes());
    }

    @PostMapping("/expenses")
    public ResponseEntity<ExpenseResponse> recordExpense(@Valid @RequestBody CreateExpenseRequest req) {
        User leader = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(earningsService.recordExpense(leader, req));
    }
}
