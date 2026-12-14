package edu.sunbaby.sms.payment.dto.payment;

import edu.sunbaby.sms.payment.document.PaymentAuditEntry;
import edu.sunbaby.sms.payment.document.PaymentReview;
import edu.sunbaby.sms.payment.document.PaymentStatus;
import edu.sunbaby.sms.payment.document.ReceiptAttachment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record MonthlyPaymentDto(
        String id,
        String paymentRef,
        String studentId,
        String studentCode,
        String studentNameSnapshot,
        String levelId,
        String batchId,
        String batchNameSnapshot,
        String billingMonth,
        LocalDate dueDate,
        BigDecimal baseAmount,
        BigDecimal discountAmount,
        BigDecimal lateFeeAmount,
        BigDecimal totalPayable,
        String currency,
        PaymentStatus status,
        List<ReceiptAttachment> receipts,
        PaymentReview latestReview,
        List<PaymentAuditEntry> auditTrail,
        Instant createdAt,
        Instant updatedAt
) {}
