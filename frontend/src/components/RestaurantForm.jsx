import { useState } from 'react';
import { errorMessage, fieldErrors } from '../services/api';
import { EMAIL_RE, PHONE_RE, PRICE_LABELS } from '../utils/format';
import Field from './Field';

const blank = {
  name: '', cuisine: '', city: '', address: '', description: '', priceLevel: 2, phone: '', email: '',
  facilities: '', reservationDurationMinutes: 90, slotIntervalMinutes: 60, rating: '', ownerId: '',
};

/** Used by owners (their own restaurant) and by admins (any restaurant; also picks the owner and rating). */
export default function RestaurantForm({ initial, admin = false, owners = [], onSubmit, onCancel, submitLabel = 'Save restaurant' }) {
  const [values, setValues] = useState(() =>
    initial
      ? {
          ...blank,
          ...initial,
          description: initial.description || '',
          phone: initial.phone || '',
          email: initial.email || '',
          facilities: (initial.facilities || []).join(', '),
          rating: initial.rating ?? '',
        }
      : blank,
  );
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (name) => (e) => {
    setValues((v) => ({ ...v, [name]: e.target.value }));
    setErrors((er) => ({ ...er, [name]: '' }));
  };

  const validate = () => {
    const next = {};
    ['name', 'cuisine', 'city', 'address'].forEach((k) => {
      if (!String(values[k]).trim()) next[k] = 'This field is required';
    });
    if (values.phone.trim() && !PHONE_RE.test(values.phone.trim())) next.phone = 'Enter a valid phone number';
    if (values.email.trim() && !EMAIL_RE.test(values.email.trim())) next.email = 'Enter a valid email address';
    const duration = Number(values.reservationDurationMinutes);
    const interval = Number(values.slotIntervalMinutes);
    if (!(duration >= 30 && duration <= 240)) next.reservationDurationMinutes = 'Between 30 and 240 minutes';
    if (!(interval >= 15 && interval <= 240)) next.slotIntervalMinutes = 'Between 15 and 240 minutes';
    if (admin && values.rating !== '' && !(Number(values.rating) >= 0 && Number(values.rating) <= 5)) next.rating = 'Between 0 and 5';
    if (admin && !initial && !values.ownerId) next.ownerId = 'Select the owner account';
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!validate()) return;
    setBusy(true);
    try {
      await onSubmit({
        name: values.name.trim(),
        cuisine: values.cuisine.trim(),
        city: values.city.trim(),
        address: values.address.trim(),
        description: values.description.trim() || null,
        priceLevel: Number(values.priceLevel),
        phone: values.phone.trim() || null,
        email: values.email.trim() || null,
        facilities: values.facilities.split(',').map((f) => f.trim()).filter(Boolean),
        reservationDurationMinutes: Number(values.reservationDurationMinutes),
        slotIntervalMinutes: Number(values.slotIntervalMinutes),
        ...(admin && values.rating !== '' ? { rating: Number(values.rating) } : {}),
        ...(admin && !initial ? { ownerId: Number(values.ownerId) } : {}),
      });
    } catch (err) {
      setErrors((c) => ({ ...c, ...fieldErrors(err) }));
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const text = (id, label, extra = {}) => (
    <Field id={`rf-${id}`} label={label} error={errors[id]} hint={extra.hint} className={extra.span ? 'span-2' : ''}>
      <input id={`rf-${id}`} className={`input ${errors[id] ? 'is-invalid' : ''}`} value={values[id]} onChange={set(id)} type={extra.type || 'text'} {...extra.input} />
    </Field>
  );

  return (
    <form onSubmit={submit} noValidate>
      {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}
      <div className="form-grid">
        {admin && !initial && (
          <Field id="rf-ownerId" label="Owner account" error={errors.ownerId} className="span-2" hint={owners.length === 0 ? 'No owner without a restaurant. Create an owner account under Users first.' : undefined}>
            <select id="rf-ownerId" className={`input ${errors.ownerId ? 'is-invalid' : ''}`} value={values.ownerId} onChange={set('ownerId')}>
              <option value="">Select an owner</option>
              {owners.map((o) => <option key={o.id} value={o.id}>{o.fullName} ({o.email})</option>)}
            </select>
          </Field>
        )}
        {text('name', 'Restaurant name', { span: true })}
        {text('cuisine', 'Cuisine', { hint: 'Separate several with commas, e.g. South Indian, Biryani' })}
        <Field id="rf-priceLevel" label="Price range">
          <select id="rf-priceLevel" className="input" value={values.priceLevel} onChange={set('priceLevel')}>
            {[1, 2, 3, 4].map((l) => <option key={l} value={l}>{'₹'.repeat(l)} {PRICE_LABELS[l]}</option>)}
          </select>
        </Field>
        {text('city', 'Area and city', { hint: 'Used for location search, e.g. Adyar, Chennai' })}
        {text('phone', 'Phone', { type: 'tel' })}
        {text('address', 'Full address', { span: true })}
        {text('email', 'Contact email', { type: 'email' })}
        {text('facilities', 'Facilities', { hint: 'Comma separated, e.g. Parking, Wi-Fi, Air Conditioning' })}
        <Field id="rf-description" label="Description" error={errors.description} className="span-2">
          <textarea id="rf-description" rows={4} maxLength={2000} className="input" value={values.description} onChange={set('description')} />
        </Field>
        {text('reservationDurationMinutes', 'Booking length (minutes)', { type: 'number', hint: 'How long a table is held per booking', input: { min: 30, max: 240, step: 15 } })}
        {text('slotIntervalMinutes', 'Time between slots (minutes)', { type: 'number', hint: 'Start times are offered this far apart', input: { min: 15, max: 240, step: 15 } })}
        {admin && text('rating', 'Rating (0 to 5)', { type: 'number', input: { min: 0, max: 5, step: 0.1 } })}
      </div>
      <div className="form-actions">
        <button type="submit" className="btn btn-primary" disabled={busy}>{busy && <span className="spinner" />} {submitLabel}</button>
        {onCancel && <button type="button" className="btn btn-ghost" onClick={onCancel}>Cancel</button>}
      </div>
    </form>
  );
}
