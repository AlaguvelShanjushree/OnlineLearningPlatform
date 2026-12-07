# Refund and Certificate Policy

## 1. Purpose
This document defines the unified business policy governing refunds, enrolment lifecycle, lesson/quiz access, and certificate validity across the Admin Portal, Learner Portal, and Public Certificate Verification endpoint.

## 2. Policy Rules

| Scenario | Full Refund (`refundAmount == paymentAmount`) | Partial Refund (`0 < refundAmount < paymentAmount`) |
| --- | --- | --- |
| **Incomplete Course (no certificate issued)** | **Allowed.** Payment status becomes `REFUNDED`, enrolment `paymentStatus` becomes `REFUNDED`, and `enrolmentStatus` transitions to `CANCELLED`. Lesson progress updates and quiz submissions are blocked so a certificate cannot be issued. | **Allowed.** Payment status and enrolment `paymentStatus` become `REFUNDED`; `enrolmentStatus` remains `ACTIVE` because net tuition remains paid. |
| **Completed Course or Certificate Issued** | **Blocked by default.** `PaymentService.refund` rejects 100% refunds once completion reaches 100% (`COMPLETED`) or a certificate exists, preventing contradictory valid-certificate + zero-net-payment states. | **Allowed (Fee Adjustment).** Net tuition remains positive, completion stays `COMPLETED`, and the issued certificate remains valid with status `VALID_PARTIAL_REFUND` disclosed across Learner Certificates and Public Verification. |

## 3. Existing Historical Record Preservation
- Existing record **Payment #41** (Enrolment #61, Learner #21, Course #1): `PAYMENT_AMOUNT = 1800`, `REFUND_AMOUNT = 800`, `ENROLMENT_STATUS = COMPLETED`, `CERTIFICATE_ID = 41` (`CERT-21-1-20261205094935597`) is preserved intact without deletion or silent revocation.
- Because ₹1,000 net tuition remained paid and the course was completed at 100%, the Admin, Learner, and Public Verification pages consistently display this certificate as `VALID_PARTIAL_REFUND` with an explicit policy note.

## 4. Optional Future Extension (Requires Explicit Approval)
If the organization decides that **full refunds must also be permitted after course completion / certificate issuance** (with formal certificate revocation):
1. Review and run the additive migration script `database/migration_scripts/005_certificate_status_and_refund_policy.sql` (adds `CERTIFICATE_STATUS`, `REVOKED_AT`, and `REVOCATION_REASON` to `CERTIFICATES` with default `'VALID'`, preserving all existing certificate rows).
2. Update `PaymentService.refund` and `CertificateService` to revoke the certificate and cancel the enrolment when an approved full post-completion refund is processed.
