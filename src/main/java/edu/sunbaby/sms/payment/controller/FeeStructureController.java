package edu.sunbaby.sms.payment.controller;

import edu.sunbaby.sms.payment.dto.common.ApiResponse;
import edu.sunbaby.sms.payment.dto.fee.CreateFeeStructureRequest;
import edu.sunbaby.sms.payment.dto.fee.FeeStructureDto;
import edu.sunbaby.sms.payment.security.UserPrincipal;
import edu.sunbaby.sms.payment.service.FeeStructureService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fee-structures")
public class FeeStructureController {

    private final FeeStructureService service;

    public FeeStructureController(FeeStructureService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<FeeStructureDto>> listActive() {
        return ApiResponse.ok(service.listActive());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<FeeStructureDto> upsert(
            @Valid @RequestBody CreateFeeStructureRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(service.upsert(req, principal.userId()));
    }
}
