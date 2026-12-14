package edu.sunbaby.sms.payment.repository;

import edu.sunbaby.sms.payment.document.MonthlyPayment;
import edu.sunbaby.sms.payment.document.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class MonthlyPaymentRepositoryTest {

    @Autowired private MonthlyPaymentRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void shouldEnforceUniqueStudentAndBillingMonthInMongoDb() {
        MonthlyPayment p1 = new MonthlyPayment();
        p1.setId(UUID.randomUUID().toString());
        p1.setPaymentRef("PAY-202612-0001");
        p1.setStudentId("st-mongo-1");
        p1.setBillingMonth("2026-12");
        p1.setTotalPayable(new BigDecimal("4500.00"));
        p1.setStatus(PaymentStatus.PENDING);
        repository.save(p1);

        assertThat(repository.findByStudentIdAndBillingMonth("st-mongo-1", "2026-12")).isPresent();

        MonthlyPayment dup = new MonthlyPayment();
        dup.setId(UUID.randomUUID().toString());
        dup.setPaymentRef("PAY-202612-0002");
        dup.setStudentId("st-mongo-1");
        dup.setBillingMonth("2026-12");
        dup.setTotalPayable(new BigDecimal("4500.00"));

        assertThatThrownBy(() -> repository.save(dup))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
