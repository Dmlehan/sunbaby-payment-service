package edu.sunbaby.sms.payment.dto.payment;

import edu.sunbaby.sms.payment.document.PaymentStatus;
import jakarta.validation.constraints.NotNull;

public record ReviewPaymentRequest(
        @NotNull PaymentStatus decision,
        String rejectionReason,
        String adminRemarks
) {}
