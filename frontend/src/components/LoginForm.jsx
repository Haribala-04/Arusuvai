import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ROLE_HOME, useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { errorMessage } from '../services/api';
import { EMAIL_RE } from '../utils/format';
import Field from './Field';

export default function LoginForm() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const [values, setValues] = useState({ email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (name) => (e) => {
    setValues((v) => ({ ...v, [name]: e.target.value }));
    setErrors((er) => ({ ...er, [name]: '' }));
  };

  const validate = () => {
    const next = {};
    if (!values.email.trim()) next.email = 'Enter your email address';
    else if (!EMAIL_RE.test(values.email.trim())) next.email = 'Enter a valid email address';
    if (!values.password) next.password = 'Enter your password';
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!validate()) return;
    setBusy(true);
    try {
      const user = await login(values.email.trim(), values.password);
      toast.success(`Welcome back, ${user.fullName.split(' ')[0]}.`);
      const from = location.state?.from;
      // only send people back to a page their role can use
      navigate(user.role === 'CUSTOMER' && from ? from : ROLE_HOME[user.role] || '/', { replace: true });
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <form onSubmit={submit} noValidate>
      {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}
      <Field id="login-email" label="Email" error={errors.email}>
        <input id="login-email" type="email" autoComplete="email" className={`input ${errors.email ? 'is-invalid' : ''}`}
          value={values.email} onChange={set('email')} aria-invalid={!!errors.email} />
      </Field>
      <Field id="login-password" label="Password" error={errors.password}>
        <input id="login-password" type="password" autoComplete="current-password" className={`input ${errors.password ? 'is-invalid' : ''}`}
          value={values.password} onChange={set('password')} aria-invalid={!!errors.password} />
      </Field>
      <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
        {busy && <span className="spinner" />} Log in
      </button>
      <p className="small muted" style={{ textAlign: 'center', marginTop: '1rem' }}>
        New to Arusuvai? <Link to="/register" state={location.state}>Create an account</Link>
      </p>
    </form>
  );
}
