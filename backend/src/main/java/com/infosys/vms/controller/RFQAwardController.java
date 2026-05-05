package com.infosys.vms.controller;

import com.infosys.vms.dto.request.RFQAwardRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.RFQAwardResponseDTO;
import com.infosys.vms.service.RFQAwardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/awards")
@RequiredArgsConstructor
public class RFQAwardController {

    private final RFQAwardService rfqAwardService;

    @PostMapping
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<RFQAwardResponseDTO>> award(@Valid @RequestBody RFQAwardRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(rfqAwardService.awardRFQ(dto), "RFQ awarded"));
    }

    @GetMapping("/rfq/{rfqId}")
    public ResponseEntity<ApiResponse<RFQAwardResponseDTO>> getByRFQ(@PathVariable Long rfqId) {
        return ResponseEntity.ok(ApiResponse.success(rfqAwardService.getAwardByRFQ(rfqId)));
    }
}
