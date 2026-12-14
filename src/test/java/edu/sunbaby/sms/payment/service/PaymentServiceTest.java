package edu.sunbaby.sms.payment.service;

import edu.sunbaby.sms.payment.client.StudentServiceClient;
import edu.sunbaby.sms.payment.config.GcsProperties;
import edu.sunbaby.sms.payment.document.MonthlyPayment;
import edu.sunbaby.sms.payment.document.PaymentStatus;
import edu.sunbaby.sms.payment.dto.payment.ReviewPaymentRequest;
import edu.sunbaby.sms.payment.dto.payment.UploadReceiptMetadata;
import edu.sunbaby.sms.payment.exception.ApiException;
import edu.sunbaby.sms.payment.repository.FeeStructureRepository;
import edu.sunbaby.sms.payment.repository.MonthlyPaymentRepository;
import edu.sunbaby.sms.payment.security.UserPrincipal;
import edu.sunbaby.sms.payment.storage.ReceiptFileValidator;
import edu.sunbaby.sms.payment.storage.ReceiptStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private MonthlyPaymentRepository paymentRepository;
    @Mock private FeeStructureRepository feeStructureRepository;
    @Mock private StudentServiceClient studentServiceClient;
    @Mock private ReceiptStorageService storageService;
    @Mock private MongoTemplate mongoTemplate;

    private PaymentService paymentService;
    private MonthlyPayment payment;
    private final UserPrincipal parent = new UserPrincipal("u-p1", "parent@sunbaby.edu", List.of("ROLE_PARENT"), List.of("st-1"));
    private final UserPrincipal admin = new UserPrincipal("u-a1", "admin@sunbaby.edu", List.of("ROLE_ADMIN"), List.of());

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository, feeStructureRepository, studentServiceClient,
                new ReceiptFileValidator(), storageService,
                new GcsProperties(false, "test-bucket", 10), mongoTemplate);

        payment = new MonthlyPayment();
        payment.setId("pay-1");
        payment.setStudentId("st-1");
        payment.setBillingMonth("2026-12");
        payment.setTotalPayable(new BigDecimal("4500.00"));
        payment.setStatus(PaymentStatus.PENDING);
    }

    @Test
    void uploadReceiptShouldCompensateDeleteGcsObjectIfMongoSaveFails() {
        when(paymentRepository.findById("pay-1")).thenReturn(Optional.of(payment));
        when(storageService.uploadReceipt(any(), any(), any())).thenReturn("test-bucket");
        when(paymentRepository.save(any())).thenThrow(new RuntimeException("Mongo write failed"));

        MockMultipartFile pdf = new MockMultipartFile("file", "slip.pdf", "application/pdf",
                new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D});
        UploadReceiptMetadata meta = new UploadReceiptMetadata("BOC", "REF-1", LocalDate.now(), "Dec");

        assertThatThrownBy(() -> paymentService.uploadReceipt("pay-1", pdf, meta, parent))
                .isInstanceOf(RuntimeException.class);

        verify(storageService).deleteObject(eq("test-bucket"), startsWith("receipts/2026/12/st-1/"));
    }

    @Test
    void reviewShouldRequireRejectionReasonWhenRejected() {
        ReviewPaymentRequest req = new ReviewPaymentRequest(PaymentStatus.REJECTED, "  ", "blurry");
        assertThatThrownBy(() -> paymentService.reviewPayment("pay-1", req, admin))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @Test
    void uploadReceiptShouldBlockAlreadyApprovedPayment() {
        payment.setStatus(PaymentStatus.APPROVED);
        when(paymentRepository.findById("pay-1")).thenReturn(Optional.of(payment));

        MockMultipartFile pdf = new MockMultipartFile("file", "slip.pdf", "application/pdf",
                new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D});
        UploadReceiptMetadata meta = new UploadReceiptMetadata("BOC", "REF-1", LocalDate.now(), null);

        assertThatThrownBy(() -> paymentService.uploadReceipt("pay-1", pdf, meta, parent))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    }
}
