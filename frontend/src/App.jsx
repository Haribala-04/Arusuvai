import { lazy, Suspense } from 'react';
import { Route, Routes } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute';
import { Loader } from './components/States';
import AdminLayout from './layouts/AdminLayout';
import CustomerLayout from './layouts/CustomerLayout';
import OwnerLayout from './layouts/OwnerLayout';
import About from './pages/About';
import Contact from './pages/Contact';
import Home from './pages/Home';
import Login from './pages/Login';
import NotFound from './pages/NotFound';
import Register from './pages/Register';
import RestaurantDetails from './pages/RestaurantDetails';
import Restaurants from './pages/Restaurants';
import BookingConfirmation from './pages/customer/BookingConfirmation';
import CustomerDashboard from './pages/customer/CustomerDashboard';

// owner and admin areas are only needed by a few users, so they load on demand
const OwnerDashboard = lazy(() => import('./pages/owner/OwnerDashboard'));
const OwnerRestaurant = lazy(() => import('./pages/owner/OwnerRestaurant'));
const OwnerMenu = lazy(() => import('./pages/owner/OwnerMenu'));
const OwnerTables = lazy(() => import('./pages/owner/OwnerTables'));
const OwnerReservations = lazy(() => import('./pages/owner/OwnerReservations'));
const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard'));
const AdminUsers = lazy(() => import('./pages/admin/AdminUsers'));
const AdminRestaurants = lazy(() => import('./pages/admin/AdminRestaurants'));
const AdminReservations = lazy(() => import('./pages/admin/AdminReservations'));
const AdminMessages = lazy(() => import('./pages/admin/AdminMessages'));

export default function App() {
  return (
    <Suspense fallback={<Loader />}>
      <Routes>
        <Route element={<CustomerLayout />}>
          <Route index element={<Home />} />
          <Route path="restaurants" element={<Restaurants />} />
          <Route path="restaurants/:id" element={<RestaurantDetails />} />
          <Route path="about" element={<About />} />
          <Route path="contact" element={<Contact />} />
          <Route path="login" element={<Login />} />
          <Route path="register" element={<Register />} />
          <Route path="dashboard" element={<ProtectedRoute roles={['CUSTOMER']}><CustomerDashboard /></ProtectedRoute>} />
          <Route path="booking/:id" element={<ProtectedRoute roles={['CUSTOMER']}><BookingConfirmation /></ProtectedRoute>} />
          <Route path="*" element={<NotFound />} />
        </Route>

        <Route path="owner" element={<ProtectedRoute roles={['OWNER']}><OwnerLayout /></ProtectedRoute>}>
          <Route index element={<OwnerDashboard />} />
          <Route path="restaurant" element={<OwnerRestaurant />} />
          <Route path="menu" element={<OwnerMenu />} />
          <Route path="tables" element={<OwnerTables />} />
          <Route path="reservations" element={<OwnerReservations />} />
        </Route>

        <Route path="admin" element={<ProtectedRoute roles={['ADMIN']}><AdminLayout /></ProtectedRoute>}>
          <Route index element={<AdminDashboard />} />
          <Route path="users" element={<AdminUsers />} />
          <Route path="restaurants" element={<AdminRestaurants />} />
          <Route path="reservations" element={<AdminReservations />} />
          <Route path="messages" element={<AdminMessages />} />
        </Route>
      </Routes>
    </Suspense>
  );
}
