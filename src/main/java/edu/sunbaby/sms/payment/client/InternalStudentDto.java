package edu.sunbaby.sms.payment.client;

public record InternalStudentDto(
        String id,
        String studentCode,
        String fullName,
        String levelId,
        String levelCode,
        String batchId,
        String batchName,
        String status
) {}
