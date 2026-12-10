import SmartImage from './SmartImage';
import { formatMoney } from '../utils/format';

export default function MenuCard({ item }) {
  return (
    <article className={`menu-card ${item.available ? '' : 'is-unavailable'}`}>
      <div className="menu-card-media">
        <SmartImage src={item.imageUrl} alt={item.name} />
      </div>
      <div className="menu-card-body">
        <div className="row-between" style={{ alignItems: 'flex-start', flexWrap: 'nowrap' }}>
          <h4>{item.name}</h4>
          <strong className="menu-price">{formatMoney(item.price)}</strong>
        </div>
        {item.description && <p className="menu-desc">{item.description}</p>}
        <div className="chips">
          {item.popular && <span className="badge badge-PENDING">Popular</span>}
          <span className={`badge ${item.available ? 'badge-on' : 'badge-off'}`}>
            {item.available ? 'Available' : 'Unavailable today'}
          </span>
        </div>
      </div>
    </article>
  );
}
