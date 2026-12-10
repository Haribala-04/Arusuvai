import { Link } from 'react-router-dom';
import { StatusBadge } from './States';
import { CalendarIcon, ClockIcon, PinIcon, UsersIcon } from './Icons';
import { formatDate, formatDateTime, formatTime } from '../utils/format';

export default function BookingCard({ reservation: r, onCancel }) {
  return (
    <article className="booking-card">
      <div className="booking-card-head">
        <div>
          <h3>
            <Link to={`/restaurants/${r.restaurantId}`}>{r.restaurantName}</Link>
          </h3>
          <span className="muted small"><PinIcon /> {r.restaurantCity}</span>
        </div>
        <StatusBadge status={r.status} />
      </div>

      <ul className="booking-facts">
        <li><CalendarIcon /> {formatDate(r.reservationDate)}</li>
        <li><ClockIcon /> {formatTime(r.startTime)} to {formatTime(r.endTime)}</li>
        <li><UsersIcon /> {r.guests} {r.guests === 1 ? 'guest' : 'guests'}, table {r.tableLabel}</li>
      </ul>

      {r.specialRequest && <p className="small muted">Note: {r.specialRequest}</p>}

      <div className="booking-card-foot">
        <span className="small muted">Booking #{r.id}, made {formatDateTime(r.createdAt)}</span>
        <div className="row">
          <Link className="btn btn-ghost btn-sm" to={`/booking/${r.id}`}>Details</Link>
          {r.canCancel && onCancel && (
            <button type="button" className="btn btn-danger btn-sm" onClick={() => onCancel(r)}>
              Cancel booking
            </button>
          )}
        </div>
      </div>
    </article>
  );
}
