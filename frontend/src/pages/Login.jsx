import { Navigate } from 'react-router-dom';
import LoginForm from '../components/LoginForm';
import { ROLE_HOME, useAuth } from '../context/AuthContext';

export default function Login() {
  const { user, expired } = useAuth();
  if (user) return <Navigate to={ROLE_HOME[user.role] || '/'} replace />;

  return (
    <div className="container auth-wrap">
      <div className="card card-pad auth-card">
        <h1 className="auth-title">Welcome back</h1>
        <p className="muted">Log in to manage your bookings.</p>
        {expired && <div className="alert alert-warn" role="status" style={{ marginBottom: '1rem' }}>Your session ended. Please log in again.</div>}
        <LoginForm />
      </div>
    </div>
  );
}
