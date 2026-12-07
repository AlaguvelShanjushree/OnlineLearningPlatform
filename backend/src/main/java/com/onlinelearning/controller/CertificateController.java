package com.onlinelearning.controller;

import com.onlinelearning.dto.LearningDtos.CertificateDto;
import com.onlinelearning.service.CertificateService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/learner/{learnerId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public List<CertificateDto> forLearner(@PathVariable Long learnerId) {
        return certificateService.forLearner(learnerId);
    }

    @GetMapping("/verify/{certificateNumber}")
    public CertificateDto verify(@PathVariable String certificateNumber) {
        return certificateService.verify(certificateNumber);
    }
}
