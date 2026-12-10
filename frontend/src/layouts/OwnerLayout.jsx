import DashboardLayout from './DashboardLayout';

const LINKS = [
  { to: '/owner', label: 'Overview', end: true },
  { to: '/owner/restaurant', label: 'My restaurant' },
  { to: '/owner/menu', label: 'Menu' },
  { to: '/owner/tables', label: 'Tables' },
  { to: '/owner/reservations', label: 'Reservations' },
];

export default function OwnerLayout() {
  return <DashboardLayout title="Restaurant owner" links={LINKS} />;
}
