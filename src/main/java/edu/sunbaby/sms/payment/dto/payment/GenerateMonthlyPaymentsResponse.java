package edu.sunbaby.sms.payment.dto.payment;

public record GenerateMonthlyPaymentsResponse(
        String billingMonth,
        int recordsCreated,
        int recordsSkippedExisting
) {}
