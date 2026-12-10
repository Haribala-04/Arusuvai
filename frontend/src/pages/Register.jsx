import { Navigate } from 'react-router-dom';
import RegisterForm from '../components/RegisterForm';
import { ROLE_HOME, useAuth } from '../context/AuthContext';

export default function Register() {
  const { user } = useAuth();
  if (user) return <Navigate to={ROLE_HOME[user.role] || '/'} replace />;

  return (
    <div className="container auth-wrap">
      <div className="card card-pad auth-card auth-card-wide">
        <h1 className="auth-title">Create your account</h1>
        <p className="muted">It takes under a minute.</p>
        <RegisterForm />
      </div>
    </div>
  );
}
