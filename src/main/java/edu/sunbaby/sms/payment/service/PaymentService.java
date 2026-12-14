package edu.sunbaby.sms.payment.service;

import edu.sunbaby.sms.payment.client.InternalStudentDto;
import edu.sunbaby.sms.payment.client.StudentServiceClient;
import edu.sunbaby.sms.payment.config.GcsProperties;
import edu.sunbaby.sms.payment.document.*;
import edu.sunbaby.sms.payment.dto.common.PageResponse;
import edu.sunbaby.sms.payment.dto.payment.*;
import edu.sunbaby.sms.payment.exception.ApiException;
import edu.sunbaby.sms.payment.repository.FeeStructureRepository;
import edu.sunbaby.sms.payment.repository.MonthlyPaymentRepository;
import edu.sunbaby.sms.payment.security.UserPrincipal;
import edu.sunbaby.sms.payment.storage.ReceiptFileValidator;
import edu.sunbaby.sms.payment.storage.ReceiptStorageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.net.URL;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final MonthlyPaymentRepository paymentRepository;
    private final FeeStructureRepository feeStructureRepository;
    private final StudentServiceClient studentServiceClient;
    private final ReceiptFileValidator fileValidator;
    private final ReceiptStorageService storageService;
    private final GcsProperties gcsProperties;
    private final MongoTemplate mongoTemplate;

    public PaymentService(
            MonthlyPaymentRepository paymentRepository,
            FeeStructureRepository feeStructureRepository,
            StudentServiceClient studentServiceClient,
            ReceiptFileValidator fileValidator,
            ReceiptStorageService storageService,
            GcsProperties gcsProperties,
            MongoTemplate mongoTemplate) {
        this.paymentRepository = paymentRepository;
        this.feeStructureRepository = feeStructureRepository;
        this.studentServiceClient = studentServiceClient;
        this.fileValidator = fileValidator;
        this.storageService = storageService;
        this.gcsProperties = gcsProperties;
        this.mongoTemplate = mongoTemplate;
    }

    public GenerateMonthlyPaymentsResponse generateMonthlyPayments(GenerateMonthlyPaymentsRequest req, UserPrincipal actor) {
        List<InternalStudentDto> students = studentServiceClient.getActiveStudentsSummary();
        YearMonth ym = YearMonth.parse(req.billingMonth());
        LocalDate defaultDue = req.dueDate() != null ? req.dueDate() : ym.atDay(10);

        int created = 0;
        int skipped = 0;
        for (InternalStudentDto s : students) {
            if (StringUtils.hasText(req.batchId()) && !req.batchId().equals(s.batchId())) {
                continue;
            }
            if (paymentRepository.findByStudentIdAndBillingMonth(s.id(), req.billingMonth()).isPresent()) {
                skipped++;
                continue;
            }
            FeeStructure fs = feeStructureRepository.findByLevelIdAndActiveTrue(s.levelId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "FEE_STRUCTURE_NOT_FOUND",
                            "No active fee structure for level: " + s.levelId()));

            MonthlyPayment payment = new MonthlyPayment();
            payment.setId(UUID.randomUUID().toString());
            payment.setPaymentRef("PAY-" + req.billingMonth().replace("-", "") + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            payment.setStudentId(s.id());
            payment.setStudentCode(s.studentCode());
            payment.setStudentNameSnapshot(s.fullName());
            payment.setLevelId(s.levelId());
            payment.setBatchId(s.batchId());
            payment.setBatchNameSnapshot(s.batchName());
            payment.setBillingMonth(req.billingMonth());
            payment.setDueDate(defaultDue);
            payment.setBaseAmount(fs.getMonthlyAmount());
            payment.setDiscountAmount(BigDecimal.ZERO);
            payment.setLateFeeAmount(BigDecimal.ZERO);
            payment.setTotalPayable(fs.getMonthlyAmount());
            payment.setCurrency(fs.getCurrency());
            payment.setStatus(PaymentStatus.PENDING);
            Instant now = Instant.now();
            payment.setCreatedAt(now);
            payment.setUpdatedAt(now);
            payment.getAuditTrail().add(new PaymentAuditEntry(
                    "RECORD_GENERATED", actor.userId(), String.join(",", actor.roles()), now,
                    "Monthly fee generated for " + req.billingMonth()));
            paymentRepository.save(payment);
            created++;
        }

        return new GenerateMonthlyPaymentsResponse(req.billingMonth(), created, skipped);
    }

    public PageResponse<MonthlyPaymentDto> search(
            String billingMonth, PaymentStatus status, String batchId, String studentCode, Pageable pageable) {
        List<Criteria> criteria = new ArrayList<>();
        if (StringUtils.hasText(billingMonth)) criteria.add(Criteria.where("billingMonth").is(billingMonth.trim()));
        if (status != null) criteria.add(Criteria.where("status").is(status));
        if (StringUtils.hasText(batchId)) criteria.add(Criteria.where("batchId").is(batchId.trim()));
        if (StringUtils.hasText(studentCode)) criteria.add(Criteria.where("studentCode").regex(studentCode.trim(), "i"));

        Query query = new Query();
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria));
        }
        long total = mongoTemplate.count(query, MonthlyPayment.class);
        query.with(pageable);
        if (pageable.getSort().isUnsorted()) {
            query.with(Sort.by(Sort.Direction.DESC, "billingMonth"));
        }
        List<MonthlyPaymentDto> content = mongoTemplate.find(query, MonthlyPayment.class).stream().map(this::toDto).toList();
        Page<MonthlyPaymentDto> page = new PageImpl<>(content, pageable, total);
        return PageResponse.from(page);
    }

    public List<MonthlyPaymentDto> getByStudent(String studentId) {
        return paymentRepository.findByStudentIdOrderByBillingMonthDesc(studentId).stream().map(this::toDto).toList();
    }

    public MonthlyPaymentDto getById(String paymentId, UserPrincipal principal) {
        MonthlyPayment payment = findPaymentOrThrow(paymentId);
        enforceOwnershipOrAdmin(payment, principal);
        return toDto(payment);
    }

    public MonthlyPaymentDto uploadReceipt(
            String paymentId, MultipartFile file, UploadReceiptMetadata meta, UserPrincipal actor) {
        MonthlyPayment payment = findPaymentOrThrow(paymentId);
        enforceOwnershipOrAdmin(payment, actor);

        if (payment.getStatus() == PaymentStatus.APPROVED) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "PAYMENT_ALREADY_APPROVED",
                    "Cannot upload a receipt for an already approved payment.");
        }

        ReceiptFileValidator.ValidatedReceiptFile validated = fileValidator.validate(file);
        String receiptId = UUID.randomUUID().toString();
        String[] ymParts = payment.getBillingMonth().split("-");
        String objectPath = "receipts/%s/%s/%s/%s.%s".formatted(
                ymParts[0], ymParts[1], payment.getStudentId(), receiptId, validated.extension());

        String bucket = storageService.uploadReceipt(objectPath, validated.bytes(), validated.contentType());
        try {
            Instant now = Instant.now();
            ReceiptAttachment attachment = new ReceiptAttachment(
                    receiptId,
                    bucket,
                    objectPath,
                    file.getOriginalFilename() != null ? file.getOriginalFilename() : "receipt." + validated.extension(),
                    validated.contentType(),
                    validated.bytes().length,
                    meta.bankName().trim(),
                    meta.transferReference().trim(),
                    meta.paidDate() != null ? meta.paidDate() : LocalDate.now(),
                    actor.userId(),
                    String.join(",", actor.roles()),
                    now,
                    meta.uploaderNotes()
            );
            payment.getReceipts().add(attachment);
            payment.setStatus(PaymentStatus.PENDING);
            payment.setUpdatedAt(now);
            payment.getAuditTrail().add(new PaymentAuditEntry(
                    "RECEIPT_UPLOADED", actor.userId(), String.join(",", actor.roles()), now,
                    "Uploaded receipt " + receiptId + " (" + meta.transferReference() + ")"));
            return toDto(paymentRepository.save(payment));
        } catch (Exception ex) {
            storageService.deleteObject(bucket, objectPath);
            throw ex;
        }
    }

    public SignedUrlResponse getReceiptDownloadUrl(String paymentId, String receiptId, UserPrincipal principal) {
        MonthlyPayment payment = findPaymentOrThrow(paymentId);
        enforceOwnershipOrAdmin(payment, principal);

        ReceiptAttachment receipt = payment.getReceipts().stream()
                .filter(r -> r.receiptId().equals(receiptId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECEIPT_NOT_FOUND", "Receipt not found."));

        long ttl = gcsProperties.signedUrlTtlMinutes() > 0 ? gcsProperties.signedUrlTtlMinutes() : 10;
        URL url = storageService.generateSignedDownloadUrl(receipt.gcsBucket(), receipt.gcsObjectPath(), ttl);
        return new SignedUrlResponse(receiptId, url.toString(), ttl);
    }

    public MonthlyPaymentDto reviewPayment(String paymentId, ReviewPaymentRequest req, UserPrincipal admin) {
        if (req.decision() != PaymentStatus.APPROVED && req.decision() != PaymentStatus.REJECTED) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_REVIEW_DECISION",
                    "Review decision must be APPROVED or REJECTED.");
        }
        if (req.decision() == PaymentStatus.REJECTED && !StringUtils.hasText(req.rejectionReason())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "PAYMENT_REJECTION_REASON_REQUIRED",
                    "A rejection reason is mandatory when rejecting a payment receipt.");
        }

        MonthlyPayment payment = findPaymentOrThrow(paymentId);
        Instant now = Instant.now();
        payment.setStatus(req.decision());
        payment.setLatestReview(new PaymentReview(
                admin.userId(),
                admin.email(),
                req.decision(),
                req.decision() == PaymentStatus.REJECTED ? req.rejectionReason().trim() : null,
                req.adminRemarks(),
                now
        ));
        payment.setUpdatedAt(now);
        payment.getAuditTrail().add(new PaymentAuditEntry(
                "PAYMENT_" + req.decision().name(),
                admin.userId(),
                "ROLE_ADMIN",
                now,
                req.decision() == PaymentStatus.REJECTED ? req.rejectionReason().trim() : req.adminRemarks()
        ));
        return toDto(paymentRepository.save(payment));
    }

    public MonthlyPaymentSummaryDto getMonthlySummary(String billingMonth) {
        List<MonthlyPayment> list = paymentRepository.findByBillingMonth(billingMonth);
        long approved = list.stream().filter(p -> p.getStatus() == PaymentStatus.APPROVED).count();
        long pending = list.stream().filter(p -> p.getStatus() == PaymentStatus.PENDING).count();
        long rejected = list.stream().filter(p -> p.getStatus() == PaymentStatus.REJECTED).count();

        BigDecimal approvedAmt = list.stream()
                .filter(p -> p.getStatus() == PaymentStatus.APPROVED)
                .map(MonthlyPayment::getTotalPayable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingAmt = list.stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING)
                .map(MonthlyPayment::getTotalPayable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MonthlyPaymentSummaryDto(
                billingMonth, list.size(), approved, pending, rejected, approvedAmt, pendingAmt);
    }

    private MonthlyPayment findPaymentOrThrow(String paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment record not found."));
    }

    private void enforceOwnershipOrAdmin(MonthlyPayment payment, UserPrincipal principal) {
        if (principal.roles().contains("ROLE_ADMIN")) {
            return;
        }
        if (principal.linkedStudentIds() == null || !principal.linkedStudentIds().contains(payment.getStudentId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this student's payment record.");
        }
    }

    private MonthlyPaymentDto toDto(MonthlyPayment p) {
        return new MonthlyPaymentDto(
                p.getId(), p.getPaymentRef(), p.getStudentId(), p.getStudentCode(), p.getStudentNameSnapshot(),
                p.getLevelId(), p.getBatchId(), p.getBatchNameSnapshot(), p.getBillingMonth(), p.getDueDate(),
                p.getBaseAmount(), p.getDiscountAmount(), p.getLateFeeAmount(), p.getTotalPayable(), p.getCurrency(),
                p.getStatus(), p.getReceipts(), p.getLatestReview(), p.getAuditTrail(), p.getCreatedAt(), p.getUpdatedAt()
        );
    }
}
