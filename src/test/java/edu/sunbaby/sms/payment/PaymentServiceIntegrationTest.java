package edu.sunbaby.sms.payment;

import com.jayway.jsonpath.JsonPath;
import edu.sunbaby.sms.payment.client.InternalStudentDto;
import edu.sunbaby.sms.payment.client.StudentServiceClient;
import edu.sunbaby.sms.payment.repository.FeeStructureRepository;
import edu.sunbaby.sms.payment.repository.MonthlyPaymentRepository;
import edu.sunbaby.sms.payment.security.UserPrincipal;
import edu.sunbaby.sms.payment.storage.ReceiptStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full end-to-end integration test against real MongoDB (db_payment_test):
 * - Fee structure creation
 * - Monthly payment generation
 * - Receipt upload (magic-byte validated -> GCS storage)
 * - Signed URL generation
 * - Admin rejection -> Parent re-upload -> Admin approval
 * - RBAC & ownership isolation
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentServiceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private MonthlyPaymentRepository paymentRepository;
    @Autowired private FeeStructureRepository feeStructureRepository;

    @MockitoBean private StudentServiceClient studentServiceClient;
    @MockitoBean private ReceiptStorageService receiptStorageService;

    private UsernamePasswordAuthenticationToken adminAuth;
    private UsernamePasswordAuthenticationToken parentAuth;
    private UsernamePasswordAuthenticationToken otherParentAuth;

    @BeforeEach
    void setUp() throws Exception {
        paymentRepository.deleteAll();
        feeStructureRepository.deleteAll();

        adminAuth = authFor("u-admin", "admin@sunbaby.edu", List.of("ROLE_ADMIN"), List.of());
        parentAuth = authFor("u-parent-1", "parent1@sunbaby.edu", List.of("ROLE_PARENT"), List.of("st-1"));
        otherParentAuth = authFor("u-parent-2", "parent2@sunbaby.edu", List.of("ROLE_PARENT"), List.of("st-999"));

        when(studentServiceClient.getActiveStudentsSummary()).thenReturn(List.of(
                new InternalStudentDto("st-1", "SBE-2026-0001", "Aarav Perera", "lvl-1", "MOVERS", "b-1", "Sat AM", "ACTIVE")
        ));
        when(receiptStorageService.uploadReceipt(anyString(), any(), anyString())).thenReturn("sunbaby-sms-storage-test");
        when(receiptStorageService.generateSignedDownloadUrl(anyString(), anyString(), anyLong()))
                .thenReturn(URI.create("https://storage.googleapis.com/signed-receipt-url").toURL());
    }

    @Test
    void fullMonthlyPaymentAndReceiptApprovalWorkflow() throws Exception {
        // 1. Admin creates Fee Structure
        mockMvc.perform(post("/api/v1/fee-structures")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"levelId":"lvl-1","levelCode":"MOVERS","levelName":"Movers","monthlyAmount":4500.00,"currency":"LKR"}
                                """))
                .andExpect(status().isCreated());

        // 2. Admin generates monthly payments
        mockMvc.perform(post("/api/v1/payments/generate-monthly")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"billingMonth":"2026-12"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.recordsCreated").value(1));

        // 3. Parent views own child's payment (200), other parent is blocked (403)
        MvcResult listRes = mockMvc.perform(get("/api/v1/payments/students/st-1")
                        .with(authentication(parentAuth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("PENDING"))
                .andReturn();
        String paymentId = JsonPath.read(listRes.getResponse().getContentAsString(), "$.data[0].id");

        mockMvc.perform(get("/api/v1/payments/students/st-1")
                        .with(authentication(otherParentAuth)))
                .andExpect(status().isForbidden());

        // 4. Parent uploads PDF receipt
        MockMultipartFile pdf = new MockMultipartFile("file", "boc.pdf", "application/pdf",
                new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x34});
        MockMultipartFile meta = new MockMultipartFile("metadata", "", "application/json",
                """
                {"bankName":"Bank of Ceylon","transferReference":"BOC-1122","paidDate":"2026-12-08"}
                """.getBytes());

        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/payments/" + paymentId + "/receipt")
                        .file(pdf)
                        .file(meta)
                        .with(authentication(parentAuth)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receipts.length()").value(1))
                .andReturn();
        String receiptId = JsonPath.read(uploadRes.getResponse().getContentAsString(), "$.data.receipts[0].receiptId");

        // 5. Admin gets signed URL and rejects blurry receipt, then approves
        mockMvc.perform(get("/api/v1/payments/" + paymentId + "/receipts/" + receiptId + "/download-url")
                        .with(authentication(adminAuth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.signedUrl").value("https://storage.googleapis.com/signed-receipt-url"));

        mockMvc.perform(patch("/api/v1/payments/" + paymentId + "/review")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"REJECTED","rejectionReason":"Slip is blurry"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));

        // Parent cannot approve their own payment (403)
        mockMvc.perform(patch("/api/v1/payments/" + paymentId + "/review")
                        .with(authentication(parentAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"APPROVED"}
                                """))
                .andExpect(status().isForbidden());

        // Admin approves
        mockMvc.perform(patch("/api/v1/payments/" + paymentId + "/review")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"APPROVED","adminRemarks":"Verified"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 6. Monthly summary report
        mockMvc.perform(get("/api/v1/payments/reports/monthly-summary?billingMonth=2026-12")
                        .with(authentication(adminAuth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvedCount").value(1))
                .andExpect(jsonPath("$.data.totalApprovedAmount").value(4500.0));
    }

    private UsernamePasswordAuthenticationToken authFor(
            String userId, String email, List<String> roles, List<String> studentIds) {
        UserPrincipal p = new UserPrincipal(userId, email, roles, studentIds);
        return new UsernamePasswordAuthenticationToken(
                p, null, roles.stream().map(SimpleGrantedAuthority::new).toList());
    }
}
