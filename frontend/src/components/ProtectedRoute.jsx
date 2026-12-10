import { Link, Navigate, useLocation } from 'react-router-dom';
import { ROLE_HOME, useAuth } from '../context/AuthContext';

/**
 * Guards a route. Not logged in -> login page (and back afterwards). Wrong role -> an explanation page.
 * This is only a convenience: the API enforces the same rules on the server.
 */
export default function ProtectedRoute({ roles, children }) {
  const { user } = useAuth();
  const location = useLocation();

  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;

  if (roles && !roles.includes(user.role)) {
    return (
      <div className="container section">
        <div className="card card-pad empty">
          <h3>This area isn't available for your account</h3>
          <p>You are signed in as {user.role.toLowerCase()}. This page is for {roles.map((r) => r.toLowerCase()).join(' or ')} accounts.</p>
          <Link className="btn btn-primary" to={ROLE_HOME[user.role] || '/'}>
            Go to my dashboard
          </Link>
        </div>
      </div>
    );
  }
  return children;
}
