package edu.sunbaby.sms.payment.dto.payment;

import java.math.BigDecimal;

public record MonthlyPaymentSummaryDto(
        String billingMonth,
        long totalRecords,
        long approvedCount,
        long pendingCount,
        long rejectedCount,
        BigDecimal totalApprovedAmount,
        BigDecimal totalPendingAmount
) {}
