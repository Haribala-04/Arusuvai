import { useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import RestaurantForm from '../../components/RestaurantForm';
import SmartImage from '../../components/SmartImage';
import { ConfirmDialog } from '../../components/Modal';
import { ErrorState, Loader } from '../../components/States';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { ownerService, restaurantService } from '../../services';
import { errorMessage } from '../../services/api';
import { DAY_LABELS, DAY_ORDER } from '../../utils/format';

export default function OwnerRestaurant() {
  const toast = useToast();
  const { data, loading, error, reload } = useFetch(() => ownerService.dashboard(), []);

  if (loading && !data) return <Loader label="Loading..." />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const restaurant = data.restaurant;

  const create = async (payload) => {
    await restaurantService.create(payload);
    toast.success('Restaurant added. It will go live once an administrator approves it.');
    reload();
  };
  const update = async (payload) => {
    await restaurantService.update(restaurant.id, payload);
    toast.success('Restaurant details saved.');
    reload();
  };

  if (!data.hasRestaurant) {
    return (
      <>
        <h1 className="dash-title">Add your restaurant</h1>
        <section className="panel panel-body"><RestaurantForm onSubmit={create} submitLabel="Add restaurant" /></section>
      </>
    );
  }

  return (
    <>
      <h1 className="dash-title">My restaurant</h1>
      <section className="panel" style={{ marginBottom: '1.2rem' }}>
        <div className="panel-head"><h3>Details</h3></div>
        <div className="panel-body"><RestaurantForm key={restaurant.id} initial={restaurant} onSubmit={update} /></div>
      </section>
      <HoursEditor key={`h${restaurant.id}`} hours={restaurant.openingHours} onSaved={reload} />
      <ImagesManager images={restaurant.images} onChanged={reload} />
      <p className="muted small">Menu and tables are managed on the <Link to="/owner/menu">Menu</Link> and <Link to="/owner/tables">Tables</Link> pages.</p>
    </>
  );
}

function HoursEditor({ hours, onSaved }) {
  const toast = useToast();
  const [rows, setRows] = useState(() =>
    DAY_ORDER.map((day) => {
      const h = hours.find((x) => x.dayOfWeek === day);
      return { dayOfWeek: day, closed: h ? h.closed : false, openTime: h?.openTime || '11:00', closeTime: h?.closeTime || '22:00' };
    }),
  );
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const change = (day, patch) => setRows((rs) => rs.map((r) => (r.dayOfWeek === day ? { ...r, ...patch } : r)));
  const copyMondayToAll = () => setRows((rs) => rs.map((r) => ({ ...r, closed: rs[0].closed, openTime: rs[0].openTime, closeTime: rs[0].closeTime })));

  const save = async () => {
    const bad = rows.find((r) => !r.closed && (!r.openTime || !r.closeTime || r.closeTime <= r.openTime));
    if (bad) return setError(`Closing time must be after opening time on ${DAY_LABELS[bad.dayOfWeek]}.`);
    setError('');
    setBusy(true);
    try {
      await ownerService.saveHours(rows.map((r) => ({ dayOfWeek: r.dayOfWeek, closed: r.closed, openTime: r.closed ? null : r.openTime, closeTime: r.closed ? null : r.closeTime })));
      toast.success('Opening hours saved.');
      onSaved();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="panel" style={{ marginBottom: '1.2rem' }}>
      <div className="panel-head">
        <h3>Opening hours</h3>
        <button type="button" className="btn btn-ghost btn-sm" onClick={copyMondayToAll}>Copy Monday to all days</button>
      </div>
      <div className="panel-body">
        {error && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{error}</div>}
        <div className="hours-editor">
          {rows.map((r) => (
            <div key={r.dayOfWeek} className="hours-row">
              <strong>{DAY_LABELS[r.dayOfWeek]}</strong>
              <label className="check"><input type="checkbox" checked={r.closed} onChange={(e) => change(r.dayOfWeek, { closed: e.target.checked })} /> Closed</label>
              <label className="sr-only" htmlFor={`o-${r.dayOfWeek}`}>{DAY_LABELS[r.dayOfWeek]} opens</label>
              <input id={`o-${r.dayOfWeek}`} type="time" className="input" disabled={r.closed} value={r.closed ? '' : r.openTime} onChange={(e) => change(r.dayOfWeek, { openTime: e.target.value })} />
              <span aria-hidden="true">to</span>
              <label className="sr-only" htmlFor={`c-${r.dayOfWeek}`}>{DAY_LABELS[r.dayOfWeek]} closes</label>
              <input id={`c-${r.dayOfWeek}`} type="time" className="input" disabled={r.closed} value={r.closed ? '' : r.closeTime} onChange={(e) => change(r.dayOfWeek, { closeTime: e.target.value })} />
            </div>
          ))}
        </div>
        <div className="form-actions"><button type="button" className="btn btn-primary" disabled={busy} onClick={save}>{busy && <span className="spinner" />} Save opening hours</button></div>
      </div>
    </section>
  );
}

function ImagesManager({ images, onChanged }) {
  const toast = useToast();
  const fileInput = useRef(null);
  const [busy, setBusy] = useState(false);
  const [url, setUrl] = useState('');
  const [removing, setRemoving] = useState(null);

  const run = async (fn, success) => {
    setBusy(true);
    try {
      await fn();
      if (success) toast.success(success);
      onChanged();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const upload = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) return toast.error('Choose a JPG, PNG or WEBP image.');
    if (file.size > 5 * 1024 * 1024) return toast.error('That image is larger than 5 MB.');
    run(async () => {
      const { url: uploaded } = await ownerService.upload(file);
      await ownerService.addImage(uploaded, images.length === 0);
    }, 'Photo added.');
  };

  const addUrl = (e) => {
    e.preventDefault();
    if (!/^https?:\/\//i.test(url.trim())) return toast.error('Enter a link that starts with http:// or https://');
    run(async () => {
      await ownerService.addImage(url.trim(), images.length === 0);
      setUrl('');
    }, 'Photo added.');
  };

  return (
    <section className="panel" style={{ marginBottom: '1.2rem' }}>
      <div className="panel-head">
        <h3>Photos</h3>
        <div>
          <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" className="sr-only" id="photo-file" onChange={upload} />
          <button type="button" className="btn btn-primary btn-sm" disabled={busy} onClick={() => fileInput.current?.click()}>{busy && <span className="spinner" />} Upload photo</button>
        </div>
      </div>
      <div className="panel-body">
        {images.length === 0 ? (
          <p className="muted">No photos yet. Restaurants with photos get noticed first.</p>
        ) : (
          <ul className="photo-grid">
            {images.map((img) => (
              <li key={img.id} className="photo-item">
                <SmartImage src={img.url} alt="Restaurant photo" />
                <div className="photo-actions">
                  {img.primary ? <span className="badge badge-on">Main photo</span> : (
                    <button type="button" className="btn btn-ghost btn-sm" disabled={busy} onClick={() => run(() => ownerService.makePrimary(img.id), 'Main photo updated.')}>Make main</button>
                  )}
                  <button type="button" className="btn btn-danger btn-sm" disabled={busy} onClick={() => setRemoving(img)}>Remove</button>
                </div>
              </li>
            ))}
          </ul>
        )}
        <form className="row" style={{ marginTop: '1.2rem' }} onSubmit={addUrl}>
          <label className="sr-only" htmlFor="photo-url">Image link</label>
          <input id="photo-url" className="input" style={{ flex: 1, minWidth: 220 }} placeholder="Or paste an image link (https://...)" value={url} onChange={(e) => setUrl(e.target.value)} />
          <button className="btn btn-ghost" disabled={busy || !url.trim()}>Add link</button>
        </form>
      </div>
      {removing && (
        <ConfirmDialog title="Remove this photo?" message="The photo will no longer appear on your restaurant page." confirmLabel="Remove photo" danger
          onConfirm={async () => { await run(() => ownerService.deleteImage(removing.id), 'Photo removed.'); setRemoving(null); }}
          onCancel={() => setRemoving(null)} />
      )}
    </section>
  );
}
