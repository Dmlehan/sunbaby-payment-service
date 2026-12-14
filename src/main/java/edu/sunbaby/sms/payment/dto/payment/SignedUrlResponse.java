package edu.sunbaby.sms.payment.dto.payment;

public record SignedUrlResponse(String receiptId, String signedUrl, long expiresInMinutes) {}
