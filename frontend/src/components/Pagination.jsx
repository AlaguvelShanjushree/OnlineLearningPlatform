import React from 'react';

export default function Pagination({ pageInfo, page, onPageChange }) {
  const totalPages = pageInfo?.totalPages ?? 1;
  if (totalPages <= 1) return null;

  return (
    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginTop: 18, flexWrap: 'wrap', gap: 10 }}>
      <span style={{ fontSize: '0.86rem', color: 'var(--muted)' }}>
        Page <strong>{page + 1}</strong> of <strong>{totalPages}</strong> ({pageInfo?.totalElements ?? 0} total)
      </span>
      <div style={{ display: 'flex', gap: 8 }}>
        <button type="button" className="btn btn-outline btn-sm" disabled={page <= 0} onClick={() => onPageChange(page - 1)}>
          Previous
        </button>
        <button type="button" className="btn btn-outline btn-sm" disabled={page + 1 >= totalPages} onClick={() => onPageChange(page + 1)}>
          Next
        </button>
      </div>
    </div>
  );
}
