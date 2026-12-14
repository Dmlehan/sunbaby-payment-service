package edu.sunbaby.sms.payment.dto.common;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        boolean success, Instant timestamp, String correlationId, String path,
        int status, String errorCode, String message, List<FieldErrorItem> fieldErrors) {
    public record FieldErrorItem(String field, String message) {}
}
