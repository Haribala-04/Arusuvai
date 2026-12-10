export const PRICE_LABELS = { 1: 'Budget', 2: 'Moderate', 3: 'Upscale', 4: 'Fine dining' };

export const priceSymbols = (level) => '₹'.repeat(Math.max(1, Math.min(4, level || 1)));

export const formatMoney = (value) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(Number(value || 0));

/** "19:00" -> "7:00 PM" */
export function formatTime(time) {
  if (!time) return '';
  const [h, m] = time.split(':').map(Number);
  const suffix = h >= 12 ? 'PM' : 'AM';
  return `${h % 12 === 0 ? 12 : h % 12}:${String(m).padStart(2, '0')} ${suffix}`;
}

/** "2030-06-10" -> "Mon, 10 Jun 2030" (parsed as a local date, never shifted by timezone) */
export function formatDate(iso, withYear = true) {
  if (!iso) return '';
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d).toLocaleDateString('en-IN', {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    ...(withYear ? { year: 'numeric' } : {}),
  });
}

export function formatDateTime(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit' });
}

/** Local calendar date as yyyy-mm-dd (toISOString would shift it to UTC). */
export function toIsoDate(date) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export const todayIso = () => toIsoDate(new Date());

export function addDaysIso(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return toIsoDate(d);
}

/** true when the booking has not ended yet and still holds a table */
export function isUpcoming(reservation) {
  if (!['PENDING', 'CONFIRMED'].includes(reservation.status)) return false;
  const [h, m] = reservation.endTime.split(':').map(Number);
  const [y, mo, d] = reservation.reservationDate.split('-').map(Number);
  return new Date(y, mo - 1, d, h, m) >= new Date();
}

export const STATUS_LABELS = {
  PENDING: 'Pending',
  CONFIRMED: 'Confirmed',
  REJECTED: 'Rejected',
  CANCELLED: 'Cancelled',
  COMPLETED: 'Completed',
};

export const DAY_LABELS = {
  MONDAY: 'Monday',
  TUESDAY: 'Tuesday',
  WEDNESDAY: 'Wednesday',
  THURSDAY: 'Thursday',
  FRIDAY: 'Friday',
  SATURDAY: 'Saturday',
  SUNDAY: 'Sunday',
};

export const DAY_ORDER = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export const todayName = () => DAY_ORDER[(new Date().getDay() + 6) % 7];

export const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d).{8,64}$/;
export const PHONE_RE = /^[0-9+\-\s]{7,20}$/;
