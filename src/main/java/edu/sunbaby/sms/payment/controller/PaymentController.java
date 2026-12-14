package edu.sunbaby.sms.payment.controller;

import edu.sunbaby.sms.payment.document.PaymentStatus;
import edu.sunbaby.sms.payment.dto.common.ApiResponse;
import edu.sunbaby.sms.payment.dto.common.PageResponse;
import edu.sunbaby.sms.payment.dto.payment.*;
import edu.sunbaby.sms.payment.security.UserPrincipal;
import edu.sunbaby.sms.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/generate-monthly")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<GenerateMonthlyPaymentsResponse> generateMonthly(
            @Valid @RequestBody GenerateMonthlyPaymentsRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(paymentService.generateMonthlyPayments(req, principal));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<MonthlyPaymentDto>> search(
            @RequestParam(required = false) String billingMonth,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String batchId,
            @RequestParam(required = false) String studentCode,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(paymentService.search(billingMonth, status, batchId, studentCode, pageable));
    }

    @GetMapping("/students/{studentId}")
    @PreAuthorize("@paymentAccessGuard.canAccessStudentPayments(authentication, #studentId)")
    public ApiResponse<List<MonthlyPaymentDto>> getByStudent(@PathVariable String studentId) {
        return ApiResponse.ok(paymentService.getByStudent(studentId));
    }

    @GetMapping("/{paymentId}")
    public ApiResponse<MonthlyPaymentDto> getById(
            @PathVariable String paymentId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(paymentService.getById(paymentId, principal));
    }

    @PostMapping(value = "/{paymentId}/receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT', 'PARENT')")
    public ApiResponse<MonthlyPaymentDto> uploadReceipt(
            @PathVariable String paymentId,
            @RequestPart("file") MultipartFile file,
            @Valid @RequestPart("metadata") UploadReceiptMetadata metadata,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(paymentService.uploadReceipt(paymentId, file, metadata, principal));
    }

    @GetMapping("/{paymentId}/receipts/{receiptId}/download-url")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT', 'PARENT')")
    public ApiResponse<SignedUrlResponse> getDownloadUrl(
            @PathVariable String paymentId,
            @PathVariable String receiptId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(paymentService.getReceiptDownloadUrl(paymentId, receiptId, principal));
    }

    @PatchMapping("/{paymentId}/review")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MonthlyPaymentDto> review(
            @PathVariable String paymentId,
            @Valid @RequestBody ReviewPaymentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(paymentService.reviewPayment(paymentId, req, principal));
    }

    @GetMapping("/reports/monthly-summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MonthlyPaymentSummaryDto> monthlySummary(@RequestParam String billingMonth) {
        return ApiResponse.ok(paymentService.getMonthlySummary(billingMonth));
    }
}
