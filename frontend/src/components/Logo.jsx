import { Link } from 'react-router-dom';
import { BrandMark } from './Icons';

export default function Logo({ light = false, to = '/' }) {
  return (
    <Link to={to} className={`brand ${light ? 'brand-light' : ''}`} aria-label="Arusuvai home">
      <BrandMark className="brand-mark" />
      <span className="brand-text">
        <span className="brand-name">Arusuvai</span>
        <span className="brand-tamil" lang="ta">அறுசுவை</span>
      </span>
    </Link>
  );
}
