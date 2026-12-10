import { formatDate } from '../utils/format';

/** Simple responsive SVG bar chart. `data` = [{ label, value }]. */
export function BarChart({ data, color = 'var(--leaf)', unit = 'bookings', labelFormatter }) {
  const max = Math.max(1, ...data.map((d) => d.value));
  const W = 560;
  const H = 220;
  const pad = { top: 22, bottom: 34, left: 8, right: 8 };
  const slot = (W - pad.left - pad.right) / Math.max(1, data.length);
  const barW = Math.min(46, slot * 0.6);
  const summary = data.map((d) => `${labelFormatter ? labelFormatter(d.label) : d.label}: ${d.value} ${unit}`).join(', ');

  return (
    <svg className="chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label={summary}>
      <line x1={pad.left} x2={W - pad.right} y1={H - pad.bottom} y2={H - pad.bottom} stroke="var(--line-strong)" />
      {data.map((d, i) => {
        const h = ((H - pad.top - pad.bottom) * d.value) / max;
        const x = pad.left + slot * i + (slot - barW) / 2;
        const y = H - pad.bottom - h;
        return (
          <g key={d.label}>
            <rect x={x} y={d.value ? y : H - pad.bottom - 2} width={barW} height={d.value ? h : 2} rx="6" fill={d.value ? color : 'var(--line-strong)'} />
            <text x={x + barW / 2} y={y - 6} textAnchor="middle" fontSize="13" fontWeight="700" fill="var(--ink)">
              {d.value || ''}
            </text>
            <text x={x + barW / 2} y={H - 12} textAnchor="middle" fontSize="12" fill="var(--ink-soft)">
              {labelFormatter ? labelFormatter(d.label) : d.label}
            </text>
          </g>
        );
      })}
    </svg>
  );
}

export const dayLabel = (iso) => formatDate(iso, false).split(',')[0];

const STATUS_COLORS = {
  PENDING: 'var(--turmeric)',
  CONFIRMED: 'var(--leaf)',
  COMPLETED: 'var(--info)',
  CANCELLED: '#a9a392',
  REJECTED: 'var(--terracotta)',
};

/** Donut chart of reservation statuses with a legend. `data` = [{ status, count }]. */
export function StatusDonut({ data }) {
  const total = data.reduce((sum, d) => sum + d.count, 0);
  const R = 52;
  const C = 2 * Math.PI * R;
  let offset = 0;
  return (
    <div className="donut-wrap">
      <svg viewBox="0 0 140 140" className="donut" role="img" aria-label={data.map((d) => `${d.status}: ${d.count}`).join(', ')}>
        <circle cx="70" cy="70" r={R} fill="none" stroke="var(--cream-deep)" strokeWidth="20" />
        {total > 0 &&
          data
            .filter((d) => d.count > 0)
            .map((d) => {
              const len = (d.count / total) * C;
              const el = (
                <circle
                  key={d.status}
                  cx="70" cy="70" r={R} fill="none" strokeWidth="20"
                  stroke={STATUS_COLORS[d.status]}
                  strokeDasharray={`${len} ${C - len}`}
                  strokeDashoffset={-offset}
                  transform="rotate(-90 70 70)"
                />
              );
              offset += len;
              return el;
            })}
        <text x="70" y="68" textAnchor="middle" fontSize="26" fontWeight="800" fill="var(--leaf)" fontFamily="var(--font-display)">{total}</text>
        <text x="70" y="86" textAnchor="middle" fontSize="11" fill="var(--ink-soft)">total</text>
      </svg>
      <ul className="donut-legend">
        {data.map((d) => (
          <li key={d.status}>
            <span className="dot" style={{ background: STATUS_COLORS[d.status] }} />
            <span>{d.status.charAt(0) + d.status.slice(1).toLowerCase()}</span>
            <strong>{d.count}</strong>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function StatCard({ label, value, hint, tone }) {
  return (
    <div className={`stat-card ${tone ? `stat-${tone}` : ''}`}>
      <span className="stat-value">{value}</span>
      <span className="stat-label">{label}</span>
      {hint && <span className="stat-hint">{hint}</span>}
    </div>
  );
}
