import { useState } from 'react';
import Pagination from '../../components/Pagination';
import { EmptyState, ErrorState, Loader, StatusBadge } from '../../components/States';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { formatDate, formatTime } from '../../utils/format';

const TABS = [['', 'All'], ['PENDING', 'Pending'], ['CONFIRMED', 'Confirmed'], ['COMPLETED', 'Completed'], ['REJECTED', 'Rejected'], ['CANCELLED', 'Cancelled']];

export default function AdminReservations() {
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const { data, loading, error, reload } = useFetch(() => adminService.reservations({ status: status || undefined, page, size: 10 }), [status, page]);

  return (
    <>
      <h1 className="dash-title">All reservations</h1>
      <div className="tabs" role="tablist">
        {TABS.map(([value, label]) => (
          <button key={label} role="tab" aria-selected={status === value} className={`tab ${status === value ? 'is-active' : ''}`} onClick={() => { setStatus(value); setPage(0); }}>{label}</button>
        ))}
      </div>
      {loading && !data ? <Loader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.content.length === 0 ? (
        <div className="panel panel-body"><EmptyState title="No reservations found">Try another status filter.</EmptyState></div>
      ) : (
        <section className={`panel ${loading ? 'is-refreshing' : ''}`}>
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>#</th><th>Guest</th><th>Restaurant</th><th>When</th><th>Table</th><th>Status</th></tr></thead>
              <tbody>
                {data.content.map((r) => (
                  <tr key={r.id}>
                    <td data-label="#">{r.id}</td>
                    <td data-label="Guest"><strong>{r.customerName}</strong><br /><span className="muted small">{r.guests} {r.guests === 1 ? 'guest' : 'guests'}</span></td>
                    <td data-label="Restaurant">{r.restaurantName}<br /><span className="muted small">{r.restaurantCity}</span></td>
                    <td data-label="When">{formatDate(r.reservationDate)}<br /><span className="muted small">{formatTime(r.startTime)} to {formatTime(r.endTime)}</span></td>
                    <td data-label="Table">{r.tableLabel}</td>
                    <td data-label="Status"><StatusBadge status={r.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </section>
      )}
    </>
  );
}
