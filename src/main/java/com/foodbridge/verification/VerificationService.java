package com.foodbridge.verification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.pickup.PickupEntity;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.pickup.PickupService;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.reservation.ConfirmationCodeService;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import com.foodbridge.verification.dto.VerificationDto;
import com.foodbridge.verification.dto.VerifyHandoverRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class VerificationService {
    private static final long MAX_FILE_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_MEDIA_TYPES = Set.of(
        "image/jpeg", "image/png", "image/webp", "application/pdf");

    private final DonationVerificationRepository verificationRepository;
    private final VerificationSubmissionRepository submissionRepository;
    private final VerificationEvidenceRepository evidenceRepository;
    private final VerificationAttemptRecorder attemptRecorder;
    private final PickupRepository pickupRepository;
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final OrganizationMemberRepository memberRepository;
    private final PickupService pickupService;
    private final ConfirmationCodeService confirmationCodeService;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public VerificationDto getByPickupId(AuthenticatedUser user, Long pickupId) {
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        pickupService.ensureCanAccessPickup(user, pickup, reservation, listing);

        DonationVerificationEntity verification = verificationRepository.findByPickupId(pickupId)
            .orElseThrow(() -> ApiException.notFound("Verification record not created yet; confirm collection first"));
        return toDto(verification, pickup, reservation, listing);
    }

    @Transactional
    public VerificationDto verifyHandover(AuthenticatedUser user, Long pickupId, VerifyHandoverRequest request) {
        if (user.role() != UserRole.DONOR && user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("PARTY_REQUIRED",
                "Only donor or recipient organization members can verify handover quantities");
        }
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        pickupService.ensureCanAccessPickup(user, pickup, reservation, listing);

        if (pickup.getStatus() != PickupStatus.COLLECTED) {
            throw ApiException.conflict("PICKUP_NOT_COLLECTED",
                "Pickup must be COLLECTED before handover verification (current: " + pickup.getStatus() + ")");
        }

        Instant now = clock.instant();
        DonationVerificationEntity verification = verificationRepository.findByPickupId(pickupId)
            .orElseThrow(() -> ApiException.notFound("Verification record not found"));

        if (verification.getVerificationStatus() == VerificationPartyStatus.MATCHED) {
            throw ApiException.conflict("ALREADY_VERIFIED",
                "Donation handover is already verified and matched");
        }

        VerificationParty party = user.role() == UserRole.DONOR
            ? VerificationParty.DONOR : VerificationParty.RECIPIENT;

        if (party == VerificationParty.DONOR) {
            if (verification.getVerificationAttempts() >= properties.getSecurity().getMaxVerificationAttempts()) {
                throw ApiException.unprocessable("VERIFICATION_CODE_LOCKED",
                    "Maximum confirmation code attempts exceeded");
            }
            if (request.confirmationCode() == null || request.confirmationCode().isBlank()) {
                throw ApiException.badRequest("CONFIRMATION_CODE_REQUIRED",
                    "Recipient confirmation code is required for donor verification");
            }
            if (!confirmationCodeService.matches(request.confirmationCode(), verification.getConfirmedCodeHash())) {
                int attempts = attemptRecorder.recordFailedAttempt(verification.getId());
                throw ApiException.unprocessable("INVALID_CONFIRMATION_CODE",
                    "Confirmation code does not match (attempt " + attempts + " of "
                        + properties.getSecurity().getMaxVerificationAttempts() + ")");
            }
            verification.setDonorConfirmedQty(request.confirmedQty());
        } else {
            verification.setRecipientConfirmedQty(request.confirmedQty());
        }

        if (request.discrepancyNote() != null && !request.discrepancyNote().isBlank()) {
            verification.setDiscrepancyNote(request.discrepancyNote().trim());
        }

        VerificationSubmissionId subId = new VerificationSubmissionId(pickupId, party);
        VerificationSubmissionEntity submission = submissionRepository.findById(subId)
            .orElseGet(() -> {
                VerificationSubmissionEntity s = new VerificationSubmissionEntity();
                s.setId(subId);
                return s;
            });
        submission.setConfirmedQty(request.confirmedQty());
        submission.setSubmittedAt(now);
        submissionRepository.save(submission);

        String fromStatus = verification.getVerificationStatus().name();
        if (verification.getDonorConfirmedQty() == null) {
            verification.setVerificationStatus(VerificationPartyStatus.AWAITING_DONOR);
        } else if (verification.getRecipientConfirmedQty() == null) {
            verification.setVerificationStatus(VerificationPartyStatus.AWAITING_RECIPIENT);
        } else if (verification.getDonorConfirmedQty().compareTo(verification.getRecipientConfirmedQty()) == 0) {
            verification.setVerificationStatus(VerificationPartyStatus.MATCHED);
            verification.setVerifiedAt(now);

            String resFrom = reservation.getStatus().name();
            reservation.setStatus(ReservationStatus.VERIFIED);
            reservation.setVerifiedQty(verification.getDonorConfirmedQty());
            reservation.setVerifiedAt(now);
            reservation.setUpdatedAt(now);
            reservationRepository.save(reservation);

            domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
                resFrom, ReservationStatus.VERIFIED.name(),
                Map.of("verifiedQty", reservation.getVerifiedQty()));

            notifyBothParties(listing, reservation,
                "VERIFICATION_MATCHED:" + pickupId,
                "VERIFICATION_MATCHED",
                "Donation handover verified",
                "Verified " + reservation.getVerifiedQty() + " " + listing.getUnit()
                    + " for \"" + listing.getTitle() + "\".",
                pickupId);
        } else {
            if (verification.getDiscrepancyNote() == null || verification.getDiscrepancyNote().isBlank()) {
                throw ApiException.unprocessable("DISCREPANCY_NOTE_REQUIRED",
                    "Donor quantity (" + verification.getDonorConfirmedQty() + ") and recipient quantity ("
                        + verification.getRecipientConfirmedQty()
                        + ") do not match. A discrepancy note is required.");
            }
            verification.setVerificationStatus(VerificationPartyStatus.MISMATCHED);
            String resFrom = reservation.getStatus().name();
            if (reservation.getStatus() != ReservationStatus.DISPUTED) {
                reservation.setStatus(ReservationStatus.DISPUTED);
                reservation.setUpdatedAt(now);
                reservationRepository.save(reservation);
                domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
                    resFrom, ReservationStatus.DISPUTED.name(),
                    Map.of("discrepancyNote", verification.getDiscrepancyNote()));
            }
            notifyBothParties(listing, reservation,
                "VERIFICATION_MISMATCH:" + pickupId + ":" + now.toEpochMilli(),
                "VERIFICATION_DISCREPANCY",
                "Quantity discrepancy recorded",
                "Mismatch for \"" + listing.getTitle() + "\": donor="
                    + verification.getDonorConfirmedQty() + ", recipient="
                    + verification.getRecipientConfirmedQty() + ". Note: " + verification.getDiscrepancyNote(),
                pickupId);
        }

        verification.setUpdatedAt(now);
        verification = verificationRepository.save(verification);

        domainEventWriter.record("DONATION_VERIFICATION", String.valueOf(verification.getId()), user.userId(),
            fromStatus, verification.getVerificationStatus().name(),
            Map.of("party", party.name(), "confirmedQty", request.confirmedQty()));

        return toDto(verification, pickup, reservation, listing);
    }

    @Transactional
    public VerificationDto.EvidenceDto uploadEvidence(AuthenticatedUser user, Long pickupId, MultipartFile file) {
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        pickupService.ensureCanAccessPickup(user, pickup, reservation, listing);

        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("EMPTY_FILE", "Evidence file must not be empty");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw ApiException.badRequest("FILE_TOO_LARGE", "Evidence file must not exceed 5 MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MEDIA_TYPES.contains(contentType.toLowerCase())) {
            throw ApiException.badRequest("UNSUPPORTED_MEDIA_TYPE",
                "Only JPEG, PNG, WEBP, and PDF files are allowed");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw ApiException.badRequest("FILE_READ_ERROR", "Could not read uploaded file");
        }
        if (!matchesMagicBytes(contentType.toLowerCase(), bytes)) {
            throw ApiException.badRequest("INVALID_FILE_SIGNATURE",
                "File content does not match declared media type");
        }

        String storageKey = UUID.randomUUID().toString();
        Path dir = Path.of(properties.getStorage().getEvidenceDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(storageKey).normalize();
            if (!target.startsWith(dir)) {
                throw ApiException.badRequest("INVALID_STORAGE_PATH", "Invalid storage path");
            }
            Files.write(target, bytes);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist evidence file", ex);
        }

        VerificationEvidenceEntity entity = new VerificationEvidenceEntity();
        entity.setPickupId(pickupId);
        entity.setUploadedByUserId(user.userId());
        entity.setStorageKey(storageKey);
        entity.setMediaType(contentType.toLowerCase());
        entity.setSha256(sha256Hex(bytes));
        entity.setOriginalSize(file.getSize());
        entity.setCreatedAt(clock.instant());
        entity = evidenceRepository.save(entity);

        domainEventWriter.record("VERIFICATION_EVIDENCE", String.valueOf(entity.getId()), user.userId(),
            null, "UPLOADED", Map.of("pickupId", pickupId, "mediaType", entity.getMediaType()));

        return toEvidenceDto(entity);
    }

    @Transactional(readOnly = true)
    public List<VerificationDto.EvidenceDto> listEvidence(AuthenticatedUser user, Long pickupId) {
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        pickupService.ensureCanAccessPickup(user, pickup, reservation, listing);

        return evidenceRepository.findByPickupIdOrderByCreatedAtDesc(pickupId).stream()
            .map(this::toEvidenceDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public EvidenceContent loadEvidenceContent(AuthenticatedUser user, Long pickupId, Long evidenceId) {
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        pickupService.ensureCanAccessPickup(user, pickup, reservation, listing);

        VerificationEvidenceEntity entity = evidenceRepository.findByIdAndPickupId(evidenceId, pickupId)
            .orElseThrow(() -> ApiException.notFound("Evidence not found"));
        Path dir = Path.of(properties.getStorage().getEvidenceDir()).toAbsolutePath().normalize();
        Path target = dir.resolve(entity.getStorageKey()).normalize();
        if (!target.startsWith(dir) || !Files.exists(target)) {
            throw ApiException.notFound("Evidence file not found");
        }
        try {
            return new EvidenceContent(entity.getMediaType(), Files.readAllBytes(target));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read evidence file", ex);
        }
    }

    public record EvidenceContent(String mediaType, byte[] bytes) {}

    private void notifyBothParties(FoodListingEntity listing, ReservationEntity reservation,
                                   String dedupeKey, String type, String title, String message, Long pickupId) {
        List<Long> userIds = new ArrayList<>();
        memberRepository.findByIdOrgId(listing.getDonorOrgId()).forEach(m -> userIds.add(m.getId().getUserId()));
        memberRepository.findByIdOrgId(reservation.getRecipientOrgId()).forEach(m -> userIds.add(m.getId().getUserId()));
        outboxWriter.enqueue(dedupeKey, type, userIds, title, message,
            Map.of("pickupId", pickupId, "reservationId", reservation.getId()));
    }

    private VerificationDto toDto(DonationVerificationEntity v, PickupEntity pickup,
                                  ReservationEntity reservation, FoodListingEntity listing) {
        List<VerificationDto.EvidenceDto> evidence = evidenceRepository.findByPickupIdOrderByCreatedAtDesc(v.getPickupId())
            .stream().map(this::toEvidenceDto).toList();
        return new VerificationDto(
            v.getId(),
            v.getPickupId(),
            reservation.getId(),
            listing.getId(),
            listing.getTitle(),
            reservation.getRequestedQty(),
            listing.getUnit(),
            v.getVerificationStatus(),
            reservation.getStatus(),
            v.getDonorConfirmedQty(),
            v.getRecipientConfirmedQty(),
            v.getVerificationAttempts(),
            v.getDiscrepancyNote(),
            v.getVerifiedAt(),
            evidence,
            v.getCreatedAt(),
            v.getUpdatedAt()
        );
    }

    private VerificationDto.EvidenceDto toEvidenceDto(VerificationEvidenceEntity e) {
        return new VerificationDto.EvidenceDto(
            e.getId(), e.getPickupId(), e.getUploadedByUserId(),
            e.getMediaType(), e.getSha256(), e.getOriginalSize(), e.getCreatedAt());
    }

    private boolean matchesMagicBytes(String mediaType, byte[] bytes) {
        if (bytes.length < 4) {
            return false;
        }
        return switch (mediaType) {
            case "image/jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "image/png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "image/webp" -> bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            case "application/pdf" -> bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
            default -> false;
        };
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
