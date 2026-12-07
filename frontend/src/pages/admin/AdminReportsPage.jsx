import React, { useEffect, useState } from 'react';
import { Download, Info } from 'lucide-react';
import { adminApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import EmptyState from '../../components/EmptyState';
import StatusBadge from '../../components/StatusBadge';
import { useToast } from '../../hooks/useToast';
import { exportRowsToCsv, extractApiError, formatCurrency, formatMonth } from '../../utils/formatters';

const REPORTS = [
  { key: 'monthly-enrolments', label: 'Monthly Enrolments' },
  { key: 'course-revenue', label: 'Course Revenue' },
  { key: 'instructor-earnings', label: 'Instructor Earnings' },
  { key: 'monthly-payouts', label: 'Monthly Payouts' },
  { key: 'pending-payouts', label: 'Pending Payouts' },
  { key: 'learner-progress', label: 'Learner Progress' },
  { key: 'popular-courses', label: 'Popular Courses' }
];

const REPORT_CONFIG = {
  'monthly-enrolments': {
    description:
      'Compares monthly enrolment pricing (Net Enrolment Value = Original Amount - Discount Amount, including pending enrolments) against actual cash collected (Net Collected Revenue = Successful Collections - Refund Amount, excluding PENDING and FAILED payments).',
    columns: [
      { key: 'MONTH_KEY', label: 'Month', format: 'month' },
      { key: 'TOTAL_ENROLMENTS', label: 'Total Enrolments', format: 'number' },
      { key: 'PAID_ENROLMENTS', label: 'Paid Enrolments', format: 'number' },
      {
        key: 'GROSS_AMOUNT',
        label: 'Gross Enrolment Value',
        format: 'currency',
        tooltip: 'Sum of original course prices across all enrolments before discounts.'
      },
      {
        key: 'TOTAL_DISCOUNT',
        label: 'Discount Amount',
        format: 'currency',
        tooltip: 'Total promotional coupon discounts applied to enrolments.'
      },
      {
        key: 'NET_AMOUNT',
        label: 'Net Enrolment Value',
        format: 'currency',
        tooltip: 'Original Amount - Discount Amount. Reflects discounted enrolment value, not necessarily collected cash.'
      },
      {
        key: 'SUCCESSFUL_COLLECTIONS',
        label: 'Successful Collections',
        format: 'currency',
        tooltip: 'Actual payments with status SUCCESS or REFUNDED; excludes PENDING and FAILED payments.'
      },
      {
        key: 'REFUND_AMOUNT',
        label: 'Refund Amount',
        format: 'currency',
        tooltip: 'Total refunds recorded against successful payments (deducted once).'
      },
      {
        key: 'NET_COLLECTED_REVENUE',
        label: 'Net Collected Revenue',
        format: 'currency',
        tooltip: 'Successful Collections - Refund Amount.'
      }
    ]
  },
  'course-revenue': {
    description:
      'Actual collected revenue per course from SUCCESS and REFUNDED payments on non-cancelled enrolments. PENDING and FAILED payments are excluded from collected revenue.',
    columns: [
      { key: 'COURSE_ID', label: 'Course ID', format: 'id' },
      { key: 'COURSE_TITLE', label: 'Course Title', format: 'text' },
      { key: 'CATEGORY_NAME', label: 'Category', format: 'text' },
      { key: 'INSTRUCTOR_NAME', label: 'Instructor', format: 'text' },
      {
        key: 'ENROLMENTS',
        label: 'Enrolments',
        format: 'number',
        tooltip: 'Count of non-cancelled enrolments in this course.'
      },
      {
        key: 'GROSS_REVENUE',
        label: 'Successful Collections',
        format: 'currency',
        tooltip: 'Payments with status SUCCESS or REFUNDED; excludes PENDING and FAILED payments.'
      },
      {
        key: 'REFUND_AMOUNT',
        label: 'Refund Amount',
        format: 'currency',
        tooltip: 'Refunded amount deducted once from Successful Collections.'
      },
      {
        key: 'NET_REVENUE',
        label: 'Net Collected Revenue',
        format: 'currency',
        tooltip: 'Successful Collections - Refund Amount.'
      }
    ]
  },
  'instructor-earnings': {
    description:
      'Reconciles each instructor’s Net Collected Revenue (excluding PENDING/FAILED payments) with regular monthly payouts and post-payout adjustments: Instructor Payout = (Eligible Successful Revenue - Refunds) × Revenue Share % / 100.',
    columns: [
      { key: 'INSTRUCTOR_ID', label: 'ID', format: 'id' },
      { key: 'INSTRUCTOR_NAME', label: 'Instructor', format: 'text' },
      { key: 'EMAIL', label: 'Email', format: 'text' },
      { key: 'COURSE_COUNT', label: 'Courses', format: 'number' },
      {
        key: 'REVENUE_SHARE_PCT',
        label: 'Instructor Revenue Share',
        format: 'pct',
        tooltip: 'Instructor share percentage applied to Net Collected Revenue.'
      },
      {
        key: 'TOTAL_REVENUE',
        label: 'Successful Collections',
        format: 'currency',
        tooltip: 'Eligible payments (SUCCESS or REFUNDED); excludes PENDING and FAILED payments.'
      },
      {
        key: 'TOTAL_REFUNDS',
        label: 'Refund Amount',
        format: 'currency',
        tooltip: 'Total refunds deducted once before revenue share calculation.'
      },
      {
        key: 'NET_COLLECTED_REVENUE',
        label: 'Net Collected Revenue',
        format: 'currency',
        tooltip: 'Successful Collections - Refund Amount.'
      },
      {
        key: 'TOTAL_PAYOUT_AMOUNT',
        label: 'Instructor Payout',
        format: 'currency',
        tooltip: 'Total of regular monthly payouts plus payout adjustments.'
      },
      {
        key: 'PAID_AMOUNT',
        label: 'Paid Payout',
        format: 'currency',
        tooltip: 'Regular payouts and adjustments marked PAID.'
      },
      {
        key: 'PENDING_AMOUNT',
        label: 'Pending Payout',
        format: 'currency',
        tooltip: 'Regular payouts and adjustments currently PENDING settlement.'
      }
    ]
  },
  'monthly-payouts': {
    description:
      'Full payout ledger combining regular monthly payouts and related post-payout adjustments. Each adjustment inherits its parent payout month.',
    columns: [
      { key: 'PAYOUT_ID', label: 'Payout ID', format: 'id' },
      { key: 'PAYOUT_TYPE', label: 'Type', format: 'status' },
      { key: 'ADJUSTMENT_ID', label: 'Adjustment ID', format: 'optionalId' },
      { key: 'INSTRUCTOR_NAME', label: 'Instructor', format: 'text' },
      {
        key: 'PAYOUT_MONTH',
        label: 'Payout Month',
        format: 'month',
        tooltip: 'Calendar payout period; adjustments match their parent regular payout month.'
      },
      {
        key: 'TOTAL_REVENUE',
        label: 'Successful Collections',
        format: 'currency',
        tooltip: 'Eligible successful payments for the period or adjustment (excludes PENDING/FAILED).'
      },
      { key: 'REVENUE_SHARE_PCT', label: 'Instructor Revenue Share', format: 'pct' },
      { key: 'REFUND_AMOUNT', label: 'Refund Amount', format: 'currency' },
      {
        key: 'PAYOUT_AMOUNT',
        label: 'Instructor Payout',
        format: 'currency',
        tooltip: '(Eligible Successful Revenue - Refunds) × Revenue Share % / 100.'
      },
      { key: 'PAYOUT_STATUS', label: 'Status', format: 'status' }
    ]
  },
  'pending-payouts': {
    description:
      'Outstanding regular payouts and payout adjustments awaiting payment settlement.',
    columns: [
      { key: 'PAYOUT_ID', label: 'Payout ID', format: 'id' },
      { key: 'PAYOUT_TYPE', label: 'Type', format: 'status' },
      { key: 'ADJUSTMENT_ID', label: 'Adjustment ID', format: 'optionalId' },
      { key: 'INSTRUCTOR_NAME', label: 'Instructor', format: 'text' },
      { key: 'PAYOUT_MONTH', label: 'Payout Month', format: 'month' },
      { key: 'TOTAL_REVENUE', label: 'Successful Collections', format: 'currency' },
      { key: 'REVENUE_SHARE_PCT', label: 'Instructor Revenue Share', format: 'pct' },
      { key: 'REFUND_AMOUNT', label: 'Refund Amount', format: 'currency' },
      { key: 'PAYOUT_AMOUNT', label: 'Pending Payout', format: 'currency' },
      { key: 'PAYOUT_STATUS', label: 'Status', format: 'status' }
    ]
  },
  'learner-progress': {
    description:
      'Course completion percentages computed by Oracle function COURSE_COMPLETION across all enrolled learners.',
    columns: [
      { key: 'LEARNER_ID', label: 'Learner ID', format: 'id' },
      { key: 'LEARNER_NAME', label: 'Learner', format: 'text' },
      { key: 'COURSE_ID', label: 'Course ID', format: 'id' },
      { key: 'COURSE_TITLE', label: 'Course Title', format: 'text' },
      { key: 'COMPLETION_PERCENTAGE', label: 'Completion %', format: 'pct' }
    ]
  },
  'popular-courses': {
    description:
      'Top courses ranked by non-cancelled enrolments and Net Collected Revenue (Successful Collections - Refund Amount; excludes PENDING and FAILED payments).',
    columns: [
      { key: 'COURSE_ID', label: 'Course ID', format: 'id' },
      { key: 'COURSE_TITLE', label: 'Course Title', format: 'text' },
      { key: 'INSTRUCTOR_NAME', label: 'Instructor', format: 'text' },
      { key: 'CATEGORY_NAME', label: 'Category', format: 'text' },
      { key: 'ENROLMENT_COUNT', label: 'Enrolments', format: 'number' },
      {
        key: 'TOTAL_REVENUE',
        label: 'Net Collected Revenue',
        format: 'currency',
        tooltip: 'Successful Collections - Refund Amount (excludes PENDING and FAILED payments).'
      }
    ]
  }
};

function formatCell(value, format) {
  if (value == null) return '—';
  switch (format) {
    case 'currency':
      return formatCurrency(value);
    case 'month':
      return formatMonth(value);
    case 'pct':
      return `${value}%`;
    case 'id':
    case 'optionalId':
      return `#${value}`;
    case 'status':
      return <StatusBadge status={value} />;
    default:
      return String(value);
  }
}

export default function AdminReportsPage() {
  const { error } = useToast();
  const [activeReport, setActiveReport] = useState(REPORTS[0].key);
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    adminApi.getReport(activeReport)
      .then((res) => setRows(res || []))
      .catch((err) => error(extractApiError(err, 'Failed to load report')))
      .finally(() => setLoading(false));
  }, [activeReport, error]);

  const config = REPORT_CONFIG[activeReport];
  const columns = config?.columns || (rows.length > 0
    ? Object.keys(rows[0]).map((key) => ({ key, label: key.replace(/_/g, ' '), format: 'text' }))
    : []);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Reports &amp; Analytics</h1>
          <p className="page-subtitle">All 7 enterprise reports generated directly from Oracle SQL &amp; views with standardized financial definitions.</p>
        </div>
        <button
          type="button"
          className="btn btn-outline"
          disabled={rows.length === 0}
          onClick={() => exportRowsToCsv(`${activeReport}.csv`, rows)}
        >
          <Download size={16} /> Export CSV
        </button>
      </div>

      <div className="tabs">
        {REPORTS.map((r) => (
          <button
            key={r.key}
            type="button"
            className={`tab-btn ${activeReport === r.key ? 'active' : ''}`}
            onClick={() => setActiveReport(r.key)}
          >
            {r.label}
          </button>
        ))}
      </div>

      {config?.description && (
        <div className="card" style={{ marginBottom: 16, padding: '12px 16px', display: 'flex', alignItems: 'flex-start', gap: 10, background: 'var(--bg)' }}>
          <Info size={18} color="var(--primary)" style={{ flexShrink: 0, marginTop: 2 }} />
          <div style={{ fontSize: '0.88rem', color: 'var(--muted)' }}>{config.description}</div>
        </div>
      )}

      {loading ? <LoadingSpinner label="Generating report from Oracle..." /> : rows.length === 0 ? (
        <EmptyState title="No report rows" message="No matching records found in Oracle for this report." />
      ) : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  {columns.map((col) => (
                    <th key={col.key} title={col.tooltip || undefined}>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, cursor: col.tooltip ? 'help' : 'default' }}>
                        {col.label}
                        {col.tooltip && <Info size={13} color="var(--muted)" />}
                      </span>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {rows.map((row, idx) => (
                  <tr key={idx}>
                    {columns.map((col) => (
                      <td key={col.key}>{formatCell(row[col.key], col.format)}</td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
