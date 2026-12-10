import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import BookingCard from '../../components/BookingCard';
import Field from '../../components/Field';
import { ConfirmDialog } from '../../components/Modal';
import { EmptyState, ErrorState, Loader } from '../../components/States';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { authService, reservationService } from '../../services';
import { errorMessage, fieldErrors } from '../../services/api';
import { PASSWORD_RE, PHONE_RE, formatDate, formatDateTime, formatTime, isUpcoming } from '../../utils/format';

export default function CustomerDashboard() {
  const { user } = useAuth();
  const toast = useToast();
  const { data, loading, error, reload } = useFetch(() => reservationService.mine(), []);
  const [tab, setTab] = useState('upcoming');
  const [cancelTarget, setCancelTarget] = useState(null);

  const { upcoming, past } = useMemo(() => {
    const all = data || [];
    const up = all.filter(isUpcoming).sort((a, b) => (a.reservationDate + a.startTime).localeCompare(b.reservationDate + b.startTime));
    return { upcoming: up, past: all.filter((r) => !isUpcoming(r)) };
  }, [data]);

  const cancel = async () => {
    try {
      await reservationService.cancel(cancelTarget.id);
      toast.success('Booking cancelled. The table has been released.');
      setCancelTarget(null);
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
      setCancelTarget(null);
      reload();
    }
  };

  const list = tab === 'upcoming' ? upcoming : past;

  return (
    <div className="container section-tight">
      <header className="page-head">
        <h1 className="page-title">Hello, {user.fullName.split(' ')[0]}</h1>
        <p className="muted">Your reservations and account.</p>
      </header>

      <div className="tabs" role="tablist" aria-label="Dashboard sections" style={{ marginBottom: '1.5rem' }}>
        <button role="tab" aria-selected={tab === 'upcoming'} className={`tab ${tab === 'upcoming' ? 'is-active' : ''}`} onClick={() => setTab('upcoming')}>Upcoming<span className="count">{upcoming.length}</span></button>
        <button role="tab" aria-selected={tab === 'past'} className={`tab ${tab === 'past' ? 'is-active' : ''}`} onClick={() => setTab('past')}>Past<span className="count">{past.length}</span></button>
        <button role="tab" aria-selected={tab === 'profile'} className={`tab ${tab === 'profile' ? 'is-active' : ''}`} onClick={() => setTab('profile')}>Profile</button>
      </div>

      {tab !== 'profile' && (
        <>
          {loading && !data && <Loader label="Loading your bookings..." />}
          {error && <ErrorState message={error} onRetry={reload} />}
          {data && list.length === 0 && (
            <EmptyState
              title={tab === 'upcoming' ? 'No upcoming bookings' : 'No past bookings yet'}
              action={<Link to="/restaurants" className="btn btn-primary">Find a restaurant</Link>}
            >
              {tab === 'upcoming' ? 'Reserve a table and it will show up here.' : 'Completed, cancelled and declined bookings appear here.'}
            </EmptyState>
          )}
          {list.length > 0 && (
            <div className="booking-list">
              {list.map((r) => <BookingCard key={r.id} reservation={r} onCancel={setCancelTarget} />)}
            </div>
          )}
        </>
      )}

      {tab === 'profile' && <ProfilePanel />}

      {cancelTarget && (
        <ConfirmDialog
          title="Cancel this booking?"
          message={`Your table at ${cancelTarget.restaurantName} on ${formatDate(cancelTarget.reservationDate)} at ${formatTime(cancelTarget.startTime)} will be released for other diners.`}
          confirmLabel="Cancel booking"
          danger
          onConfirm={cancel}
          onCancel={() => setCancelTarget(null)}
        />
      )}
    </div>
  );
}

