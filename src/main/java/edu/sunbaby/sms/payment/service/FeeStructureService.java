package edu.sunbaby.sms.payment.service;

import edu.sunbaby.sms.payment.document.FeeStructure;
import edu.sunbaby.sms.payment.dto.fee.CreateFeeStructureRequest;
import edu.sunbaby.sms.payment.dto.fee.FeeStructureDto;
import edu.sunbaby.sms.payment.repository.FeeStructureRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class FeeStructureService {

    private final FeeStructureRepository repository;

    public FeeStructureService(FeeStructureRepository repository) {
        this.repository = repository;
    }

    public List<FeeStructureDto> listActive() {
        return repository.findByActiveTrueOrderByLevelCodeAsc().stream().map(this::toDto).toList();
    }

    public FeeStructureDto upsert(CreateFeeStructureRequest req, String actorUserId) {
        FeeStructure fs = repository.findByLevelIdAndActiveTrue(req.levelId())
                .orElseGet(() -> {
                    FeeStructure created = new FeeStructure();
                    created.setId(UUID.randomUUID().toString());
                    created.setCreatedAt(Instant.now());
                    return created;
                });

        fs.setLevelId(req.levelId());
        fs.setLevelCode(req.levelCode().trim().toUpperCase());
        fs.setLevelName(req.levelName().trim());
        fs.setMonthlyAmount(req.monthlyAmount());
        fs.setCurrency(req.currency() != null && !req.currency().isBlank() ? req.currency().trim().toUpperCase() : "LKR");
        fs.setDueDayOfMonth(req.dueDayOfMonth() != null ? req.dueDayOfMonth() : 10);
        fs.setEffectiveFrom(req.effectiveFrom() != null ? req.effectiveFrom() : LocalDate.now());
        fs.setActive(true);
        fs.setUpdatedByUserId(actorUserId);
        fs.setUpdatedAt(Instant.now());
        return toDto(repository.save(fs));
    }

    private FeeStructureDto toDto(FeeStructure fs) {
        return new FeeStructureDto(
                fs.getId(), fs.getLevelId(), fs.getLevelCode(), fs.getLevelName(),
                fs.getMonthlyAmount(), fs.getCurrency(), fs.getDueDayOfMonth(), fs.getEffectiveFrom(), fs.isActive());
    }
}
