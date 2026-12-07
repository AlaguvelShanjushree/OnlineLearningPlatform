-- Optional additive migration for formal certificate revocation support (Issue 4).
-- Do NOT execute unless the business owner approves post-completion full refunds with certificate revocation.
-- Safe and non-destructive: preserves all existing CERTIFICATES rows with CERTIFICATE_STATUS = 'VALID'.

ALTER TABLE CERTIFICATES ADD (
    CERTIFICATE_STATUS VARCHAR2(30) DEFAULT 'VALID' NOT NULL,
    REVOKED_AT TIMESTAMP(6),
    REVOCATION_REASON VARCHAR2(500)
);

ALTER TABLE CERTIFICATES
    ADD CONSTRAINT CHK_CERTIFICATE_STATUS
    CHECK (CERTIFICATE_STATUS IN ('VALID', 'REVOKED'));
