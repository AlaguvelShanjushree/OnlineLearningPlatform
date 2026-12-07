import React from 'react';

export function SimpleBarChart({ title, data = [], labelKey, valueKey, valueFormatter = (v) => v }) {
  const maxVal = Math.max(1, ...data.map((d) => Number(d[valueKey] || 0)));

  return (
    <div className="card">
      <h3 style={{ margin: '0 0 16px', fontSize: '1.05rem', color: 'var(--navy)' }}>{title}</h3>
      {data.length === 0 ? (
        <p style={{ color: 'var(--muted)', fontSize: '0.9rem' }}>No chart data available yet.</p>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {data.map((item, idx) => {
            const val = Number(item[valueKey] || 0);
            const pct = Math.max(4, Math.round((val / maxVal) * 100));
            return (
              <div key={idx}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: 4 }}>
                  <span style={{ fontWeight: 600, color: '#334155' }}>{item[labelKey]}</span>
                  <span style={{ fontWeight: 700, color: 'var(--navy)' }}>{valueFormatter(val, item)}</span>
                </div>
                <div className="progress-track" style={{ height: 11 }}>
                  <div className="progress-fill" style={{ width: `${pct}%` }} />
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
