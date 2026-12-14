package edu.sunbaby.sms.payment.repository;

import edu.sunbaby.sms.payment.document.MonthlyPayment;
import edu.sunbaby.sms.payment.document.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlyPaymentRepository extends MongoRepository<MonthlyPayment, String> {
    Optional<MonthlyPayment> findByStudentIdAndBillingMonth(String studentId, String billingMonth);
    List<MonthlyPayment> findByStudentIdOrderByBillingMonthDesc(String studentId);
    List<MonthlyPayment> findByBillingMonth(String billingMonth);
    Page<MonthlyPayment> findByStatusOrderByBillingMonthDesc(PaymentStatus status, Pageable pageable);
}
