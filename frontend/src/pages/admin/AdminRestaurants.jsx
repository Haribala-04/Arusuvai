import { useState } from 'react';
import { ConfirmDialog } from '../../components/Modal';
import Modal from '../../components/Modal';
import Pagination from '../../components/Pagination';
import RestaurantForm from '../../components/RestaurantForm';
import { EmptyState, ErrorState, Loader } from '../../components/States';
import { useToast } from '../../context/ToastContext';
import useDebounce from '../../hooks/useDebounce';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { errorMessage } from '../../services/api';

export default function AdminRestaurants() {
  const toast = useToast();
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const dq = useDebounce(q, 350);
  const [modal, setModal] = useState(null); // { mode: 'new' } | { mode: 'edit', restaurant, } | loading
  const [removing, setRemoving] = useState(null);
  const { data, loading, error, reload } = useFetch(() => adminService.restaurants({ q: dq || undefined, page, size: 10 }), [dq, page]);

  const openNew = async () => {
    try {
      const owners = await adminService.availableOwners();
      setModal({ mode: 'new', owners });
    } catch (err) { toast.error(errorMessage(err)); }
  };
  const openEdit = async (row) => {
    try {
      setModal({ mode: 'edit', restaurant: await adminService.restaurant(row.id) });
    } catch (err) { toast.error(errorMessage(err)); }
  };
  const toggle = async (row) => {
    try {
      await adminService.setRestaurantActive(row.id, !row.active);
      toast.success(`${row.name} is now ${row.active ? 'hidden from' : 'live for'} diners.`);
      reload();
    } catch (err) { toast.error(errorMessage(err)); }
  };
  const remove = async () => {
    try {
      await adminService.deleteRestaurant(removing.id);
      toast.success('Restaurant deleted.');
      reload();
    } catch (err) { toast.error(errorMessage(err)); }
    setRemoving(null);
  };

  const save = async (payload) => {
    if (modal.mode === 'new') await adminService.createRestaurant(payload);
    else await adminService.updateRestaurant(modal.restaurant.id, payload);
    toast.success(modal.mode === 'new' ? 'Restaurant added.' : 'Restaurant updated.');
    setModal(null);
    reload();
  };

  return (
    <>
      <div className="row-between">
        <h1 className="dash-title">Restaurants</h1>
        <button className="btn btn-primary" onClick={openNew}>Add a restaurant</button>
      </div>
      <div className="toolbar">
        <label className="sr-only" htmlFor="r-search">Search restaurants</label>
        <input id="r-search" type="search" className="input" placeholder="Search by name, city or owner" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
      </div>
      {loading && !data ? <Loader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.content.length === 0 ? (
        <div className="panel panel-body"><EmptyState title="No restaurants found">Add one, or change your search.</EmptyState></div>
      ) : (
        <section className={`panel ${loading ? 'is-refreshing' : ''}`}>
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Restaurant</th><th>Owner</th><th>Tables</th><th>Bookings</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
              <tbody>
                {data.content.map((r) => (
                  <tr key={r.id}>
                    <td data-label="Restaurant"><strong>{r.name}</strong><br /><span className="muted small">{r.city}, {r.cuisine}</span></td>
                    <td data-label="Owner">{r.ownerName}<br /><span className="muted small">{r.ownerEmail}</span></td>
                    <td data-label="Tables">{r.tableCount}</td>
                    <td data-label="Bookings">{r.reservationCount}</td>
                    <td data-label="Status"><span className={`badge ${r.active ? 'badge-on' : 'badge-PENDING'}`}>{r.active ? 'Live' : 'Hidden'}</span></td>
                    <td className="actions">
                      <button className="btn btn-ghost btn-sm" onClick={() => toggle(r)}>{r.active ? 'Deactivate' : 'Activate'}</button>
                      <button className="btn btn-ghost btn-sm" onClick={() => openEdit(r)}>Edit</button>
                      <button className="btn btn-danger btn-sm" onClick={() => setRemoving(r)}>Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </section>
      )}
      {modal && (
        <Modal title={modal.mode === 'new' ? 'Add a restaurant' : `Edit ${modal.restaurant.name}`} onClose={() => setModal(null)} wide>
          <RestaurantForm admin owners={modal.owners} initial={modal.restaurant} onSubmit={save} onCancel={() => setModal(null)} submitLabel={modal.mode === 'new' ? 'Add restaurant' : 'Save restaurant'} />
        </Modal>
      )}
      {removing && (
        <ConfirmDialog title={`Delete ${removing.name}?`} danger confirmLabel="Delete restaurant"
          message="This removes the restaurant with its menu, tables and photos. Restaurants with reservations can't be deleted; deactivate them instead."
          onConfirm={remove} onCancel={() => setRemoving(null)} />
      )}
    </>
  );
}
