import { useState } from 'react';
import Field from '../components/Field';
import { MailIcon, PhoneIcon, PinIcon } from '../components/Icons';
import { useToast } from '../context/ToastContext';
import { publicService } from '../services';
import { errorMessage, fieldErrors } from '../services/api';
import { EMAIL_RE } from '../utils/format';

export default function Contact() {
  const toast = useToast();
  const [values, setValues] = useState({ name: '', email: '', message: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const [sent, setSent] = useState(false);

  const set = (name) => (e) => {
    setValues((v) => ({ ...v, [name]: e.target.value }));
    setErrors((er) => ({ ...er, [name]: '' }));
  };

  const submit = async (e) => {
    e.preventDefault();
    const next = {};
    if (!values.name.trim()) next.name = 'Enter your name';
    if (!EMAIL_RE.test(values.email.trim())) next.email = 'Enter a valid email address';
    if (values.message.trim().length < 10) next.message = 'Write at least 10 characters';
    setErrors(next);
    if (Object.keys(next).length) return;

    setBusy(true);
    setFormError('');
    try {
      await publicService.contact({ name: values.name.trim(), email: values.email.trim(), message: values.message.trim() });
      setSent(true);
      toast.success('Message sent. We will get back to you by email.');
    } catch (err) {
      setErrors((c) => ({ ...c, ...fieldErrors(err) }));
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container section-tight">
      <h1 className="page-title">Contact us</h1>
      <div className="contact-grid">
        <section className="card card-pad">
          {sent ? (
            <div className="empty" style={{ padding: '2rem 0' }}>
              <h3>Thanks, your message is with us</h3>
              <p>We reply to questions about bookings, restaurant listings and your account within two working days.</p>
              <button type="button" className="btn btn-ghost" onClick={() => { setSent(false); setValues({ name: '', email: '', message: '' }); }}>Send another message</button>
            </div>
          ) : (
            <form onSubmit={submit} noValidate>
              {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}
              <Field id="c-name" label="Your name" error={errors.name}>
                <input id="c-name" className={`input ${errors.name ? 'is-invalid' : ''}`} value={values.name} onChange={set('name')} autoComplete="name" />
              </Field>
              <Field id="c-email" label="Email" error={errors.email}>
                <input id="c-email" type="email" className={`input ${errors.email ? 'is-invalid' : ''}`} value={values.email} onChange={set('email')} autoComplete="email" />
              </Field>
              <Field id="c-message" label="Message" error={errors.message} hint={`${values.message.length}/2000`}>
                <textarea id="c-message" rows={6} maxLength={2000} className={`input ${errors.message ? 'is-invalid' : ''}`} value={values.message} onChange={set('message')} />
              </Field>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                {busy && <span className="spinner" />} Send message
              </button>
            </form>
          )}
        </section>

        <section className="card card-pad">
          <h2 style={{ fontSize: '1.3rem' }}>Reach us directly</h2>
          <ul className="info-list">
            <li><PinIcon /><span>Chennai, Tamil Nadu, India</span></li>
            <li><MailIcon /><a href="mailto:hello@arusuvai.example">hello@arusuvai.example</a></li>
            <li><PhoneIcon /><a href="tel:+910000000000">+91 00000 00000</a></li>
          </ul>
          <p className="muted small" style={{ marginTop: '1rem' }}>
            For a change to an existing booking, contact the restaurant directly using the phone number on its page.
          </p>
        </section>
      </div>
    </div>
  );
}
