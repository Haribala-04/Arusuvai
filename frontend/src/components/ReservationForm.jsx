import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import useDebounce from '../hooks/useDebounce';
import { reservationService, restaurantService } from '../services';
import { errorMessage } from '../services/api';
import { addDaysIso, formatDate, formatTime, todayIso } from '../utils/format';
import Field from './Field';
import { Loader } from './States';

const MAX_GUESTS = 20;
const MAX_ADVANCE_DAYS = 60;

/**
 * Reservation workflow: date -> guests -> time slot -> table -> confirm.
 * Availability always comes from the API; the server re-checks every rule when the booking is saved.
 */
export default function ReservationForm({ restaurant }) {
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const [date, setDate] = useState(todayIso());
  const [guests, setGuests] = useState(2);
  const [slotTime, setSlotTime] = useState('');
  const [tableId, setTableId] = useState(null);
  const [request, setRequest] = useState('');
  const [availability, setAvailability] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);

  const debouncedGuests = useDebounce(guests, 300);
  const dateError = useMemo(() => {
    if (!date) return 'Choose a date';
    if (date < todayIso()) return 'Past dates cannot be booked';
    if (date > addDaysIso(MAX_ADVANCE_DAYS)) return `Bookings open up to ${MAX_ADVANCE_DAYS} days ahead`;
    return '';
  }, [date]);
  const guestsError = guests < 1 || guests > MAX_GUESTS ? `Choose between 1 and ${MAX_GUESTS} guests` : '';

  // load availability whenever the date or guest count changes
  useEffect(() => {
    if (dateError || debouncedGuests < 1 || debouncedGuests > MAX_GUESTS) return undefined;
    let cancelled = false;
    setLoading(true);
    setLoadError('');
    restaurantService
      .availability(restaurant.id, date, debouncedGuests)
      .then((data) => {
        if (cancelled) return;
        setAvailability(data);
        // keep the chosen slot/table only while they are still free
        const stillFree = data.slots.find((s) => s.time === slotTime && s.availableCount > 0);
        if (!stillFree) {
          setSlotTime('');
          setTableId(null);
        } else if (!stillFree.tables.some((t) => t.id === tableId)) {
          setTableId(stillFree.tables[0].id);
        }
      })
      .catch((err) => !cancelled && setLoadError(errorMessage(err)))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [restaurant.id, date, debouncedGuests, dateError, refreshKey]);

  const selectedSlot = availability?.slots.find((s) => s.time === slotTime);
  const selectedTable = selectedSlot?.tables.find((t) => t.id === tableId);

  const chooseSlot = (slot) => {
    setSlotTime(slot.time);
    setTableId(slot.tables[0]?.id ?? null);
    setSubmitError('');
  };

  const goToLogin = () => navigate('/login', { state: { from: location.pathname } });

  const submit = async (e) => {
    e.preventDefault();
    if (!user) return goToLogin();
    if (!selectedSlot || !selectedTable) return setSubmitError('Choose a time slot and a table first.');
    setSubmitting(true);
    setSubmitError('');
    try {
      const booking = await reservationService.create({
        restaurantId: restaurant.id,
        tableId: selectedTable.id,
        date,
        time: selectedSlot.time,
        guests,
        specialRequest: request.trim() || null,
      });
      toast.success('Table requested. The restaurant will confirm shortly.');
      navigate(`/booking/${booking.id}`, { state: { justBooked: true } });
    } catch (err) {
      const message = errorMessage(err);
      setSubmitError(message);
      if (err.response?.status === 409) {
        toast.error('Someone just took that table. Pick another one.');
        setRefreshKey((k) => k + 1); // reload fresh availability
      }
    } finally {
      setSubmitting(false);
    }
  };

  const cannotBook = user && user.role !== 'CUSTOMER';

  return (
    <form className="reserve-card" onSubmit={submit} noValidate>
      <h3>Reserve a table</h3>

      <div className="form-grid">
        <Field id="res-date" label="Date" error={dateError}>
          <input id="res-date" type="date" className={`input ${dateError ? 'is-invalid' : ''}`} value={date}
            min={todayIso()} max={addDaysIso(MAX_ADVANCE_DAYS)} onChange={(e) => setDate(e.target.value)} />
        </Field>
        <Field id="res-guests" label="Guests" error={guestsError}>
          <div className="stepper">
            <button type="button" aria-label="Fewer guests" onClick={() => setGuests((g) => Math.max(1, g - 1))} disabled={guests <= 1}>−</button>
            <input id="res-guests" type="number" className="input" min={1} max={MAX_GUESTS} value={guests}
              onChange={(e) => setGuests(Number(e.target.value) || 0)} />
            <button type="button" aria-label="More guests" onClick={() => setGuests((g) => Math.min(MAX_GUESTS, g + 1))} disabled={guests >= MAX_GUESTS}>+</button>
          </div>
        </Field>
      </div>

      <div className="field">
        <span className="field-label" id="slot-label">Time</span>
        {loading && !availability && <Loader label="Checking tables..." />}
        {loadError && <div className="alert alert-error" role="alert">{loadError}</div>}
        {availability && !loadError && (
          <>
            {availability.message && <div className="alert alert-info" role="status">{availability.message}</div>}
            {availability.slots.length > 0 && (
              <div className={`slot-grid ${loading ? 'is-refreshing' : ''}`} role="radiogroup" aria-labelledby="slot-label">
                {availability.slots.map((slot) => {
                  const full = slot.availableCount === 0;
                  return (
                    <button
                      type="button"
                      key={slot.time}
                      role="radio"
                      aria-checked={slot.time === slotTime}
                      disabled={full}
                      className={`slot ${slot.time === slotTime ? 'is-active' : ''}`}
                      onClick={() => chooseSlot(slot)}
                    >
                      <strong>{formatTime(slot.time)}</strong>
                      <span>{full ? 'Fully booked' : `${slot.availableCount} ${slot.availableCount === 1 ? 'table' : 'tables'}`}</span>
                    </button>
                  );
                })}
              </div>
            )}
          </>
        )}
      </div>

      {selectedSlot && (
        <div className="field">
          <span className="field-label" id="table-label">Choose your table</span>
          <div className="table-options" role="radiogroup" aria-labelledby="table-label">
            {selectedSlot.tables.map((t) => (
              <label key={t.id} className={`table-option ${t.id === tableId ? 'is-active' : ''}`}>
                <input type="radio" name="table" value={t.id} checked={t.id === tableId} onChange={() => setTableId(t.id)} />
                <strong>{t.label}</strong>
                <span>Seats {t.capacity}</span>
              </label>
            ))}
          </div>
        </div>
      )}

      <Field id="res-note" label="Special request (optional)" hint={`${request.length}/300`}>
        <textarea id="res-note" className="input" rows={2} maxLength={300} value={request}
          onChange={(e) => setRequest(e.target.value)} placeholder="Allergies, celebrations, seating preference..." />
      </Field>

      {selectedSlot && selectedTable && (
        <p className="reserve-summary">
          Table {selectedTable.label} for {guests} {guests === 1 ? 'guest' : 'guests'} on {formatDate(date)},{' '}
          {formatTime(selectedSlot.time)} to {formatTime(selectedSlot.endTime)}.
        </p>
      )}

      {submitError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{submitError}</div>}

      {cannotBook ? (
        <div className="alert alert-info">Only customer accounts can book tables. Log in with a customer account to reserve.</div>
      ) : user ? (
        <button type="submit" className="btn btn-accent btn-block" disabled={submitting || !selectedTable}>
          {submitting && <span className="spinner" />} Confirm reservation
        </button>
      ) : (
        <button type="button" className="btn btn-primary btn-block" onClick={goToLogin}>
          Log in to reserve
        </button>
      )}
      <p className="small muted" style={{ margin: '0.8rem 0 0' }}>
        Each booking holds the table for {availability?.durationMinutes ?? restaurant.reservationDurationMinutes} minutes.
        The restaurant confirms your request.
      </p>
    </form>
  );
}
