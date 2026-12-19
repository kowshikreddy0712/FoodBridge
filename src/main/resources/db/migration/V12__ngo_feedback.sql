CREATE TABLE ngo_feedback (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    organization_id BIGINT UNSIGNED NOT NULL,
    submitted_by BIGINT UNSIGNED NOT NULL,
    rating INT NOT NULL,
    feedback VARCHAR(300) NOT NULL,
    public_consent BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_ngo_feedback_org (organization_id),
    KEY idx_ngo_feedback_public (public_consent, updated_at),
    KEY idx_ngo_feedback_user (submitted_by),
    CONSTRAINT chk_ngo_feedback_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_ngo_feedback_feedback_length CHECK (CHAR_LENGTH(TRIM(feedback)) BETWEEN 1 AND 300),
    CONSTRAINT fk_ngo_feedback_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_ngo_feedback_user FOREIGN KEY (submitted_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
