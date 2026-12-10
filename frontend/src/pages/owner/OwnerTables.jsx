import { useState } from 'react';
import Field from '../../components/Field';
import Modal, { ConfirmDialog } from '../../components/Modal';
import { EmptyState, ErrorState, Loader } from '../../components/States';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { ownerService } from '../../services';
import { errorMessage, fieldErrors } from '../../services/api';

function TableForm({ table, onClose, onSaved }) {
  const [label, setLabel] = useState(table?.label || '');
  const [capacity, setCapacity] = useState(table?.capacity ?? 2);
  const [active, setActive] = useState(table ? table.active : true);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    const next = {};
    if (!label.trim()) next.label = 'Give the table a name';
    if (!(Number(capacity) >= 1 && Number(capacity) <= 50)) next.capacity = 'Between 1 and 50 seats';
    setErrors(next);
    if (Object.keys(next).length) return;
    setBusy(true);
    setFormError('');
    try {
      const payload = { label: label.trim(), capacity: Number(capacity), active };
      if (table) await ownerService.updateTable(table.id, payload);
      else await ownerService.createTable(payload);
      onSaved(table ? 'Table updated.' : 'Table added.');
    } catch (err) {
      setErrors(fieldErrors(err));
      setFormError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={table ? 'Edit table' : 'Add a table'} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}
        <div className="form-grid">
          <Field id="t-label" label="Table name" error={errors.label} hint="For example T1 or Window 2">
            <input id="t-label" className={`input ${errors.label ? 'is-invalid' : ''}`} value={label} maxLength={30} onChange={(e) => setLabel(e.target.value)} />
          </Field>
          <Field id="t-cap" label="Seats" error={errors.capacity}>
            <input id="t-cap" type="number" min={1} max={50} className={`input ${errors.capacity ? 'is-invalid' : ''}`} value={capacity} onChange={(e) => setCapacity(e.target.value)} />
          </Field>
          <label className="check span-2"><input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} /> Available for booking</label>
        </div>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>{busy && <span className="spinner" />} {table ? 'Save table' : 'Add table'}</button>
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  );
}

export default function OwnerTables() {
  const toast = useToast();
  const { data: tables, loading, error, reload } = useFetch(() => ownerService.tables(), []);
  const [editing, setEditing] = useState(null); // null | 'new' | table
  const [removing, setRemoving] = useState(null);

  if (loading && !tables) return <Loader label="Loading tables..." />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const saved = (msg) => { setEditing(null); toast.success(msg); reload(); };
  const remove = async () => {
    try {
      await ownerService.deleteTable(removing.id);
      toast.success('Table deleted.');
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
    setRemoving(null);
  };

  const seats = tables.filter((t) => t.active).reduce((s, t) => s + t.capacity, 0);

  return (
    <>
      <div className="row-between">
        <h1 className="dash-title">Tables</h1>
        <button className="btn btn-primary" onClick={() => setEditing('new')}>Add a table</button>
      </div>
      {tables.length === 0 ? (
        <div className="panel panel-body">
          <EmptyState title="No tables yet" action={<button className="btn btn-primary" onClick={() => setEditing('new')}>Add your first table</button>}>
            Diners can only book once you have at least one table.
          </EmptyState>
        </div>
      ) : (
        <section className="panel">
          <div className="panel-head"><h3>{tables.length} {tables.length === 1 ? 'table' : 'tables'}, {seats} bookable seats</h3></div>
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Name</th><th>Seats</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
              <tbody>
                {tables.map((t) => (
                  <tr key={t.id}>
                    <td data-label="Name"><strong>{t.label}</strong></td>
                    <td data-label="Seats">{t.capacity}</td>
                    <td data-label="Status"><span className={`badge ${t.active ? 'badge-on' : 'badge-off'}`}>{t.active ? 'Available' : 'Not bookable'}</span></td>
                    <td className="actions">
                      <button className="btn btn-ghost btn-sm" onClick={() => setEditing(t)}>Edit</button>
                      <button className="btn btn-danger btn-sm" onClick={() => setRemoving(t)}>Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}
      {editing && <TableForm table={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onSaved={saved} />}
      {removing && (
        <ConfirmDialog title={`Delete table ${removing.label}?`} danger confirmLabel="Delete table"
          message="A table with booking history can't be deleted. Mark it as not bookable instead." onConfirm={remove} onCancel={() => setRemoving(null)} />
      )}
    </>
  );
}
