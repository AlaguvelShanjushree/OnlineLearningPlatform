
const TIME_ZONE = 'Asia/Kolkata';
const LOCALE = 'en-IN';

// Format currency in Indian Rupees
export function formatCurrency(value) {
  const num = Number(value ?? 0);

  return new Intl.NumberFormat(LOCALE, {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  }).format(Number.isNaN(num) ? 0 : num);
}

function normalizeUtcTimestamp(value) {
  const str = String(value).trim();
  const hasTimezone = /(?:Z|[+-]\d{2}:?\d{2})$/i.test(str);
  return !hasTimezone && /^\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}/.test(str)
    ? str.replace(' ', 'T') + 'Z'
    : str;
}

// Format date consistently in IST
export function formatDate(value) {
  if (!value) return '—';

  const str = String(value).trim();
  const dateOnly = str.match(/^(\d{4})-(\d{2})-(\d{2})$/);

  if (dateOnly) {
    const [, year, month, day] = dateOnly;

    const date = new Date(Date.UTC(
      Number(year),
      Number(month) - 1,
      Number(day),
      12
    ));

    return new Intl.DateTimeFormat(LOCALE, {
      timeZone: TIME_ZONE,
      year: 'numeric',
      month: 'short',
      day: 'numeric'
    }).format(date);
  }

  const date = new Date(normalizeUtcTimestamp(str));

  if (Number.isNaN(date.getTime())) return str;

  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: TIME_ZONE,
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  }).format(date);
}

// Format date and time consistently in IST.
// Timezone-free backend timestamps are treated as UTC.
export function formatDateTime(value) {
  if (!value) return '—';

  const str = String(value).trim();
  const date = new Date(normalizeUtcTimestamp(str));

  if (Number.isNaN(date.getTime())) return str;

  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: TIME_ZONE,
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true
  }).format(date);
}

// Format month without timezone shifting (e.g. "December 2026")
export function formatMonth(value) {
  if (!value) return '—';

  const str = String(value).trim();
  const match = str.match(/^(\d{4})-(\d{2})(?:-\d{2})?$/);

  if (match) {
    const [, year, month] = match;

    const date = new Date(Date.UTC(
      Number(year),
      Number(month) - 1,
      1,
      12
    ));

    return new Intl.DateTimeFormat(LOCALE, {
      timeZone: TIME_ZONE,
      year: 'numeric',
      month: 'long'
    }).format(date);
  }

  const date = new Date(normalizeUtcTimestamp(str));
  if (Number.isNaN(date.getTime())) return str;

  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: TIME_ZONE,
    year: 'numeric',
    month: 'long'
  }).format(date);
}

// Extract readable API error messages
export function extractApiError(
  err,
  fallback = 'Something went wrong. Please try again.'
) {
  const data = err?.response?.data;

  if (data?.fieldErrors && typeof data.fieldErrors === 'object') {
    const first = Object.entries(data.fieldErrors)
      .map(([key, value]) => `${key}: ${value}`)
      .join('; ');

    if (first) return first;
  }

  if (data?.message) return data.message;
  if (data?.error) return data.error;
  if (err?.message) return err.message;

  return fallback;
}

// Export report data as CSV
export function exportRowsToCsv(filename, rows) {
  if (!rows || rows.length === 0) return;

  const headers = Object.keys(rows[0]);

  const escape = (value) => {
    const str = value == null ? '' : String(value);
    return `"${str.replace(/"/g, '""')}"`;
  };

  const csv = [
    headers.join(','),
    ...rows.map((row) =>
      headers.map((header) => escape(row[header])).join(',')
    )
  ].join('\n');

  const blob = new Blob([csv], {
    type: 'text/csv;charset=utf-8;'
  });

  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');

  anchor.href = url;
  anchor.download = filename;
  anchor.click();

  URL.revokeObjectURL(url);
}
