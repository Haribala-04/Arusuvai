import { PlateIcon } from './Icons';

export function Loader({ label = 'Loading...' }) {
  return (
    <div className="loader" role="status">
      <span className="spinner" />
      <span>{label}</span>
    </div>
  );
}

export function EmptyState({ title, children, action }) {
  return (
    <div className="empty">
      <div className="empty-art img-fallback" style={{ borderRadius: '50%' }}>
        <PlateIcon />
      </div>
      <h3>{title}</h3>
      {children && <p>{children}</p>}
      {action}
    </div>
  );
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="empty" role="alert">
      <h3>We couldn't load this</h3>
      <p>{message}</p>
      {onRetry && (
        <button type="button" className="btn btn-ghost" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}

export function StatusBadge({ status }) {
  const labels = { PENDING: 'Pending', CONFIRMED: 'Confirmed', REJECTED: 'Rejected', CANCELLED: 'Cancelled', COMPLETED: 'Completed' };
  return <span className={`badge badge-${status}`}>{labels[status] || status}</span>;
}

export function Price({ level }) {
  return (
    <span className="price" aria-label={`Price level ${level} of 4`}>
      {'₹'.repeat(level)}
      <span className="dim">{'₹'.repeat(4 - level)}</span>
    </span>
  );
}
