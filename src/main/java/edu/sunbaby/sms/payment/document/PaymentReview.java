package edu.sunbaby.sms.payment.document;

import java.time.Instant;

public record PaymentReview(
        String reviewedByUserId,
        String reviewedByName,
        PaymentStatus decision,
        String rejectionReason,
        String adminRemarks,
        Instant reviewedAt
) {}
