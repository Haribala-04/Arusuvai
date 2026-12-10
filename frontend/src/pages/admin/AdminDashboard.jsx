import { Link } from 'react-router-dom';
import { BarChart, StatCard, StatusDonut, dayLabel } from '../../components/Charts';
import { ErrorState, Loader, StatusBadge } from '../../components/States';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { formatDate, formatDateTime, formatTime } from '../../utils/format';

export default function AdminDashboard() {
  const { data: d, loading, error, reload } = useFetch(() => adminService.dashboard(), []);
  if (loading && !d) return <Loader label="Loading platform statistics..." />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  return (
    <>
      <h1 className="dash-title">Platform overview</h1>
      <div className="stat-grid">
        <StatCard label="Customers" value={d.totalCustomers} />
        <StatCard label="Restaurant owners" value={d.totalOwners} />
        <StatCard label="Restaurants" value={d.totalRestaurants} hint={`${d.activeRestaurants} live`} />
        <StatCard label="Reservations" value={d.totalReservations} />
        <StatCard label="Pending" value={d.pendingReservations} tone={d.pendingReservations > 0 ? 'warn' : undefined} />
      </div>

      <div className="dash-two" style={{ marginTop: '1.2rem' }}>
        <section className="panel">
          <div className="panel-head"><h3>Reservations, last 7 days</h3></div>
          <div className="panel-body"><BarChart data={d.reservationsLast7Days.map((x) => ({ label: x.date, value: x.count }))} labelFormatter={dayLabel} /></div>
        </section>
        <section className="panel">
          <div className="panel-head"><h3>New sign-ups, last 7 days</h3></div>
          <div className="panel-body"><BarChart data={d.registrationsLast7Days.map((x) => ({ label: x.date, value: x.count }))} labelFormatter={dayLabel} unit="sign-ups" color="var(--terracotta)" /></div>
        </section>
      </div>

      <div className="dash-two" style={{ marginTop: '1.2rem' }}>
        <section className="panel">
          <div className="panel-head"><h3>Reservation status</h3></div>
          <div className="panel-body"><StatusDonut data={d.byStatus.map((s) => ({ status: s.status, count: s.count }))} /></div>
        </section>
        <section className="panel">
          <div className="panel-head"><h3>Recent registrations</h3><Link to="/admin/users" className="btn btn-ghost btn-sm">All users</Link></div>
          {d.recentUsers.length === 0 ? <div className="panel-body muted">No users yet.</div> : (
            <ul className="mini-list">
              {d.recentUsers.map((u) => (
                <li key={u.id}><div><strong>{u.fullName}</strong><div className="muted small">{u.email}</div></div><div className="right"><span className="badge badge-off">{u.role.toLowerCase()}</span><div className="muted small">{formatDateTime(u.createdAt)}</div></div></li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <section className="panel" style={{ marginTop: '1.2rem' }}>
        <div className="panel-head"><h3>Recent reservations</h3><Link to="/admin/reservations" className="btn btn-ghost btn-sm">All reservations</Link></div>
        {d.recentReservations.length === 0 ? <div className="panel-body muted">No reservations yet.</div> : (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>#</th><th>Guest</th><th>Restaurant</th><th>When</th><th>Status</th></tr></thead>
              <tbody>
                {d.recentReservations.map((r) => (
                  <tr key={r.id}>
                    <td data-label="#">{r.id}</td><td data-label="Guest">{r.customerName}</td><td data-label="Restaurant">{r.restaurantName}</td>
                    <td data-label="When">{formatDate(r.reservationDate)}, {formatTime(r.startTime)}</td><td data-label="Status"><StatusBadge status={r.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  );
}
