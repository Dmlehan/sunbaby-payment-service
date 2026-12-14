package edu.sunbaby.sms.payment.dto.fee;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeStructureDto(
        String id, String levelId, String levelCode, String levelName,
        BigDecimal monthlyAmount, String currency, int dueDayOfMonth, LocalDate effectiveFrom, boolean active
) {}
