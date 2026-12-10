import { useRef, useState } from 'react';
import Field from '../../components/Field';
import Modal, { ConfirmDialog } from '../../components/Modal';
import SmartImage from '../../components/SmartImage';
import { EmptyState, ErrorState, Loader } from '../../components/States';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { ownerService } from '../../services';
import { errorMessage, fieldErrors } from '../../services/api';
import { formatMoney } from '../../utils/format';

function ItemForm({ item, categories, defaultCategoryId, onClose, onSaved }) {
  const toast = useToast();
  const fileInput = useRef(null);
  const [v, setV] = useState({
    categoryId: item?.categoryId ?? defaultCategoryId ?? categories[0]?.id ?? '',
    name: item?.name || '', description: item?.description || '', price: item?.price ?? '', imageUrl: item?.imageUrl || '',
    available: item ? item.available : true, popular: item ? item.popular : false,
  });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => { setV((x) => ({ ...x, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })); setErrors((er) => ({ ...er, [k]: '' })); };

  const upload = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) return toast.error('Choose a JPG, PNG or WEBP image.');
    if (file.size > 5 * 1024 * 1024) return toast.error('That image is larger than 5 MB.');
    setBusy(true);
    try {
      const { url } = await ownerService.upload(file);
      setV((x) => ({ ...x, imageUrl: url }));
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const submit = async (e) => {
    e.preventDefault();
    const next = {};
    if (!v.name.trim()) next.name = 'Item name is required';
    if (v.price === '' || Number(v.price) < 0) next.price = 'Enter a price of 0 or more';
    if (!v.categoryId) next.categoryId = 'Choose a category';
    if (v.imageUrl.trim() && !/^(https?:\/\/|\/uploads\/)/i.test(v.imageUrl.trim())) next.imageUrl = 'Use an http(s) link or upload a photo';
    setErrors(next);
    if (Object.keys(next).length) return;
    setBusy(true);
    setFormError('');
    try {
      const payload = { categoryId: Number(v.categoryId), name: v.name.trim(), description: v.description.trim() || null, imageUrl: v.imageUrl.trim() || null, price: Number(v.price), available: v.available, popular: v.popular };
      if (item) await ownerService.updateItem(item.id, payload); else await ownerService.createItem(payload);
      onSaved(item ? 'Dish updated.' : 'Dish added.');
    } catch (err) {
      setErrors(fieldErrors(err));
      setFormError(errorMessage(err));
    } finally { setBusy(false); }
  };

  return (
    <Modal title={item ? 'Edit dish' : 'Add a dish'} onClose={onClose} wide>
      <form onSubmit={submit} noValidate>
        {formError && <div className="alert alert-error" role="alert" style={{ marginBottom: '1rem' }}>{formError}</div>}
        <div className="form-grid">
          <Field id="i-name" label="Dish name" error={errors.name}><input id="i-name" className={`input ${errors.name ? 'is-invalid' : ''}`} value={v.name} maxLength={120} onChange={set('name')} /></Field>
          <Field id="i-cat" label="Category" error={errors.categoryId}>
            <select id="i-cat" className="input" value={v.categoryId} onChange={set('categoryId')}>{categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select>
          </Field>
          <Field id="i-price" label="Price (₹)" error={errors.price}><input id="i-price" type="number" min={0} step="0.01" className={`input ${errors.price ? 'is-invalid' : ''}`} value={v.price} onChange={set('price')} /></Field>
          <Field id="i-img" label="Photo" error={errors.imageUrl} hint="Paste a link or upload a file">
            <div className="row">
              <input id="i-img" className={`input ${errors.imageUrl ? 'is-invalid' : ''}`} style={{ flex: 1, minWidth: 0 }} value={v.imageUrl} onChange={set('imageUrl')} placeholder="https://..." />
              <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" className="sr-only" aria-label="Upload dish photo" onChange={upload} />
              <button type="button" className="btn btn-ghost btn-sm" disabled={busy} onClick={() => fileInput.current?.click()}>Upload</button>
            </div>
          </Field>
          <Field id="i-desc" label="Description" error={errors.description} className="span-2"><textarea id="i-desc" rows={3} maxLength={500} className="input" value={v.description} onChange={set('description')} /></Field>
          <label className="check"><input type="checkbox" checked={v.available} onChange={set('available')} /> Available today</label>
          <label className="check"><input type="checkbox" checked={v.popular} onChange={set('popular')} /> Show as a popular dish</label>
        </div>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>{busy && <span className="spinner" />} {item ? 'Save dish' : 'Add dish'}</button>
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  );
}

function CategoryForm({ category, onClose, onSaved }) {
  const [name, setName] = useState(category?.name || '');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const submit = async (e) => {
    e.preventDefault();
    if (!name.trim()) return setError('Category name is required');
    setBusy(true);
    try {
      if (category) await ownerService.renameCategory(category.id, name.trim()); else await ownerService.createCategory(name.trim());
      onSaved(category ? 'Category renamed.' : 'Category added.');
    } catch (err) { setError(errorMessage(err)); } finally { setBusy(false); }
  };
  return (
    <Modal title={category ? 'Rename category' : 'Add a category'} onClose={onClose}>
      <form onSubmit={submit} noValidate>
        <Field id="c-name" label="Category name" error={error} hint="For example Starters, Mains or Desserts">
          <input id="c-name" className={`input ${error ? 'is-invalid' : ''}`} value={name} maxLength={80} onChange={(e) => { setName(e.target.value); setError(''); }} />
        </Field>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>{busy && <span className="spinner" />} Save category</button>
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  );
}

export default function OwnerMenu() {
  const toast = useToast();
  const { data: categories, loading, error, reload } = useFetch(() => ownerService.menu(), []);
  const [itemModal, setItemModal] = useState(null); // { item?, categoryId? }
  const [catModal, setCatModal] = useState(null); // 'new' | category
  const [removing, setRemoving] = useState(null); // { type, target }

  if (loading && !categories) return <Loader label="Loading menu..." />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const saved = (msg) => { setItemModal(null); setCatModal(null); toast.success(msg); reload(); };
  const remove = async () => {
    try {
      if (removing.type === 'item') await ownerService.deleteItem(removing.target.id); else await ownerService.deleteCategory(removing.target.id);
      toast.success(removing.type === 'item' ? 'Dish deleted.' : 'Category deleted.');
      reload();
    } catch (err) { toast.error(errorMessage(err)); }
    setRemoving(null);
  };
  const toggle = async (item) => {
    try {
      await ownerService.updateItem(item.id, { categoryId: item.categoryId, name: item.name, description: item.description, imageUrl: item.imageUrl, price: item.price, available: !item.available, popular: item.popular });
      reload();
    } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <>
      <div className="row-between">
        <h1 className="dash-title">Menu</h1>
        <div className="row">
          <button className="btn btn-ghost" onClick={() => setCatModal('new')}>Add a category</button>
          <button className="btn btn-primary" disabled={categories.length === 0} onClick={() => setItemModal({})}>Add a dish</button>
        </div>
      </div>
      {categories.length === 0 ? (
        <div className="panel panel-body"><EmptyState title="Your menu is empty" action={<button className="btn btn-primary" onClick={() => setCatModal('new')}>Add your first category</button>}>Start with a category such as Starters, then add dishes to it.</EmptyState></div>
      ) : categories.map((c) => (
        <section className="panel" key={c.id} style={{ marginBottom: '1.2rem' }}>
          <div className="panel-head">
            <h3>{c.name} <span className="muted small">({c.items.length})</span></h3>
            <div className="row">
              <button className="btn btn-ghost btn-sm" onClick={() => setItemModal({ categoryId: c.id })}>Add dish</button>
              <button className="btn btn-ghost btn-sm" onClick={() => setCatModal(c)}>Rename</button>
              <button className="btn btn-danger btn-sm" onClick={() => setRemoving({ type: 'category', target: c })}>Delete</button>
            </div>
          </div>
          {c.items.length === 0 ? <div className="panel-body muted">No dishes in this category yet.</div> : (
            <ul className="owner-items">
              {c.items.map((it) => (
                <li key={it.id} className={it.available ? '' : 'is-unavailable'}>
                  <SmartImage src={it.imageUrl} alt="" />
                  <div className="owner-item-info">
                    <strong>{it.name}</strong> {it.popular && <span className="badge badge-on">Popular</span>}
                    <div className="muted small">{it.description || 'No description'}</div>
                  </div>
                  <div className="owner-item-price">{formatMoney(it.price)}</div>
                  <div className="row">
                    <button className="btn btn-ghost btn-sm" onClick={() => toggle(it)}>{it.available ? 'Mark sold out' : 'Mark available'}</button>
                    <button className="btn btn-ghost btn-sm" onClick={() => setItemModal({ item: it })}>Edit</button>
                    <button className="btn btn-danger btn-sm" onClick={() => setRemoving({ type: 'item', target: it })}>Delete</button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      ))}
      {itemModal && <ItemForm item={itemModal.item} categories={categories} defaultCategoryId={itemModal.categoryId} onClose={() => setItemModal(null)} onSaved={saved} />}
      {catModal && <CategoryForm category={catModal === 'new' ? null : catModal} onClose={() => setCatModal(null)} onSaved={saved} />}
      {removing && (
        <ConfirmDialog title={removing.type === 'item' ? `Delete ${removing.target.name}?` : `Delete ${removing.target.name}?`} danger confirmLabel="Delete"
          message={removing.type === 'item' ? 'This dish will be removed from your menu.' : 'A category can only be deleted once it has no dishes.'}
          onConfirm={remove} onCancel={() => setRemoving(null)} />
      )}
    </>
  );
}
