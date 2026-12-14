package edu.sunbaby.sms.payment.dto.payment;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record UploadReceiptMetadata(
        @NotBlank String bankName,
        @NotBlank String transferReference,
        LocalDate paidDate,
        String uploaderNotes
) {}
