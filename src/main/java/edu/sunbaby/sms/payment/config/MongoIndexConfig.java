package edu.sunbaby.sms.payment.config;

import edu.sunbaby.sms.payment.document.MonthlyPayment;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class MongoIndexConfig {

    private final MongoTemplate mongoTemplate;

    public MongoIndexConfig(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @PostConstruct
    public void ensureIndexes() {
        mongoTemplate.indexOps(MonthlyPayment.class).createIndex(
                new Index().on("studentId", Sort.Direction.ASC)
                        .on("billingMonth", Sort.Direction.ASC)
                        .named("uk_student_billing_month")
                        .unique()
        );
        mongoTemplate.indexOps(MonthlyPayment.class).createIndex(
                new Index().on("paymentRef", Sort.Direction.ASC)
                        .named("uk_payment_ref")
                        .unique()
        );
    }
}
