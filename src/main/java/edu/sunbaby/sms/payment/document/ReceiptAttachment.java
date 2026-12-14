package edu.sunbaby.sms.payment.document;

import java.time.Instant;
import java.time.LocalDate;

public record ReceiptAttachment(
        String receiptId,
        String gcsBucket,
        String gcsObjectPath,
        String originalFileName,
        String contentType,
        long fileSizeBytes,
        String bankName,
        String transferReference,
        LocalDate paidDate,
        String uploadedByUserId,
        String uploadedByRole,
        Instant uploadedAt,
        String uploaderNotes
) {}
