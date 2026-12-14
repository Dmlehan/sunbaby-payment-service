package edu.sunbaby.sms.payment.repository;

import edu.sunbaby.sms.payment.document.FeeStructure;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FeeStructureRepository extends MongoRepository<FeeStructure, String> {
    List<FeeStructure> findByActiveTrueOrderByLevelCodeAsc();
    Optional<FeeStructure> findByLevelIdAndActiveTrue(String levelId);
}
