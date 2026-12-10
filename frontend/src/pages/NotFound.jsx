import { Link } from 'react-router-dom';

export default function NotFound() {
  return (
    <div className="container section">
      <div className="card card-pad empty">
        <h1 style={{ fontSize: '2.4rem' }}>Page not found</h1>
        <p>The page you are looking for doesn't exist or has moved.</p>
        <div className="row" style={{ justifyContent: 'center' }}>
          <Link to="/" className="btn btn-primary">Go to the homepage</Link>
          <Link to="/restaurants" className="btn btn-ghost">Browse restaurants</Link>
        </div>
      </div>
    </div>
  );
}
