package com.foodbridge.verification;

import java.time.Clock;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class VerificationAttemptRecorder {
    private final DonationVerificationRepository verificationRepository;
    private final Clock clock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recordFailedAttempt(Long verificationId) {
        DonationVerificationEntity entity = verificationRepository.findById(verificationId)
            .orElseThrow();
        entity.setVerificationAttempts(entity.getVerificationAttempts() + 1);
        entity.setUpdatedAt(clock.instant());
        verificationRepository.save(entity);
        return entity.getVerificationAttempts();
    }
}
