
package com.onlinelearning.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class OracleAnalyticsRepository {

    private final JdbcTemplate jdbc;

    public OracleAnalyticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---------------------------------------------------------
    // DATABASE UTILITIES
    // ---------------------------------------------------------

    public boolean tableExists(String tableName) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = ?",
                Long.class,
                tableName.toUpperCase()
        );
        return count != null && count > 0;
    }

    public BigDecimal getCourseCompletionPercentage(
            Long learnerId, Long courseId) {

        BigDecimal result = jdbc.queryForObject(
                "SELECT COURSE_COMPLETION(?, ?) FROM DUAL",
                BigDecimal.class,
                learnerId,
                courseId
        );

        return result != null ? result : BigDecimal.ZERO;
    }

    public void executeGenerateMonthlyPayout(LocalDate firstDayOfMonth) {
        jdbc.execute(
                "BEGIN GENERATE_MONTHLY_PAYOUT(?); END;",
                (CallableStatement cs) -> {
                    cs.setDate(1, Date.valueOf(firstDayOfMonth));
                    cs.execute();
                    return null;
                }
        );
    }

    // ---------------------------------------------------------
    // ORACLE VIEWS
    // ---------------------------------------------------------

    public List<Map<String, Object>> findCourseDetailsView() {
        return jdbc.queryForList("""
                SELECT COURSE_ID, COURSE_TITLE, INSTRUCTOR_NAME,
                       CATEGORY_NAME, PRICE
                FROM V_COURSE_DETAILS
                ORDER BY COURSE_ID DESC
                """);
    }

    public List<Map<String, Object>> findInstructorPayoutDetailsView() {
        return jdbc.queryForList("""
                SELECT PAYOUT_ID, INSTRUCTOR_NAME,
                       TO_CHAR(PAYOUT_MONTH, 'YYYY-MM-DD') AS PAYOUT_MONTH,
                       TOTAL_REVENUE, REVENUE_SHARE_PCT,
                       REFUND_AMOUNT, PAYOUT_AMOUNT, PAYOUT_STATUS
                FROM V_INSTRUCTOR_PAYOUT_DETAILS
                ORDER BY PAYOUT_MONTH DESC, PAYOUT_ID DESC
                """);
    }

    public List<Map<String, Object>> findLearnerCompletionsView(Long learnerId) {
        return jdbc.queryForList("""
                SELECT LEARNER_ID, LEARNER_NAME, COURSE_ID,
                       COURSE_TITLE, COMPLETION_PERCENTAGE
                FROM V_LEARNER_COURSE_COMPLETION
                WHERE LEARNER_ID = ?
                ORDER BY COURSE_ID
                """, learnerId);
    }

    public List<Map<String, Object>> findRecentEnrolmentsView(int limit) {
        return jdbc.queryForList("""
                SELECT ENROLMENT_ID, LEARNER_NAME, COURSE_TITLE,
                       TO_CHAR(ENROLLED_AT, 'YYYY-MM-DD"T"HH24:MI:SS.FF3"Z"') AS ENROLLED_AT, ENROLMENT_STATUS,
                       ORIGINAL_AMOUNT, DISCOUNT_AMOUNT,
                       FINAL_AMOUNT, PAYMENT_STATUS
                FROM V_LEARNER_ENROLMENTS
                ORDER BY ENROLLED_AT DESC
                FETCH FIRST ? ROWS ONLY
                """, limit);
    }

    // ---------------------------------------------------------
    // ADMIN DASHBOARD
    // ---------------------------------------------------------

    public Map<String, Object> getAdminDashboardSummary() {
        return jdbc.queryForMap("""
                SELECT
                    (SELECT COUNT(*) FROM LEARNERS)
                        AS TOTAL_LEARNERS,

                    (SELECT COUNT(*) FROM INSTRUCTORS)
                        AS TOTAL_INSTRUCTORS,

                    (SELECT COUNT(*) FROM COURSES)
                        AS TOTAL_COURSES,

                    (SELECT COUNT(*) FROM ENROLMENTS)
                        AS TOTAL_ENROLMENTS,

                    (SELECT NVL(SUM(
                        NVL(PAYMENT_AMOUNT, 0) -
                        NVL(REFUND_AMOUNT, 0)
                    ), 0)
                     FROM PAYMENTS
                     WHERE PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                    ) AS TOTAL_REVENUE,

                    (SELECT NVL(SUM(PAYOUT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUTS)
                    +
                    (SELECT NVL(SUM(ADJUSTMENT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS
                     WHERE ADJUSTMENT_STATUS IN ('PENDING', 'PAID')
                    ) AS TOTAL_INSTRUCTOR_EARNINGS,

                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE PAYOUT_STATUS = 'PENDING')
                    +
                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS
                     WHERE ADJUSTMENT_STATUS = 'PENDING'
                    ) AS PENDING_PAYOUT_COUNT,

                    (SELECT NVL(SUM(PAYOUT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE PAYOUT_STATUS = 'PENDING')
                    +
                    (SELECT NVL(SUM(ADJUSTMENT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS
                     WHERE ADJUSTMENT_STATUS = 'PENDING'
                    ) AS PENDING_PAYOUT_AMOUNT,

                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE PAYOUT_STATUS = 'PAID')
                    +
                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS
                     WHERE ADJUSTMENT_STATUS = 'PAID'
                    ) AS PAID_PAYOUT_COUNT,

                    (SELECT NVL(SUM(PAYOUT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE PAYOUT_STATUS = 'PAID')
                    +
                    (SELECT NVL(SUM(ADJUSTMENT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS
                     WHERE ADJUSTMENT_STATUS = 'PAID'
                    ) AS PAID_PAYOUT_AMOUNT
                FROM DUAL
                """);
    }

    public List<Map<String, Object>> getMonthlyRevenueChart() {
        return jdbc.queryForList("""
                SELECT
                    TO_CHAR(TRUNC(PAYMENT_DATE, 'MM'), 'YYYY-MM')
                        AS MONTH_KEY,
                    NVL(SUM(
                        NVL(PAYMENT_AMOUNT, 0) -
                        NVL(REFUND_AMOUNT, 0)
                    ), 0) AS NET_REVENUE,
                    COUNT(*) AS PAYMENT_COUNT
                FROM PAYMENTS
                WHERE PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                  AND PAYMENT_DATE IS NOT NULL
                GROUP BY TRUNC(PAYMENT_DATE, 'MM')
                ORDER BY TRUNC(PAYMENT_DATE, 'MM')
                """);
    }

    public List<Map<String, Object>> getPopularCoursesChart(int limit) {
        return jdbc.queryForList("""
                WITH ENROLMENT_STATS AS (
                    SELECT
                        COURSE_ID,
                        COUNT(DISTINCT ENROLMENT_ID) AS ENROLMENT_COUNT
                    FROM ENROLMENTS
                    WHERE ENROLMENT_STATUS <> 'CANCELLED'
                    GROUP BY COURSE_ID
                ),
                REVENUE_STATS AS (
                    SELECT
                        E.COURSE_ID,
                        SUM(
                            NVL(P.PAYMENT_AMOUNT, 0) -
                            NVL(P.REFUND_AMOUNT, 0)
                        ) AS TOTAL_REVENUE
                    FROM ENROLMENTS E
                    JOIN PAYMENTS P
                        ON P.ENROLMENT_ID = E.ENROLMENT_ID
                    WHERE E.ENROLMENT_STATUS <> 'CANCELLED'
                      AND P.PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                    GROUP BY E.COURSE_ID
                )
                SELECT
                    C.COURSE_ID,
                    C.COURSE_TITLE,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    CAT.CATEGORY_NAME,
                    NVL(ES.ENROLMENT_COUNT, 0) AS ENROLMENT_COUNT,
                    NVL(RS.TOTAL_REVENUE, 0) AS TOTAL_REVENUE
                FROM COURSES C
                JOIN INSTRUCTORS I
                    ON C.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                JOIN CATEGORIES CAT
                    ON C.CATEGORY_ID = CAT.CATEGORY_ID
                LEFT JOIN ENROLMENT_STATS ES
                    ON ES.COURSE_ID = C.COURSE_ID
                LEFT JOIN REVENUE_STATS RS
                    ON RS.COURSE_ID = C.COURSE_ID
                ORDER BY
                    ENROLMENT_COUNT DESC,
                    TOTAL_REVENUE DESC,
                    C.COURSE_ID ASC
                FETCH FIRST ? ROWS ONLY
                """, limit);
    }

    // ---------------------------------------------------------
    // INSTRUCTOR DASHBOARD
    // ---------------------------------------------------------

    public Map<String, Object> getInstructorDashboardSummary(Long instructorId) {
        return jdbc.queryForMap("""
                SELECT
                    (SELECT COUNT(*)
                     FROM COURSES
                     WHERE INSTRUCTOR_ID = ?
                    ) AS TOTAL_COURSES,

                    (SELECT COUNT(DISTINCT E.LEARNER_ID)
                     FROM ENROLMENTS E
                     JOIN COURSES C
                        ON E.COURSE_ID = C.COURSE_ID
                     WHERE C.INSTRUCTOR_ID = ?
                       AND E.ENROLMENT_STATUS <> 'CANCELLED'
                    ) AS TOTAL_LEARNERS,

                    (SELECT NVL(SUM(PAYOUT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE INSTRUCTOR_ID = ?)
                    +
                    (SELECT NVL(SUM(A.ADJUSTMENT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                     JOIN INSTRUCTOR_PAYOUTS IP
                        ON IP.PAYOUT_ID = A.PAYOUT_ID
                     WHERE IP.INSTRUCTOR_ID = ?
                       AND A.ADJUSTMENT_STATUS IN ('PENDING', 'PAID')
                    ) AS TOTAL_EARNINGS,

                    (SELECT NVL(SUM(PAYOUT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE INSTRUCTOR_ID = ?
                       AND PAYOUT_STATUS = 'PENDING')
                    +
                    (SELECT NVL(SUM(A.ADJUSTMENT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                     JOIN INSTRUCTOR_PAYOUTS IP
                        ON IP.PAYOUT_ID = A.PAYOUT_ID
                     WHERE IP.INSTRUCTOR_ID = ?
                       AND A.ADJUSTMENT_STATUS = 'PENDING'
                    ) AS PENDING_PAYOUT_AMOUNT,

                    (SELECT NVL(SUM(PAYOUT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE INSTRUCTOR_ID = ?
                       AND PAYOUT_STATUS = 'PAID')
                    +
                    (SELECT NVL(SUM(A.ADJUSTMENT_AMOUNT), 0)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                     JOIN INSTRUCTOR_PAYOUTS IP
                        ON IP.PAYOUT_ID = A.PAYOUT_ID
                     WHERE IP.INSTRUCTOR_ID = ?
                       AND A.ADJUSTMENT_STATUS = 'PAID'
                    ) AS PAID_PAYOUT_AMOUNT,

                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE INSTRUCTOR_ID = ?
                       AND PAYOUT_STATUS = 'PENDING')
                    +
                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                     JOIN INSTRUCTOR_PAYOUTS IP
                        ON IP.PAYOUT_ID = A.PAYOUT_ID
                     WHERE IP.INSTRUCTOR_ID = ?
                       AND A.ADJUSTMENT_STATUS = 'PENDING'
                    ) AS PENDING_PAYOUT_COUNT,

                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUTS
                     WHERE INSTRUCTOR_ID = ?
                       AND PAYOUT_STATUS = 'PAID')
                    +
                    (SELECT COUNT(*)
                     FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                     JOIN INSTRUCTOR_PAYOUTS IP
                        ON IP.PAYOUT_ID = A.PAYOUT_ID
                     WHERE IP.INSTRUCTOR_ID = ?
                       AND A.ADJUSTMENT_STATUS = 'PAID'
                    ) AS PAID_PAYOUT_COUNT
                FROM DUAL
                """,
                instructorId, instructorId,
                instructorId, instructorId,
                instructorId, instructorId,
                instructorId, instructorId,
                instructorId, instructorId,
                instructorId, instructorId
        );
    }

    public List<Map<String, Object>> getInstructorCoursePerformance(
            Long instructorId) {

        return jdbc.queryForList("""
                WITH PAYMENT_BY_ENROLMENT AS (
                    SELECT
                        ENROLMENT_ID,
                        SUM(
                            NVL(PAYMENT_AMOUNT, 0) -
                            NVL(REFUND_AMOUNT, 0)
                        ) AS NET_REVENUE
                    FROM PAYMENTS
                    WHERE PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                    GROUP BY ENROLMENT_ID
                ),
                ENROLMENT_METRICS AS (
                    SELECT
                        E.ENROLMENT_ID,
                        E.LEARNER_ID,
                        E.COURSE_ID,
                        NVL(P.NET_REVENUE, 0) AS NET_REVENUE,
                        NVL(
                            COURSE_COMPLETION(E.LEARNER_ID, E.COURSE_ID),
                            0
                        ) AS COMPLETION_PERCENTAGE
                    FROM ENROLMENTS E
                    LEFT JOIN PAYMENT_BY_ENROLMENT P
                        ON P.ENROLMENT_ID = E.ENROLMENT_ID
                    WHERE E.ENROLMENT_STATUS <> 'CANCELLED'
                )
                SELECT
                    C.COURSE_ID,
                    C.COURSE_TITLE,
                    C.PRICE,
                    C.COURSE_STATUS,
                    COUNT(EM.ENROLMENT_ID) AS ENROLMENT_COUNT,
                    NVL(SUM(EM.NET_REVENUE), 0) AS NET_REVENUE,
                    NVL(ROUND(AVG(EM.COMPLETION_PERCENTAGE), 2), 0)
                        AS AVG_COMPLETION_PCT
                FROM COURSES C
                LEFT JOIN ENROLMENT_METRICS EM
                    ON EM.COURSE_ID = C.COURSE_ID
                WHERE C.INSTRUCTOR_ID = ?
                GROUP BY
                    C.COURSE_ID,
                    C.COURSE_TITLE,
                    C.PRICE,
                    C.COURSE_STATUS
                ORDER BY ENROLMENT_COUNT DESC, C.COURSE_ID ASC
                """, instructorId);
    }

    public List<Map<String, Object>> getInstructorEnrolledLearners(
            Long instructorId) {

        return jdbc.queryForList("""
                SELECT
                    E.ENROLMENT_ID,
                    L.LEARNER_ID,
                    L.FIRST_NAME || ' ' || L.LAST_NAME AS LEARNER_NAME,
                    L.EMAIL AS LEARNER_EMAIL,
                    C.COURSE_ID,
                    C.COURSE_TITLE,
                    TO_CHAR(E.ENROLLED_AT, 'YYYY-MM-DD"T"HH24:MI:SS.FF3"Z"')
                        AS ENROLLED_AT,
                    E.ENROLMENT_STATUS,
                    E.FINAL_AMOUNT,
                    E.PAYMENT_STATUS,
                    COURSE_COMPLETION(L.LEARNER_ID, C.COURSE_ID)
                        AS COMPLETION_PERCENTAGE
                FROM ENROLMENTS E
                JOIN LEARNERS L
                    ON E.LEARNER_ID = L.LEARNER_ID
                JOIN COURSES C
                    ON E.COURSE_ID = C.COURSE_ID
                WHERE C.INSTRUCTOR_ID = ?
                  AND E.ENROLMENT_STATUS <> 'CANCELLED'
                ORDER BY E.ENROLLED_AT DESC
                """, instructorId);
    }

    // ---------------------------------------------------------
    // LEARNER RECENT ACTIVITIES
    // ---------------------------------------------------------

    public List<Map<String, Object>> getLearnerRecentActivities(
            Long learnerId, int limit) {

        return jdbc.queryForList("""
                SELECT
                    ACTIVITY_TYPE,
                    TITLE,
                    COURSE_TITLE,
                    TO_CHAR(RAW_ACTIVITY_AT, 'YYYY-MM-DD"T"HH24:MI:SS.FF3"Z"')
                        AS ACTIVITY_AT
                FROM (
                    SELECT
                        'ENROLMENT' AS ACTIVITY_TYPE,
                        'Enrolled in course' AS TITLE,
                        C.COURSE_TITLE,
                        E.ENROLLED_AT AS RAW_ACTIVITY_AT
                    FROM ENROLMENTS E
                    JOIN COURSES C
                        ON E.COURSE_ID = C.COURSE_ID
                    WHERE E.LEARNER_ID = ?
                      AND E.ENROLMENT_STATUS <> 'CANCELLED'

                    UNION ALL

                    SELECT
                        'LESSON_PROGRESS' AS ACTIVITY_TYPE,
                        L.LESSON_TITLE || ' (' ||
                            LP.PROGRESS_STATUS || ')' AS TITLE,
                        C.COURSE_TITLE,
                        COALESCE(LP.COMPLETED_AT, LP.STARTED_AT)
                            AS RAW_ACTIVITY_AT
                    FROM LESSON_PROGRESS LP
                    JOIN LESSONS L
                        ON LP.LESSON_ID = L.LESSON_ID
                    JOIN COURSES C
                        ON LP.COURSE_ID = C.COURSE_ID
                    WHERE LP.LEARNER_ID = ?
                      AND COALESCE(LP.COMPLETED_AT, LP.STARTED_AT)
                          IS NOT NULL

                    UNION ALL

                    SELECT
                        'QUIZ_ATTEMPT' AS ACTIVITY_TYPE,
                        Q.QUIZ_TITLE || ' (Score: ' ||
                            QA.MARKS_OBTAINED || ')' AS TITLE,
                        C.COURSE_TITLE,
                        QA.ATTEMPT_DATE AS RAW_ACTIVITY_AT
                    FROM QUIZ_ATTEMPTS QA
                    JOIN QUIZZES Q
                        ON QA.QUIZ_ID = Q.QUIZ_ID
                    JOIN COURSES C
                        ON Q.COURSE_ID = C.COURSE_ID
                    WHERE QA.LEARNER_ID = ?
                      AND QA.ATTEMPT_DATE IS NOT NULL

                    UNION ALL

                    SELECT
                        'CERTIFICATE' AS ACTIVITY_TYPE,
                        'Certificate ' ||
                            CERT.CERTIFICATE_NUMBER AS TITLE,
                        C.COURSE_TITLE,
                        CERT.ISSUED_AT AS RAW_ACTIVITY_AT
                    FROM CERTIFICATES CERT
                    JOIN COURSES C
                        ON CERT.COURSE_ID = C.COURSE_ID
                    WHERE CERT.LEARNER_ID = ?
                )
                ORDER BY RAW_ACTIVITY_AT DESC
                FETCH FIRST ? ROWS ONLY
                """, learnerId, learnerId, learnerId, learnerId, limit);
    }

    // ---------------------------------------------------------
    // INSTRUCTOR PAYOUT ADJUSTMENTS
    // ---------------------------------------------------------

    public List<Map<String, Object>> getInstructorPayoutAdjustments(
            Long instructorId) {

        return jdbc.queryForList("""
                SELECT
                    A.ADJUSTMENT_ID,
                    A.PAYOUT_ID,
                    TO_CHAR(IP.PAYOUT_MONTH, 'YYYY-MM-DD') AS PAYOUT_MONTH,
                    A.ADJUSTMENT_AMOUNT,
                    A.ADJUSTMENT_REASON,
                    A.ADJUSTMENT_STATUS,
                    TO_CHAR(A.GENERATED_AT, 'YYYY-MM-DD"T"HH24:MI:SS.FF3"Z"')
                        AS GENERATED_AT,
                    TO_CHAR(A.PAID_AT, 'YYYY-MM-DD"T"HH24:MI:SS.FF3"Z"')
                        AS PAID_AT
                FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                JOIN INSTRUCTOR_PAYOUTS IP
                    ON IP.PAYOUT_ID = A.PAYOUT_ID
                WHERE IP.INSTRUCTOR_ID = ?
                ORDER BY A.GENERATED_AT DESC
                """, instructorId);
    }

    // ---------------------------------------------------------
    // MONTHLY PAYOUT PREVIEW
    // ---------------------------------------------------------

    public List<Map<String, Object>> previewMonthlyPayout(
            LocalDate firstDayOfMonth) {

        return jdbc.queryForList("""
                WITH MONTHLY_REVENUE AS (
                    SELECT
                        I.INSTRUCTOR_ID,
                        I.FIRST_NAME,
                        I.LAST_NAME,
                        I.REVENUE_SHARE_PCT,
                        TRUNC(P.PAYMENT_DATE, 'MM') AS PAYOUT_MONTH,
                        SUM(NVL(P.PAYMENT_AMOUNT, 0)) AS TOTAL_REVENUE,
                        SUM(NVL(P.REFUND_AMOUNT, 0)) AS REFUND_AMOUNT
                    FROM PAYMENTS P
                    JOIN ENROLMENTS E
                        ON P.ENROLMENT_ID = E.ENROLMENT_ID
                    JOIN COURSES C
                        ON E.COURSE_ID = C.COURSE_ID
                    JOIN INSTRUCTORS I
                        ON C.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                    WHERE P.PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                      AND P.PAYMENT_DATE >= TRUNC(?, 'MM')
                      AND P.PAYMENT_DATE < ADD_MONTHS(TRUNC(?, 'MM'), 1)
                      AND E.ENROLMENT_STATUS <> 'CANCELLED'
                    GROUP BY
                        I.INSTRUCTOR_ID,
                        I.FIRST_NAME,
                        I.LAST_NAME,
                        I.REVENUE_SHARE_PCT,
                        TRUNC(P.PAYMENT_DATE, 'MM')
                ),
                EXISTING_PAYOUT AS (
                    SELECT
                        INSTRUCTOR_ID,
                        TRUNC(PAYOUT_MONTH, 'MM') AS PAYOUT_MONTH,
                        MAX(PAYOUT_STATUS) AS PAYOUT_STATUS
                    FROM INSTRUCTOR_PAYOUTS
                    GROUP BY
                        INSTRUCTOR_ID,
                        TRUNC(PAYOUT_MONTH, 'MM')
                )
                SELECT
                    MR.INSTRUCTOR_ID,
                    MR.FIRST_NAME || ' ' || MR.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    MR.PAYOUT_MONTH,
                    MR.TOTAL_REVENUE,
                    MR.REVENUE_SHARE_PCT,
                    MR.REFUND_AMOUNT,
                    ROUND(
                        (MR.TOTAL_REVENUE - MR.REFUND_AMOUNT)
                        * MR.REVENUE_SHARE_PCT / 100,
                        2
                    ) AS CALCULATED_PAYOUT_AMOUNT,
                    NVL(EP.PAYOUT_STATUS, 'NOT_GENERATED')
                        AS EXISTING_STATUS
                FROM MONTHLY_REVENUE MR
                LEFT JOIN EXISTING_PAYOUT EP
                    ON EP.INSTRUCTOR_ID = MR.INSTRUCTOR_ID
                   AND EP.PAYOUT_MONTH = MR.PAYOUT_MONTH
                ORDER BY CALCULATED_PAYOUT_AMOUNT DESC
                """,
                Date.valueOf(firstDayOfMonth),
                Date.valueOf(firstDayOfMonth)
        );
    }

    // ---------------------------------------------------------
    // REPORT 1: MONTHLY ENROLMENTS
    // ---------------------------------------------------------

    public List<Map<String, Object>> reportMonthlyEnrolments() {
        return jdbc.queryForList("""
                WITH PAYMENT_BY_ENROLMENT AS (
                    SELECT
                        ENROLMENT_ID,
                        SUM(
                            CASE
                                WHEN PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                                THEN NVL(PAYMENT_AMOUNT, 0)
                                ELSE 0
                            END
                        ) AS GROSS_COLLECTION,
                        SUM(
                            CASE
                                WHEN PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                                THEN NVL(REFUND_AMOUNT, 0)
                                ELSE 0
                            END
                        ) AS REFUND_AMOUNT
                    FROM PAYMENTS
                    GROUP BY ENROLMENT_ID
                )
                SELECT
                    TO_CHAR(TRUNC(E.ENROLLED_AT, 'MM'), 'YYYY-MM')
                        AS MONTH_KEY,
                    COUNT(*) AS TOTAL_ENROLMENTS,
                    SUM(
                        CASE WHEN E.PAYMENT_STATUS = 'PAID'
                             THEN 1 ELSE 0 END
                    ) AS PAID_ENROLMENTS,
                    NVL(SUM(E.ORIGINAL_AMOUNT), 0) AS GROSS_AMOUNT,
                    NVL(SUM(E.DISCOUNT_AMOUNT), 0) AS TOTAL_DISCOUNT,
                    NVL(SUM(E.FINAL_AMOUNT), 0) AS NET_AMOUNT,
                    NVL(SUM(P.GROSS_COLLECTION), 0)
                        AS SUCCESSFUL_COLLECTIONS,
                    NVL(SUM(P.REFUND_AMOUNT), 0)
                        AS REFUND_AMOUNT,
                    NVL(SUM(P.GROSS_COLLECTION), 0)
                    - NVL(SUM(P.REFUND_AMOUNT), 0)
                        AS NET_COLLECTED_REVENUE
                FROM ENROLMENTS E
                LEFT JOIN PAYMENT_BY_ENROLMENT P
                    ON P.ENROLMENT_ID = E.ENROLMENT_ID
                GROUP BY TRUNC(E.ENROLLED_AT, 'MM')
                ORDER BY TRUNC(E.ENROLLED_AT, 'MM') DESC
                """);
    }

    // ---------------------------------------------------------
    // REPORT 2: COURSE REVENUE
    // ---------------------------------------------------------

    public List<Map<String, Object>> reportCourseRevenue() {
        return jdbc.queryForList("""
                SELECT
                    C.COURSE_ID,
                    C.COURSE_TITLE,
                    CAT.CATEGORY_NAME,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    COUNT(DISTINCT E.ENROLMENT_ID) AS ENROLMENTS,
                    NVL(SUM(NVL(P.PAYMENT_AMOUNT, 0)), 0)
                        AS GROSS_REVENUE,
                    NVL(SUM(NVL(P.REFUND_AMOUNT, 0)), 0)
                        AS REFUND_AMOUNT,
                    NVL(SUM(
                        NVL(P.PAYMENT_AMOUNT, 0) -
                        NVL(P.REFUND_AMOUNT, 0)
                    ), 0) AS NET_REVENUE
                FROM COURSES C
                JOIN CATEGORIES CAT
                    ON C.CATEGORY_ID = CAT.CATEGORY_ID
                JOIN INSTRUCTORS I
                    ON C.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                LEFT JOIN ENROLMENTS E
                    ON C.COURSE_ID = E.COURSE_ID
                   AND E.ENROLMENT_STATUS <> 'CANCELLED'
                LEFT JOIN PAYMENTS P
                    ON E.ENROLMENT_ID = P.ENROLMENT_ID
                   AND P.PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                GROUP BY
                    C.COURSE_ID,
                    C.COURSE_TITLE,
                    CAT.CATEGORY_NAME,
                    I.FIRST_NAME,
                    I.LAST_NAME
                ORDER BY NET_REVENUE DESC, C.COURSE_ID ASC
                """);
    }

    // ---------------------------------------------------------
    // REPORT 3: INSTRUCTOR EARNINGS
    // ---------------------------------------------------------

    public List<Map<String, Object>> reportInstructorEarnings() {
        return jdbc.queryForList("""
                WITH COURSE_COUNTS AS (
                    SELECT
                        INSTRUCTOR_ID,
                        COUNT(*) AS COURSE_COUNT
                    FROM COURSES
                    GROUP BY INSTRUCTOR_ID
                ),
                PAYMENT_TOTALS AS (
                    SELECT
                        C.INSTRUCTOR_ID,
                        SUM(NVL(P.PAYMENT_AMOUNT, 0))
                            AS TOTAL_REVENUE,
                        SUM(NVL(P.REFUND_AMOUNT, 0))
                            AS TOTAL_REFUNDS
                    FROM PAYMENTS P
                    JOIN ENROLMENTS E
                        ON E.ENROLMENT_ID = P.ENROLMENT_ID
                    JOIN COURSES C
                        ON C.COURSE_ID = E.COURSE_ID
                    WHERE P.PAYMENT_STATUS IN ('SUCCESS', 'REFUNDED')
                      AND E.ENROLMENT_STATUS <> 'CANCELLED'
                    GROUP BY C.INSTRUCTOR_ID
                ),
                PAYOUT_TOTALS AS (
                    SELECT
                        INSTRUCTOR_ID,
                        SUM(NVL(PAYOUT_AMOUNT, 0))
                            AS BASE_PAYOUT_AMOUNT,
                        SUM(
                            CASE WHEN PAYOUT_STATUS = 'PAID'
                                 THEN NVL(PAYOUT_AMOUNT, 0)
                                 ELSE 0 END
                        ) AS BASE_PAID_AMOUNT,
                        SUM(
                            CASE WHEN PAYOUT_STATUS = 'PENDING'
                                 THEN NVL(PAYOUT_AMOUNT, 0)
                                 ELSE 0 END
                        ) AS BASE_PENDING_AMOUNT
                    FROM INSTRUCTOR_PAYOUTS
                    GROUP BY INSTRUCTOR_ID
                ),
                ADJUSTMENT_TOTALS AS (
                    SELECT
                        IP.INSTRUCTOR_ID,
                        SUM(
                            CASE
                                WHEN A.ADJUSTMENT_STATUS IN ('PENDING', 'PAID')
                                THEN NVL(A.ADJUSTMENT_AMOUNT, 0)
                                ELSE 0
                            END
                        ) AS TOTAL_ADJUSTMENT_AMOUNT,
                        SUM(
                            CASE
                                WHEN A.ADJUSTMENT_STATUS = 'PAID'
                                THEN NVL(A.ADJUSTMENT_AMOUNT, 0)
                                ELSE 0
                            END
                        ) AS PAID_ADJUSTMENT_AMOUNT,
                        SUM(
                            CASE
                                WHEN A.ADJUSTMENT_STATUS = 'PENDING'
                                THEN NVL(A.ADJUSTMENT_AMOUNT, 0)
                                ELSE 0
                            END
                        ) AS PENDING_ADJUSTMENT_AMOUNT
                    FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                    JOIN INSTRUCTOR_PAYOUTS IP
                        ON IP.PAYOUT_ID = A.PAYOUT_ID
                    GROUP BY IP.INSTRUCTOR_ID
                )
                SELECT
                    I.INSTRUCTOR_ID,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    I.EMAIL,
                    I.REVENUE_SHARE_PCT,
                    NVL(CC.COURSE_COUNT, 0) AS COURSE_COUNT,
                    NVL(PT.TOTAL_REVENUE, 0) AS TOTAL_REVENUE,
                    NVL(PT.TOTAL_REFUNDS, 0) AS TOTAL_REFUNDS,
                    NVL(PT.TOTAL_REVENUE, 0) - NVL(PT.TOTAL_REFUNDS, 0)
                        AS NET_COLLECTED_REVENUE,
                    NVL(PY.BASE_PAYOUT_AMOUNT, 0)
                    + NVL(AT.TOTAL_ADJUSTMENT_AMOUNT, 0)
                        AS TOTAL_PAYOUT_AMOUNT,
                    NVL(PY.BASE_PAID_AMOUNT, 0)
                    + NVL(AT.PAID_ADJUSTMENT_AMOUNT, 0)
                        AS PAID_AMOUNT,
                    NVL(PY.BASE_PENDING_AMOUNT, 0)
                    + NVL(AT.PENDING_ADJUSTMENT_AMOUNT, 0)
                        AS PENDING_AMOUNT
                FROM INSTRUCTORS I
                LEFT JOIN COURSE_COUNTS CC
                    ON CC.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                LEFT JOIN PAYMENT_TOTALS PT
                    ON PT.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                LEFT JOIN PAYOUT_TOTALS PY
                    ON PY.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                LEFT JOIN ADJUSTMENT_TOTALS AT
                    ON AT.INSTRUCTOR_ID = I.INSTRUCTOR_ID
                ORDER BY TOTAL_PAYOUT_AMOUNT DESC, I.INSTRUCTOR_ID ASC
                """);
    }

    // ---------------------------------------------------------
    // SHARED ADJUSTMENT PAYMENT LOOKUP
    // ---------------------------------------------------------

    /*
     * Payment ID is extracted from the existing reason text.
     * Example:
     * "Additional instructor share for successful payment 81 ..."
     *
     * This is a compatibility solution for the current schema.
     * A dedicated PAYMENT_ID column is preferable long term.
     */

    // ---------------------------------------------------------
    // REPORT 4: PENDING PAYOUTS
    // ---------------------------------------------------------

    public List<Map<String, Object>> reportPendingPayouts() {
        return jdbc.queryForList("""
                SELECT
                    IP.PAYOUT_ID,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    TO_CHAR(IP.PAYOUT_MONTH, 'YYYY-MM-DD') AS PAYOUT_MONTH,
                    IP.TOTAL_REVENUE,
                    IP.REVENUE_SHARE_PCT,
                    IP.REFUND_AMOUNT,
                    IP.PAYOUT_AMOUNT,
                    IP.PAYOUT_STATUS,
                    'PAYOUT' AS PAYOUT_TYPE,
                    CAST(NULL AS NUMBER) AS ADJUSTMENT_ID
                FROM INSTRUCTOR_PAYOUTS IP
                JOIN INSTRUCTORS I
                    ON I.INSTRUCTOR_ID = IP.INSTRUCTOR_ID
                WHERE IP.PAYOUT_STATUS = 'PENDING'

                UNION ALL

                SELECT
                    IP.PAYOUT_ID,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    TO_CHAR(IP.PAYOUT_MONTH, 'YYYY-MM-DD') AS PAYOUT_MONTH,
                    NVL(P.PAYMENT_AMOUNT, 0) AS TOTAL_REVENUE,
                    I.REVENUE_SHARE_PCT,
                    NVL(P.REFUND_AMOUNT, 0) AS REFUND_AMOUNT,
                    A.ADJUSTMENT_AMOUNT AS PAYOUT_AMOUNT,
                    A.ADJUSTMENT_STATUS AS PAYOUT_STATUS,
                    'ADJUSTMENT' AS PAYOUT_TYPE,
                    A.ADJUSTMENT_ID
                FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                JOIN INSTRUCTOR_PAYOUTS IP
                    ON IP.PAYOUT_ID = A.PAYOUT_ID
                JOIN INSTRUCTORS I
                    ON I.INSTRUCTOR_ID = IP.INSTRUCTOR_ID
                LEFT JOIN PAYMENTS P
                    ON P.PAYMENT_ID = TO_NUMBER(
                        REGEXP_SUBSTR(
                            A.ADJUSTMENT_REASON,
                            'payment[[:space:]]+([0-9]+)',
                            1, 1, 'i', 1
                        )
                    )
                WHERE A.ADJUSTMENT_STATUS = 'PENDING'

                ORDER BY PAYOUT_MONTH DESC, PAYOUT_AMOUNT DESC
                """);
    }

    // ---------------------------------------------------------
    // REPORT 5: MONTHLY PAYOUTS
    // ---------------------------------------------------------

    public List<Map<String, Object>> reportMonthlyPayouts() {
        return jdbc.queryForList("""
                SELECT
                    IP.PAYOUT_ID,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    TO_CHAR(IP.PAYOUT_MONTH, 'YYYY-MM-DD') AS PAYOUT_MONTH,
                    IP.TOTAL_REVENUE,
                    IP.REVENUE_SHARE_PCT,
                    IP.REFUND_AMOUNT,
                    IP.PAYOUT_AMOUNT,
                    IP.PAYOUT_STATUS,
                    'PAYOUT' AS PAYOUT_TYPE,
                    CAST(NULL AS NUMBER) AS ADJUSTMENT_ID
                FROM INSTRUCTOR_PAYOUTS IP
                JOIN INSTRUCTORS I
                    ON I.INSTRUCTOR_ID = IP.INSTRUCTOR_ID

                UNION ALL

                SELECT
                    IP.PAYOUT_ID,
                    I.FIRST_NAME || ' ' || I.LAST_NAME
                        AS INSTRUCTOR_NAME,
                    TO_CHAR(IP.PAYOUT_MONTH, 'YYYY-MM-DD') AS PAYOUT_MONTH,
                    NVL(P.PAYMENT_AMOUNT, 0) AS TOTAL_REVENUE,
                    I.REVENUE_SHARE_PCT,
                    NVL(P.REFUND_AMOUNT, 0) AS REFUND_AMOUNT,
                    A.ADJUSTMENT_AMOUNT AS PAYOUT_AMOUNT,
                    A.ADJUSTMENT_STATUS AS PAYOUT_STATUS,
                    'ADJUSTMENT' AS PAYOUT_TYPE,
                    A.ADJUSTMENT_ID
                FROM INSTRUCTOR_PAYOUT_ADJUSTMENTS A
                JOIN INSTRUCTOR_PAYOUTS IP
                    ON IP.PAYOUT_ID = A.PAYOUT_ID
                JOIN INSTRUCTORS I
                    ON I.INSTRUCTOR_ID = IP.INSTRUCTOR_ID
                LEFT JOIN PAYMENTS P
                    ON P.PAYMENT_ID = TO_NUMBER(
                        REGEXP_SUBSTR(
                            A.ADJUSTMENT_REASON,
                            'payment[[:space:]]+([0-9]+)',
                            1, 1, 'i', 1
                        )
                    )

                ORDER BY PAYOUT_MONTH DESC, PAYOUT_ID DESC
                """);
    }

    // ---------------------------------------------------------
    // REPORT 6: LEARNER PROGRESS
    // ---------------------------------------------------------

    public List<Map<String, Object>> reportLearnerProgress() {
        return jdbc.queryForList("""
                SELECT
                    LEARNER_ID,
                    LEARNER_NAME,
                    COURSE_ID,
                    COURSE_TITLE,
                    COMPLETION_PERCENTAGE
                FROM V_LEARNER_COURSE_COMPLETION
                ORDER BY
                    COMPLETION_PERCENTAGE DESC,
                    LEARNER_ID ASC,
                    COURSE_ID ASC
                """);
    }
}
