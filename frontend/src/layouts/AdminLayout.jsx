import DashboardLayout from './DashboardLayout';

const LINKS = [
  { to: '/admin', label: 'Overview', end: true },
  { to: '/admin/users', label: 'Users' },
  { to: '/admin/restaurants', label: 'Restaurants' },
  { to: '/admin/reservations', label: 'Reservations' },
  { to: '/admin/messages', label: 'Messages' },
];

export default function AdminLayout() {
  return <DashboardLayout title="Administration" links={LINKS} />;
}
