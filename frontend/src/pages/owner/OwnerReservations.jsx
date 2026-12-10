import { useState } from 'react';
import { ConfirmDialog } from '../../components/Modal';
import Pagination from '../../components/Pagination';
import { EmptyState, ErrorState, Loader, StatusBadge } from '../../components/States';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { ownerService } from '../../services';
import { errorMessage } from '../../services/api';
import { formatDate, formatTime } from '../../utils/format';

const TABS = [['', 'All'], ['PENDING', 'Pending'], ['CONFIRMED', 'Confirmed'], ['COMPLETED', 'Completed'], ['REJECTED', 'Rejected'], ['CANCELLED', 'Cancelled']];

export default function OwnerReservations() {
  const toast = useToast();
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const [pending, setPending] = useState(null); // { reservation, status }
  const { data, loading, error, reload } = useFetch(() => ownerService.reservations({ status: status || undefined, page, size: 10 }), [status, page]);

  const apply = async () => {
    try {
      await ownerService.updateStatus(pending.reservation.id, pending.status);
      toast.success(`Booking #${pending.reservation.id} ${pending.status.toLowerCase()}.`);
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
    setPending(null);
  };

  const ask = (reservation, next) => {
    if (next === 'CONFIRMED') {
      ownerService.updateStatus(reservation.id, next).then(() => { toast.success(`Booking #${reservation.id} confirmed.`); reload(); }).catch((e) => toast.error(errorMessage(e)));
    } else setPending({ reservation, status: next });
  };

  const labels = { REJECTED: ['Decline this booking?', 'Decline booking'], CANCELLED: ['Cancel this booking?', 'Cancel booking'], COMPLETED: ['Mark as completed?', 'Mark completed'] };

  return (
    <>
      <h1 className="dash-title">Reservations</h1>
      <div className="tabs" role="tablist">
        {TABS.map(([value, label]) => (
          <button key={label} role="tab" aria-selected={status === value} className={`tab ${status === value ? 'is-active' : ''}`} onClick={() => { setStatus(value); setPage(0); }}>{label}</button>
        ))}
      </div>
      {loading && !data ? <Loader label="Loading reservations..." /> : error ? <ErrorState message={error} onRetry={reload} /> : data.content.length === 0 ? (
        <div className="panel panel-body"><EmptyState title="No reservations here">Bookings from diners will show up in this list.</EmptyState></div>
      ) : (
        <section className={`panel ${loading ? 'is-refreshing' : ''}`}>
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>#</th><th>Guest</th><th>When</th><th>Table</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
              <tbody>
                {data.content.map((r) => (
                  <tr key={r.id}>
                    <td data-label="#">{r.id}</td>
                    <td data-label="Guest"><strong>{r.customerName}</strong><br /><span className="muted small">{r.customerPhone || 'No phone'}, {r.guests} {r.guests === 1 ? 'guest' : 'guests'}</span>{r.specialRequest && <><br /><span className="small">Note: {r.specialRequest}</span></>}</td>
                    <td data-label="When">{formatDate(r.reservationDate)}<br /><span className="muted small">{formatTime(r.startTime)} to {formatTime(r.endTime)}</span></td>
                    <td data-label="Table">{r.tableLabel} ({r.tableCapacity})</td>
                    <td data-label="Status"><StatusBadge status={r.status} /></td>
                    <td className="actions">
                      {r.status === 'PENDING' && <>
                        <button className="btn btn-primary btn-sm" onClick={() => ask(r, 'CONFIRMED')}>Confirm</button>
                        <button className="btn btn-danger btn-sm" onClick={() => ask(r, 'REJECTED')}>Decline</button>
                      </>}
                      {r.status === 'CONFIRMED' && <>
                        <button className="btn btn-ghost btn-sm" onClick={() => ask(r, 'COMPLETED')}>Complete</button>
                        <button className="btn btn-danger btn-sm" onClick={() => ask(r, 'CANCELLED')}>Cancel</button>
                      </>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </section>
      )}
      {pending && (
        <ConfirmDialog title={labels[pending.status][0]} confirmLabel={labels[pending.status][1]} danger={pending.status !== 'COMPLETED'}
          message={`Booking #${pending.reservation.id} for ${pending.reservation.customerName} on ${formatDate(pending.reservation.reservationDate)} at ${formatTime(pending.reservation.startTime)}.`}
          onConfirm={apply} onCancel={() => setPending(null)} />
      )}
    </>
  );
}
