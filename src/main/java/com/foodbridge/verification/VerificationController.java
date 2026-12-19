package com.foodbridge.verification;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.verification.dto.VerificationDto;
import com.foodbridge.verification.dto.VerifyHandoverRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/pickups/{id}")
@RequiredArgsConstructor
public class VerificationController {
    private final VerificationService verificationService;

    @GetMapping("/verification")
    public ResponseEntity<VerificationDto> getVerification(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(verificationService.getByPickupId(user, id));
    }

    @PostMapping("/verify")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT')")
    public ResponseEntity<VerificationDto> verify(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody VerifyHandoverRequest request) {
        return ResponseEntity.ok(verificationService.verifyHandover(user, id, request));
    }

    @PostMapping(value = "/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VerificationDto.EvidenceDto> uploadEvidence(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(verificationService.uploadEvidence(user, id, file));
    }

    @GetMapping("/evidence")
    public ResponseEntity<List<VerificationDto.EvidenceDto>> listEvidence(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(verificationService.listEvidence(user, id));
    }

    @GetMapping("/evidence/{evidenceId}/content")
    public ResponseEntity<byte[]> getEvidenceContent(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @PathVariable Long evidenceId) {
        VerificationService.EvidenceContent content = verificationService.loadEvidenceContent(user, id, evidenceId);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, content.mediaType())
            .header(HttpHeaders.CACHE_CONTROL, "private, max-age=300")
            .body(content.bytes());
    }
}
