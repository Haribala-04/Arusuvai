import { Link } from 'react-router-dom';
import HeroSection from '../components/HeroSection';
import RestaurantCard from '../components/RestaurantCard';
import SmartImage from '../components/SmartImage';
import { ErrorState, Loader } from '../components/States';
import { StarIcon } from '../components/Icons';
import { TESTIMONIALS } from '../data/testimonials';
import useFetch from '../hooks/useFetch';
import { publicService, restaurantService } from '../services';
import { formatMoney } from '../utils/format';

const TILE_COLORS = ['--taste-sweet', '--taste-sour', '--taste-salty', '--taste-bitter', '--taste-pungent', '--taste-astringent'];

const STEPS = [
  { title: 'Search', text: 'Look up a restaurant by name, cuisine or the area you want to eat in.' },
  { title: 'Pick a time', text: 'Choose a date, how many of you are coming and a free time slot.' },
  { title: 'Choose a table', text: 'See only the tables that fit your group and are open at that time.' },
  { title: 'Get confirmed', text: 'The restaurant approves your request and it appears in your bookings.' },
];

export default function Home() {
  const home = useFetch(() => publicService.home(), []);
  const filters = useFetch(() => restaurantService.filters(), []);
  const data = home.data;

  return (
    <>
      <HeroSection cities={filters.data?.cities || []} />

      {home.loading && <Loader label="Loading restaurants..." />}
      {home.error && <div className="container"><ErrorState message={home.error} onRetry={home.reload} /></div>}

      {data && (
        <>
          {data.cuisines.length > 0 && (
            <section className="section container" aria-labelledby="cuisines-title">
              <div className="section-head">
                <h2 id="cuisines-title">Popular cuisines</h2>
                <Link to="/restaurants" className="btn btn-ghost btn-sm">All restaurants</Link>
              </div>
              <ul className="cuisine-grid">
                {data.cuisines.slice(0, 8).map((c, i) => (
                  <li key={c.name}>
                    <Link to={`/restaurants?cuisine=${encodeURIComponent(c.name)}`} className="cuisine-tile" style={{ '--tile': `var(${TILE_COLORS[i % 6]})` }}>
                      <span className="cuisine-name">{c.name}</span>
                      <span className="cuisine-count">{c.count} {c.count === 1 ? 'restaurant' : 'restaurants'}</span>
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          )}

          <section className="section container" aria-labelledby="featured-title">
            <div className="section-head">
              <h2 id="featured-title">Top-rated restaurants</h2>
              <Link to="/restaurants" className="btn btn-ghost btn-sm">See more</Link>
            </div>
            <div className="grid-cards">
              {data.featured.map((r) => <RestaurantCard key={r.id} restaurant={r} />)}
            </div>
          </section>

          {data.popularDishes.length > 0 && (
            <section className="section section-tint" aria-labelledby="dishes-title">
              <div className="container">
                <div className="section-head"><h2 id="dishes-title">Popular dishes</h2></div>
                <div className="dish-grid">
                  {data.popularDishes.map((d) => (
                    <Link key={d.id} to={`/restaurants/${d.restaurantId}`} className="dish-card">
                      <div className="dish-media"><SmartImage src={d.imageUrl} alt={d.name} /></div>
                      <div className="dish-body">
                        <strong>{d.name}</strong>
                        <span className="muted small">{d.restaurantName}, {d.city}</span>
                        <span className="dish-price">{formatMoney(d.price)}</span>
                      </div>
                    </Link>
                  ))}
                </div>
              </div>
            </section>
          )}
        </>
      )}

      <section className="section container" aria-labelledby="how-title">
        <div className="section-head"><h2 id="how-title">How it works</h2></div>
        <ol className="steps">
          {STEPS.map((s, i) => (
            <li key={s.title} className="step">
              <span className="step-no" aria-hidden="true">{i + 1}</span>
              <h3>{s.title}</h3>
              <p>{s.text}</p>
            </li>
          ))}
        </ol>
      </section>

      <section className="section section-leaf" aria-labelledby="love-title">
        <div className="container">
          <h2 id="love-title" style={{ color: '#fff' }}>What diners and owners say</h2>
          <div className="quote-grid">
            {TESTIMONIALS.map((t) => (
              <figure key={t.name} className="quote">
                <div className="quote-stars" aria-label="5 out of 5 stars">
                  {[0, 1, 2, 3, 4].map((n) => <StarIcon key={n} />)}
                </div>
                <blockquote>{t.quote}</blockquote>
                <figcaption><strong>{t.name}</strong><span>{t.detail}</span></figcaption>
              </figure>
            ))}
          </div>
        </div>
      </section>

      <section className="section container">
        <div className="cta-band">
          <div>
            <h2 style={{ marginBottom: '0.3rem' }}>Run a restaurant?</h2>
            <p style={{ margin: 0 }}>List your menu, set your tables and approve bookings from one dashboard.</p>
          </div>
          <Link to="/register" className="btn btn-accent">Create an owner account</Link>
        </div>
      </section>
    </>
  );
}
