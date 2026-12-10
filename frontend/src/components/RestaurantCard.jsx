import { Link } from 'react-router-dom';
import SmartImage from './SmartImage';
import { Price } from './States';
import { ClockIcon, PinIcon, StarIcon } from './Icons';

export default function RestaurantCard({ restaurant: r }) {
  return (
    <article className="r-card">
      <Link to={`/restaurants/${r.id}`} className="r-card-media" tabIndex={-1} aria-hidden="true">
        <SmartImage src={r.imageUrl} alt="" />
        <span className={`badge ${r.openNow ? 'badge-open' : 'badge-closed'} r-card-status`}>
          {r.openNow ? 'Open now' : 'Closed now'}
        </span>
      </Link>
      <div className="r-card-body">
        <div className="row-between" style={{ alignItems: 'flex-start', flexWrap: 'nowrap' }}>
          <h3 className="r-card-title">
            <Link to={`/restaurants/${r.id}`}>{r.name}</Link>
          </h3>
          <span className="rating" title="Rating">
            <StarIcon /> {r.rating > 0 ? r.rating.toFixed(1) : 'New'}
          </span>
        </div>
        <p className="r-card-meta">
          <span>{r.cuisine}</span>
          <Price level={r.priceLevel} />
        </p>
        <ul className="r-card-facts">
          <li><PinIcon /> {r.city}</li>
          <li><ClockIcon /> {r.todayHours}</li>
        </ul>
        <Link to={`/restaurants/${r.id}`} className="btn btn-ghost btn-sm btn-block">
          View details
        </Link>
      </div>
    </article>
  );
}
