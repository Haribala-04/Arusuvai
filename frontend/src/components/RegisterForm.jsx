import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ROLE_HOME, useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { errorMessage, fieldErrors } from '../services/api';
import { EMAIL_RE, PASSWORD_RE, PHONE_RE } from '../utils/format';
import Field from './Field';

export default function RegisterForm() {
  const { register } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const [values, setValues] = useState({ fullName: '', email: '', phone: '', password: '', confirm: '', role: 'CUSTOMER' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (name) => (e) => {
    setValues((v) => ({ ...v, [name]: e.target.value }));
    setErrors((er) => ({ ...er, [name]: '' }));
  };

  const validate = () => {
    const next = {};
    if (!values.fullName.trim()) next.fullName = 'Enter your full name';
    if (!values.email.trim()) next.email = 'Enter your email address';
    else if (!EMAIL_RE.test(values.email.trim())) next.email = 'Enter a valid email address';
    if (values.phone.trim() && !PHONE_RE.test(values.phone.trim())) next.phone = 'Enter a valid phone number';
    if (!PASSWORD_RE.test(values.password)) next.password = 'Use 8 to 64 characters with at least one letter and one number';
    if (values.confirm !== values.password) next.confirm = 'Passwords do not match';
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!validate()) return;
    setBusy(true);
    try {
      const user = await register({
        fullName: values.fullName.trim(),
        email: values.email.trim(),
        phone: values.phone.trim() || null,
        password: values.password,
        role: values.role,
      });
      toast.success('Your account is ready.');
      const from = location.state?.from;
      navigate(user.role === 'CUSTOMER' && from ? from : ROLE_HOME[user.role] || '/', { replace: true });
    } catch (err) {
      setErrors((current) => ({ ...current, ...fieldErrors(err) }));
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <form onSubmit={submit} noValidate>
      {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}

      <fieldset className="role-choice">
        <legend className="field-label">I want to</legend>
        <label className={`role-option ${values.role === 'CUSTOMER' ? 'is-active' : ''}`}>
          <input type="radio" name="role" value="CUSTOMER" checked={values.role === 'CUSTOMER'} onChange={set('role')} />
          <strong>Book tables</strong>
          <span>Customer account</span>
        </label>
        <label className={`role-option ${values.role === 'OWNER' ? 'is-active' : ''}`}>
          <input type="radio" name="role" value="OWNER" checked={values.role === 'OWNER'} onChange={set('role')} />
          <strong>List my restaurant</strong>
          <span>Owner account</span>
        </label>
      </fieldset>

      <Field id="reg-name" label="Full name" error={errors.fullName}>
        <input id="reg-name" className={`input ${errors.fullName ? 'is-invalid' : ''}`} autoComplete="name" value={values.fullName} onChange={set('fullName')} />
      </Field>
      <div className="form-grid">
        <Field id="reg-email" label="Email" error={errors.email}>
          <input id="reg-email" type="email" autoComplete="email" className={`input ${errors.email ? 'is-invalid' : ''}`} value={values.email} onChange={set('email')} />
        </Field>
        <Field id="reg-phone" label="Phone (optional)" error={errors.phone}>
          <input id="reg-phone" type="tel" autoComplete="tel" className={`input ${errors.phone ? 'is-invalid' : ''}`} value={values.phone} onChange={set('phone')} />
        </Field>
        <Field id="reg-password" label="Password" error={errors.password} hint="At least 8 characters, with a letter and a number">
          <input id="reg-password" type="password" autoComplete="new-password" className={`input ${errors.password ? 'is-invalid' : ''}`} value={values.password} onChange={set('password')} />
        </Field>
        <Field id="reg-confirm" label="Confirm password" error={errors.confirm}>
          <input id="reg-confirm" type="password" autoComplete="new-password" className={`input ${errors.confirm ? 'is-invalid' : ''}`} value={values.confirm} onChange={set('confirm')} />
        </Field>
      </div>

      <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
        {busy && <span className="spinner" />} Create account
      </button>
      <p className="small muted" style={{ textAlign: 'center', marginTop: '1rem' }}>
        Already registered? <Link to="/login" state={location.state}>Log in</Link>
      </p>
    </form>
  );
}
