import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import MenuCard from '../components/MenuCard';
import ReservationForm from '../components/ReservationForm';
import SmartImage from '../components/SmartImage';
import { ErrorState, Loader, Price } from '../components/States';
import { ClockIcon, MailIcon, PhoneIcon, PinIcon, StarIcon } from '../components/Icons';
import useFetch from '../hooks/useFetch';
import { restaurantService } from '../services';
import { DAY_LABELS, formatTime, todayName } from '../utils/format';

export default function RestaurantDetails() {
  const { id } = useParams();
  const detail = useFetch(() => restaurantService.get(id), [id]);
  const menu = useFetch(() => restaurantService.menu(id), [id]);
  const [imageIndex, setImageIndex] = useState(0);
  const [category, setCategory] = useState('all');

  useEffect(() => {
    setImageIndex(0);
    setCategory('all');
  }, [id]);

  if (detail.loading && !detail.data) return <Loader label="Loading restaurant..." />;
  if (detail.error) {
    return (
      <div className="container section">
        <ErrorState message={detail.error} onRetry={detail.reload} />
        <p style={{ textAlign: 'center' }}><Link to="/restaurants">Back to all restaurants</Link></p>
      </div>
    );
  }

  const r = detail.data;
  const images = r.images;
  const today = todayName();
  const categories = menu.data || [];
  const visible = category === 'all' ? categories : categories.filter((c) => String(c.id) === category);

  return (
    <div className="container section-tight">
      <nav aria-label="Breadcrumb" className="breadcrumb">
        <Link to="/restaurants">Restaurants</Link> <span aria-hidden="true">/</span> <span>{r.name}</span>
      </nav>

      <header className="detail-head">
        <div>
          <h1 className="page-title" style={{ marginBottom: '0.5rem' }}>{r.name}</h1>
          <div className="row">
            <span className="rating"><StarIcon /> {r.rating > 0 ? r.rating.toFixed(1) : 'New'}</span>
            <span>{r.cuisine}</span>
            <Price level={r.priceLevel} />
            <span className="muted"><PinIcon /> {r.city}</span>
            <span className={`badge ${r.openNow ? 'badge-open' : 'badge-closed'}`}>{r.openNow ? 'Open now' : 'Closed now'}</span>
          </div>
        </div>
      </header>

      <div className="detail-layout">
        <div className="detail-main">
          <div className="gallery">
            <div className="gallery-main"><SmartImage src={images[imageIndex]?.url} alt={`${r.name}, photo ${imageIndex + 1}`} eager /></div>
            {images.length > 1 && (
              <ul className="gallery-thumbs">
                {images.map((img, i) => (
                  <li key={img.id}>
                    <button type="button" className={i === imageIndex ? 'is-active' : ''} aria-label={`Show photo ${i + 1}`} aria-current={i === imageIndex} onClick={() => setImageIndex(i)}>
                      <SmartImage src={img.url} alt="" />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>

          {r.description && (
            <section className="detail-section">
              <h2>About</h2>
              <p style={{ maxWidth: '68ch' }}>{r.description}</p>
            </section>
          )}

          <section className="detail-section info-grid">
            <div className="card card-pad">
              <h3>Find us</h3>
              <ul className="info-list">
                <li><PinIcon /><span>{r.address}</span></li>
                {r.phone && <li><PhoneIcon /><a href={`tel:${r.phone}`}>{r.phone}</a></li>}
                {r.email && <li><MailIcon /><a href={`mailto:${r.email}`}>{r.email}</a></li>}
              </ul>
              {r.facilities.length > 0 && (
                <>
                  <h3 style={{ marginTop: '1.2rem' }}>Facilities</h3>
                  <div className="chips">{r.facilities.map((f) => <span key={f} className="chip">{f}</span>)}</div>
                </>
              )}
            </div>
            <div className="card card-pad">
              <h3><ClockIcon /> Opening hours</h3>
              <table className="hours-table">
                <tbody>
                  {r.openingHours.map((h) => (
                    <tr key={h.dayOfWeek} className={h.dayOfWeek === today ? 'is-today' : ''}>
                      <th scope="row">{DAY_LABELS[h.dayOfWeek]}</th>
                      <td>{h.closed ? 'Closed' : `${formatTime(h.openTime)} to ${formatTime(h.closeTime)}`}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="detail-section" aria-labelledby="menu-title">
            <h2 id="menu-title">Menu</h2>
            {menu.loading && !menu.data && <Loader label="Loading menu..." />}
            {menu.error && <ErrorState message={menu.error} onRetry={menu.reload} />}
            {menu.data && categories.length === 0 && <p className="muted">This restaurant hasn't published its menu yet.</p>}
            {categories.length > 0 && (
              <>
                <div className="tabs menu-tabs" role="tablist" aria-label="Menu categories">
                  <button type="button" role="tab" aria-selected={category === 'all'} className={`tab ${category === 'all' ? 'is-active' : ''}`} onClick={() => setCategory('all')}>All</button>
                  {categories.map((c) => (
                    <button key={c.id} type="button" role="tab" aria-selected={category === String(c.id)} className={`tab ${category === String(c.id) ? 'is-active' : ''}`} onClick={() => setCategory(String(c.id))}>
                      {c.name}<span className="count">{c.items.length}</span>
                    </button>
                  ))}
                </div>
                {visible.map((c) => (
                  <div key={c.id} className="menu-group">
                    <h3>{c.name}</h3>
                    <div className="menu-grid">{c.items.map((item) => <MenuCard key={item.id} item={item} />)}</div>
                  </div>
                ))}
              </>
            )}
          </section>
        </div>

        <aside className="detail-aside" id="reserve">
          <ReservationForm restaurant={r} />
        </aside>
      </div>
    </div>
  );
}
