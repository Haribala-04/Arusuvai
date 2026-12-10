import { useState } from 'react';
import Field from '../../components/Field';
import Modal from '../../components/Modal';
import Pagination from '../../components/Pagination';
import { EmptyState, ErrorState, Loader } from '../../components/States';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useDebounce from '../../hooks/useDebounce';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { errorMessage, fieldErrors } from '../../services/api';
import { formatDate, EMAIL_RE, PASSWORD_RE, PHONE_RE } from '../../utils/format';

const ROLES = [['', 'All'], ['CUSTOMER', 'Customers'], ['OWNER', 'Owners'], ['ADMIN', 'Admins']];

function CreateUser({ onClose, onSaved }) {
  const [v, setV] = useState({ fullName: '', email: '', phone: '', password: '', role: 'OWNER' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => { setV((x) => ({ ...x, [k]: e.target.value })); setErrors((er) => ({ ...er, [k]: '' })); };

  const submit = async (e) => {
    e.preventDefault();
    const next = {};
    if (!v.fullName.trim()) next.fullName = 'Full name is required';
    if (!EMAIL_RE.test(v.email.trim())) next.email = 'Enter a valid email address';
    if (v.phone.trim() && !PHONE_RE.test(v.phone.trim())) next.phone = 'Enter a valid phone number';
    if (!PASSWORD_RE.test(v.password)) next.password = 'Use 8 to 64 characters with at least one letter and one number';
    setErrors(next);
    if (Object.keys(next).length) return;
    setBusy(true);
    setFormError('');
    try {
      await adminService.createUser({ ...v, fullName: v.fullName.trim(), email: v.email.trim(), phone: v.phone.trim() || null });
      onSaved('Account created.');
    } catch (err) {
      setErrors(fieldErrors(err));
      setFormError(errorMessage(err));
    } finally { setBusy(false); }
  };

  return (
    <Modal title="Create an account" onClose={onClose}>
      <form onSubmit={submit} noValidate>
        {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}
        <div className="form-grid">
          <Field id="u-name" label="Full name" error={errors.fullName} className="span-2"><input id="u-name" className={`input ${errors.fullName ? 'is-invalid' : ''}`} value={v.fullName} onChange={set('fullName')} /></Field>
          <Field id="u-email" label="Email" error={errors.email}><input id="u-email" type="email" className={`input ${errors.email ? 'is-invalid' : ''}`} value={v.email} onChange={set('email')} /></Field>
          <Field id="u-phone" label="Phone (optional)" error={errors.phone}><input id="u-phone" type="tel" className={`input ${errors.phone ? 'is-invalid' : ''}`} value={v.phone} onChange={set('phone')} /></Field>
          <Field id="u-pass" label="Temporary password" error={errors.password}><input id="u-pass" type="password" autoComplete="new-password" className={`input ${errors.password ? 'is-invalid' : ''}`} value={v.password} onChange={set('password')} /></Field>
          <Field id="u-role" label="Role" error={errors.role}>
            <select id="u-role" className="input" value={v.role} onChange={set('role')}><option value="OWNER">Restaurant owner</option><option value="CUSTOMER">Customer</option><option value="ADMIN">Admin</option></select>
          </Field>
        </div>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>{busy && <span className="spinner" />} Create account</button>
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  );
}

export default function AdminUsers() {
  const toast = useToast();
  const { user: me } = useAuth();
  const [role, setRole] = useState('');
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const dq = useDebounce(q, 350);
  const { data, loading, error, reload } = useFetch(() => adminService.users({ role: role || undefined, q: dq || undefined, page, size: 10 }), [role, dq, page]);

  const toggle = async (u) => {
    try {
      await adminService.setUserActive(u.id, !u.active);
      toast.success(`${u.fullName} ${u.active ? 'deactivated' : 'activated'}.`);
      reload();
    } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <>
      <div className="row-between">
        <h1 className="dash-title">Users</h1>
        <button className="btn btn-primary" onClick={() => setCreating(true)}>Create an account</button>
      </div>
      <div className="toolbar">
        <div className="tabs" role="tablist">
          {ROLES.map(([value, label]) => (
            <button key={label} role="tab" aria-selected={role === value} className={`tab ${role === value ? 'is-active' : ''}`} onClick={() => { setRole(value); setPage(0); }}>{label}</button>
          ))}
        </div>
        <label className="sr-only" htmlFor="user-search">Search users</label>
        <input id="user-search" type="search" className="input" placeholder="Search by name or email" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
      </div>
      {loading && !data ? <Loader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.content.length === 0 ? (
        <div className="panel panel-body"><EmptyState title="No users found">Try a different search or role.</EmptyState></div>
      ) : (
        <section className={`panel ${loading ? 'is-refreshing' : ''}`}>
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Joined</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
              <tbody>
                {data.content.map((u) => (
                  <tr key={u.id}>
                    <td data-label="Name"><strong>{u.fullName}</strong><br /><span className="muted small">{u.phone || 'No phone'}</span></td>
                    <td data-label="Email">{u.email}</td>
                    <td data-label="Role"><span className="badge badge-off">{u.role.toLowerCase()}</span></td>
                    <td data-label="Joined">{formatDate(u.createdAt)}</td>
                    <td data-label="Status"><span className={`badge ${u.active ? 'badge-on' : 'badge-REJECTED'}`}>{u.active ? 'Active' : 'Deactivated'}</span></td>
                    <td className="actions">
                      {u.id !== me.id && <button className={`btn btn-sm ${u.active ? 'btn-danger' : 'btn-primary'}`} onClick={() => toggle(u)}>{u.active ? 'Deactivate' : 'Activate'}</button>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </section>
      )}
      {creating && <CreateUser onClose={() => setCreating(false)} onSaved={(m) => { setCreating(false); toast.success(m); reload(); }} />}
    </>
  );
}
