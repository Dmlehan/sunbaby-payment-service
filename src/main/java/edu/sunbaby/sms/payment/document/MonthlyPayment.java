package edu.sunbaby.sms.payment.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "monthly_payments")
@CompoundIndexes({
        @CompoundIndex(name = "uk_student_billing_month", def = "{'studentId': 1, 'billingMonth': 1}", unique = true),
        @CompoundIndex(name = "idx_status_billing_month", def = "{'status': 1, 'billingMonth': -1}"),
        @CompoundIndex(name = "idx_month_batch_status", def = "{'billingMonth': 1, 'batchId': 1, 'status': 1}")
})
public class MonthlyPayment {

    @Id
    private String id;

    @Indexed(unique = true)
    private String paymentRef;

    private String studentId;
    private String studentCode;
    private String studentNameSnapshot;
    private String levelId;
    private String batchId;
    private String batchNameSnapshot;
    private String billingMonth;
    private LocalDate dueDate;
    private BigDecimal baseAmount;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private BigDecimal lateFeeAmount = BigDecimal.ZERO;
    private BigDecimal totalPayable;
    private String currency = "LKR";
    private PaymentStatus status = PaymentStatus.PENDING;
    private List<ReceiptAttachment> receipts = new ArrayList<>();
    private PaymentReview latestReview;
    private List<PaymentAuditEntry> auditTrail = new ArrayList<>();
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPaymentRef() { return paymentRef; }
    public void setPaymentRef(String paymentRef) { this.paymentRef = paymentRef; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }
    public String getStudentNameSnapshot() { return studentNameSnapshot; }
    public void setStudentNameSnapshot(String studentNameSnapshot) { this.studentNameSnapshot = studentNameSnapshot; }
    public String getLevelId() { return levelId; }
    public void setLevelId(String levelId) { this.levelId = levelId; }
    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }
    public String getBatchNameSnapshot() { return batchNameSnapshot; }
    public void setBatchNameSnapshot(String batchNameSnapshot) { this.batchNameSnapshot = batchNameSnapshot; }
    public String getBillingMonth() { return billingMonth; }
    public void setBillingMonth(String billingMonth) { this.billingMonth = billingMonth; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public BigDecimal getLateFeeAmount() { return lateFeeAmount; }
    public void setLateFeeAmount(BigDecimal lateFeeAmount) { this.lateFeeAmount = lateFeeAmount; }
    public BigDecimal getTotalPayable() { return totalPayable; }
    public void setTotalPayable(BigDecimal totalPayable) { this.totalPayable = totalPayable; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public List<ReceiptAttachment> getReceipts() { return receipts; }
    public void setReceipts(List<ReceiptAttachment> receipts) { this.receipts = receipts; }
    public PaymentReview getLatestReview() { return latestReview; }
    public void setLatestReview(PaymentReview latestReview) { this.latestReview = latestReview; }
    public List<PaymentAuditEntry> getAuditTrail() { return auditTrail; }
    public void setAuditTrail(List<PaymentAuditEntry> auditTrail) { this.auditTrail = auditTrail; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
