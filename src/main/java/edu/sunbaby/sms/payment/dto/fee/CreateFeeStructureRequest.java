package edu.sunbaby.sms.payment.dto.fee;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateFeeStructureRequest(
        @NotBlank String levelId,
        @NotBlank String levelCode,
        @NotBlank String levelName,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyAmount,
        String currency,
        @Min(1) @Max(28) Integer dueDayOfMonth,
        LocalDate effectiveFrom
) {}