function ProfilePanel() {
  const { user, updateUser } = useAuth();
  const toast = useToast();
  const [profile, setProfile] = useState({ fullName: user.fullName, phone: user.phone || '' });
  const [profileErrors, setProfileErrors] = useState({});
  const [savingProfile, setSavingProfile] = useState(false);

  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirm: '' });
  const [pwErrors, setPwErrors] = useState({});
  const [savingPw, setSavingPw] = useState(false);

  const saveProfile = async (e) => {
    e.preventDefault();
    const next = {};
    if (!profile.fullName.trim()) next.fullName = 'Enter your full name';
    if (profile.phone.trim() && !PHONE_RE.test(profile.phone.trim())) next.phone = 'Enter a valid phone number';
    setProfileErrors(next);
    if (Object.keys(next).length) return;
    setSavingProfile(true);
    try {
      updateUser(await authService.updateProfile({ fullName: profile.fullName.trim(), phone: profile.phone.trim() || null }));
      toast.success('Profile updated.');
    } catch (err) {
      setProfileErrors({ ...fieldErrors(err), form: errorMessage(err) });
    } finally {
      setSavingProfile(false);
    }
  };

  const savePassword = async (e) => {
    e.preventDefault();
    const next = {};
    if (!pw.currentPassword) next.currentPassword = 'Enter your current password';
    if (!PASSWORD_RE.test(pw.newPassword)) next.newPassword = 'Use 8 to 64 characters with at least one letter and one number';
    if (pw.confirm !== pw.newPassword) next.confirm = 'Passwords do not match';
    setPwErrors(next);
    if (Object.keys(next).length) return;
    setSavingPw(true);
    try {
      await authService.changePassword({ currentPassword: pw.currentPassword, newPassword: pw.newPassword });
      toast.success('Password changed.');
      setPw({ currentPassword: '', newPassword: '', confirm: '' });
    } catch (err) {
      setPwErrors({ form: errorMessage(err) });
    } finally {
      setSavingPw(false);
    }
  };

  return (
    <div className="profile-grid">
      <form className="card card-pad" onSubmit={saveProfile} noValidate>
        <h2 style={{ fontSize: '1.3rem' }}>Your details</h2>
        {profileErrors.form && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{profileErrors.form}</div>}
        <Field id="p-name" label="Full name" error={profileErrors.fullName}>
          <input id="p-name" className="input" value={profile.fullName} onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} />
        </Field>
        <Field id="p-email" label="Email" hint="Your email is your login and cannot be changed here.">
          <input id="p-email" className="input" value={user.email} readOnly />
        </Field>
        <Field id="p-phone" label="Phone" error={profileErrors.phone}>
          <input id="p-phone" type="tel" className="input" value={profile.phone} onChange={(e) => setProfile({ ...profile, phone: e.target.value })} />
        </Field>
        <p className="small muted">Member since {formatDateTime(user.createdAt)}</p>
        <button className="btn btn-primary" disabled={savingProfile}>{savingProfile && <span className="spinner" />} Save changes</button>
      </form>

      <form className="card card-pad" onSubmit={savePassword} noValidate>
        <h2 style={{ fontSize: '1.3rem' }}>Change password</h2>
        {pwErrors.form && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{pwErrors.form}</div>}
        <Field id="pw-current" label="Current password" error={pwErrors.currentPassword}>
          <input id="pw-current" type="password" autoComplete="current-password" className="input" value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} />
        </Field>
        <Field id="pw-new" label="New password" error={pwErrors.newPassword}>
          <input id="pw-new" type="password" autoComplete="new-password" className="input" value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} />
        </Field>
        <Field id="pw-confirm" label="Confirm new password" error={pwErrors.confirm}>
          <input id="pw-confirm" type="password" autoComplete="new-password" className="input" value={pw.confirm} onChange={(e) => setPw({ ...pw, confirm: e.target.value })} />
        </Field>
        <button className="btn btn-primary" disabled={savingPw}>{savingPw && <span className="spinner" />} Update password</button>
      </form>
    </div>
  );
}
