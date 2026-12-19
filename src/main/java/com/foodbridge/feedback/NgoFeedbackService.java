package com.foodbridge.feedback;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.feedback.dto.FeedbackRequest;
import com.foodbridge.feedback.dto.FeedbackResponse;
import com.foodbridge.feedback.dto.PublicFeedbackResponse;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NgoFeedbackService {
    private static final int MAX_FEEDBACK_LENGTH = 300;
    private static final int MAX_PAGE_SIZE = 50;

    private final NgoFeedbackRepository feedbackRepository;
    private final OrganizationPolicy organizationPolicy;
    private final OrganizationRepository organizationRepository;

    @Transactional
    public FeedbackResponse submit(AuthenticatedUser user, FeedbackRequest request) {
        OrganizationEntity organization = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);

        if (feedbackRepository.existsByOrganizationId(organization.getId())) {
            throw ApiException.conflict("FEEDBACK_ALREADY_EXISTS",
                "Your organization has already submitted feedback. You can edit it instead.");
        }

        NgoFeedback feedback = new NgoFeedback();
        feedback.setOrganizationId(organization.getId());
        feedback.setSubmittedBy(user.userId());
        applyContent(feedback, request);

        try {
            NgoFeedback saved = feedbackRepository.saveAndFlush(feedback);
            return toResponse(saved, organization);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("FEEDBACK_ALREADY_EXISTS",
                "Your organization has already submitted feedback. You can edit it instead.");
        }
    }

    @Transactional(readOnly = true)
    public Optional<FeedbackResponse> getMine(AuthenticatedUser user) {
        OrganizationEntity organization = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        return feedbackRepository.findByOrganizationId(organization.getId())
            .map(feedback -> toResponse(feedback, organization));
    }

    @Transactional
    public FeedbackResponse updateMine(AuthenticatedUser user, FeedbackRequest request) {
        OrganizationEntity organization = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        NgoFeedback feedback = feedbackRepository.findByOrganizationId(organization.getId())
            .orElseThrow(() -> ApiException.notFound("No feedback found for your organization"));
        applyContent(feedback, request);
        NgoFeedback saved = feedbackRepository.saveAndFlush(feedback);
        return toResponse(saved, organization);
    }

    @Transactional
    public void deleteMine(AuthenticatedUser user) {
        OrganizationEntity organization = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        NgoFeedback feedback = feedbackRepository.findByOrganizationId(organization.getId())
            .orElseThrow(() -> ApiException.notFound("No feedback found for your organization"));
        feedbackRepository.delete(feedback);
    }

    @Transactional(readOnly = true)
    public Page<PublicFeedbackResponse> listPublic(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        Page<NgoFeedback> feedbackPage = feedbackRepository.findPublicFeedback(
            VerificationStatus.APPROVED, OrganizationType.RECIPIENT_ORG, pageable);

        Set<Long> organizationIds = feedbackPage.getContent().stream()
            .map(NgoFeedback::getOrganizationId)
            .collect(Collectors.toSet());
        Map<Long, OrganizationEntity> organizations = organizationIds.isEmpty()
            ? Map.of()
            : organizationRepository.findAllById(organizationIds).stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity()));

        return feedbackPage.map(feedback ->
            toPublicResponse(feedback, organizations.get(feedback.getOrganizationId())));
    }

    private void applyContent(NgoFeedback feedback, FeedbackRequest request) {
        Integer rating = request.rating();
        if (rating == null || rating < 1 || rating > 5) {
            throw ApiException.badRequest("INVALID_RATING", "Rating must be between 1 and 5");
        }
        String normalized = request.feedback() == null ? "" : request.feedback().trim();
        if (normalized.isEmpty() || normalized.length() > MAX_FEEDBACK_LENGTH) {
            throw ApiException.badRequest("INVALID_FEEDBACK",
                "Feedback must contain between 1 and " + MAX_FEEDBACK_LENGTH + " characters");
        }
        feedback.setRating(rating);
        feedback.setFeedback(normalized);
        if (request.publicConsent() != null) {
            feedback.setPublicConsent(request.publicConsent());
        } else if (feedback.getId() == null) {
            feedback.setPublicConsent(false);
        }
    }

    private FeedbackResponse toResponse(NgoFeedback feedback, OrganizationEntity organization) {
        return new FeedbackResponse(
            feedback.getId(),
            feedback.getOrganizationId(),
            organization != null ? organization.getName() : null,
            feedback.getRating(),
            feedback.getFeedback(),
            feedback.isPublicConsent(),
            feedback.getCreatedAt(),
            feedback.getUpdatedAt()
        );
    }

    private PublicFeedbackResponse toPublicResponse(NgoFeedback feedback, OrganizationEntity organization) {
        return new PublicFeedbackResponse(
            feedback.getId(),
            organization != null ? organization.getName() : "NGO Partner",
            feedback.getRating(),
            feedback.getFeedback(),
            feedback.getCreatedAt() != null ? feedback.getCreatedAt() : feedback.getUpdatedAt()
        );
    }
}
