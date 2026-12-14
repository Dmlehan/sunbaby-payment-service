package edu.sunbaby.sms.payment.document;

import java.time.Instant;

public record PaymentAuditEntry(
        String action,
        String actorUserId,
        String actorRole,
        Instant timestamp,
        String details
) {}
