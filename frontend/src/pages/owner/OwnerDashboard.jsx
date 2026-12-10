import { Link } from 'react-router-dom';
import { BarChart, StatCard, StatusDonut, dayLabel } from '../../components/Charts';
import { ErrorState, Loader } from '../../components/States';
import useFetch from '../../hooks/useFetch';
import { ownerService } from '../../services';

export default function OwnerDashboard() {
  const { data: d, loading, error, reload } = useFetch(() => ownerService.dashboard(), []);

  if (loading && !d) return <Loader label="Loading your dashboard..." />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  if (!d.hasRestaurant) {
    return (
      <>
        <h1 className="dash-title">Welcome to Arusuvai</h1>
        <div className="panel panel-body empty">
          <h3>Add your restaurant to get started</h3>
          <p>Enter your restaurant's details, then add your menu and tables. An administrator reviews new restaurants before they appear to diners.</p>
          <Link to="/owner/restaurant" className="btn btn-primary">Add my restaurant</Link>
        </div>
      </>
    );
  }

  const r = d.restaurant;
  return (
    <>
      <div className="row-between">
        <h1 className="dash-title">{r.name}</h1>
        <span className={`badge ${r.active ? 'badge-on' : 'badge-PENDING'}`}>{r.active ? 'Live on Arusuvai' : 'Waiting for approval'}</span>
      </div>

      {!r.active && (
        <div className="alert alert-warn" style={{ marginBottom: '1.2rem' }}>
          An administrator needs to approve your restaurant before diners can find it. You can keep setting up your menu and tables in the meantime.
        </div>
      )}

      <div className="stat-grid">
        <StatCard label="Total reservations" value={d.totalReservations} />
        <StatCard label="Pending requests" value={d.pendingReservations} tone={d.pendingReservations > 0 ? 'warn' : undefined} hint={d.pendingReservations > 0 ? 'Needs your reply' : undefined} />
        <StatCard label="Confirmed" value={d.confirmedReservations} tone="good" />
        <StatCard label="Tables" value={d.totalTables} />
        <StatCard label="Today" value={d.todayReservations} />
        <StatCard label="Upcoming" value={d.upcomingReservations} />
      </div>

      {d.pendingReservations > 0 && (
        <div className="alert alert-info" style={{ margin: '1.2rem 0' }}>
          You have {d.pendingReservations} pending {d.pendingReservations === 1 ? 'request' : 'requests'}. <Link to="/owner/reservations">Review them now</Link>
        </div>
      )}
      {d.totalTables === 0 && (
        <div className="alert alert-warn" style={{ margin: '1.2rem 0' }}>
          You have no tables yet, so diners can't book. <Link to="/owner/tables">Add your tables</Link>
        </div>
      )}

      <div className="dash-two">
        <section className="panel">
          <div className="panel-head"><h3>Reservations by date, last 7 days</h3></div>
          <div className="panel-body"><BarChart data={d.last7Days.map((x) => ({ label: x.date, value: x.count }))} labelFormatter={dayLabel} /></div>
        </section>
        <section className="panel">
          <div className="panel-head"><h3>Reservation status</h3></div>
          <div className="panel-body"><StatusDonut data={d.byStatus.map((s) => ({ status: s.status, count: s.count }))} /></div>
        </section>
      </div>

      <section className="panel" style={{ marginTop: '1.2rem' }}>
        <div className="panel-head">
          <h3>Restaurant information</h3>
          <Link to="/owner/restaurant" className="btn btn-ghost btn-sm">Edit details</Link>
        </div>
        <div className="panel-body">
          <dl className="detail-list">
            <div><dt>Address</dt><dd>{r.address}</dd></div>
            <div><dt>Cuisine</dt><dd>{r.cuisine}</dd></div>
            <div><dt>Today</dt><dd>{r.todayHours}</dd></div>
            <div><dt>Bookings</dt><dd>{r.reservationDurationMinutes}-minute tables, slots every {r.slotIntervalMinutes} minutes</dd></div>
            <div><dt>Contact</dt><dd>{[r.phone, r.email].filter(Boolean).join(', ') || 'Not set'}</dd></div>
          </dl>
        </div>
      </section>
    </>
  );
}
