package edu.sunbaby.sms.payment.dto.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

public record GenerateMonthlyPaymentsRequest(
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}", message = "billingMonth must be YYYY-MM") String billingMonth,
        LocalDate dueDate,
        String batchId
) {}
