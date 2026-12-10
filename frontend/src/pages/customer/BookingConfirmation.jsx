import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { ConfirmDialog } from '../../components/Modal';
import { CheckIcon } from '../../components/Icons';
import { ErrorState, Loader, StatusBadge } from '../../components/States';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { reservationService } from '../../services';
import { errorMessage } from '../../services/api';
import { formatDate, formatDateTime, formatTime } from '../../utils/format';

const STATUS_NOTE = {
  PENDING: 'The restaurant has your request and will confirm it shortly. The table is held for you in the meantime.',
  CONFIRMED: 'The restaurant has confirmed your table. See you there.',
  REJECTED: 'The restaurant could not accept this request. You can book another time or table.',
  CANCELLED: 'This booking was cancelled and the table has been released.',
  COMPLETED: 'This visit is complete. We hope you enjoyed it.',
};

export default function BookingConfirmation() {
  const { id } = useParams();
  const location = useLocation();
  const toast = useToast();
  const { data: r, loading, error, reload } = useFetch(() => reservationService.get(id), [id]);
  const [confirming, setConfirming] = useState(false);
  const justBooked = !!location.state?.justBooked;

  if (loading && !r) return <Loader label="Loading booking..." />;
  if (error) {
    return (
      <div className="container section">
        <ErrorState message={error} onRetry={reload} />
        <p style={{ textAlign: 'center' }}><Link to="/dashboard">Back to my bookings</Link></p>
      </div>
    );
  }

  const cancel = async () => {
    try {
      await reservationService.cancel(r.id);
      toast.success('Booking cancelled. The table has been released.');
      setConfirming(false);
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
      setConfirming(false);
    }
  };

  return (
    <div className="container section-tight">
      <div className="card card-pad confirm-card">
        {justBooked && r.status === 'PENDING' ? (
          <>
            <span className="confirm-tick"><CheckIcon /></span>
            <h1 className="auth-title">Table requested</h1>
            <p className="muted">Your booking number is <strong>#{r.id}</strong>.</p>
          </>
        ) : (
          <>
            <h1 className="auth-title">Booking #{r.id}</h1>
            <div style={{ marginBottom: '0.6rem' }}><StatusBadge status={r.status} /></div>
          </>
        )}
        <p className="alert alert-info" style={{ textAlign: 'left' }}>{STATUS_NOTE[r.status]}</p>

        <dl className="detail-list">
          <div><dt>Restaurant</dt><dd><Link to={`/restaurants/${r.restaurantId}`}>{r.restaurantName}</Link><br /><span className="muted small">{r.restaurantAddress}</span></dd></div>
          <div><dt>Date</dt><dd>{formatDate(r.reservationDate)}</dd></div>
          <div><dt>Time</dt><dd>{formatTime(r.startTime)} to {formatTime(r.endTime)}</dd></div>
          <div><dt>Table</dt><dd>{r.tableLabel}, seats {r.tableCapacity}</dd></div>
          <div><dt>Guests</dt><dd>{r.guests}</dd></div>
          <div><dt>Status</dt><dd><StatusBadge status={r.status} /></dd></div>
          {r.specialRequest && <div><dt>Your note</dt><dd>{r.specialRequest}</dd></div>}
          <div><dt>Booked on</dt><dd>{formatDateTime(r.createdAt)}</dd></div>
        </dl>

        <div className="row" style={{ justifyContent: 'center', marginTop: '1.5rem' }}>
          <Link className="btn btn-primary" to="/dashboard">My bookings</Link>
          <Link className="btn btn-ghost" to="/restaurants">Find another restaurant</Link>
          {r.canCancel && <button type="button" className="btn btn-danger" onClick={() => setConfirming(true)}>Cancel booking</button>}
        </div>
      </div>

      {confirming && (
        <ConfirmDialog
          title="Cancel this booking?"
          message={`Your table at ${r.restaurantName} on ${formatDate(r.reservationDate)} at ${formatTime(r.startTime)} will be released for other diners.`}
          confirmLabel="Cancel booking"
          danger
          onConfirm={cancel}
          onCancel={() => setConfirming(false)}
        />
      )}
    </div>
  );
}
