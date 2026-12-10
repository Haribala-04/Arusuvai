import { useNavigate } from 'react-router-dom';
import SearchBar from './SearchBar';
import SmartImage from './SmartImage';

// The six tastes the word "arusuvai" (அறுசுவை) stands for.
const TASTES = [
  { ta: 'இனிப்பு', en: 'Sweet', color: 'var(--taste-sweet)' },
  { ta: 'புளிப்பு', en: 'Sour', color: 'var(--taste-sour)' },
  { ta: 'உப்பு', en: 'Salty', color: 'var(--taste-salty)' },
  { ta: 'கசப்பு', en: 'Bitter', color: 'var(--taste-bitter)' },
  { ta: 'காரம்', en: 'Pungent', color: 'var(--taste-pungent)' },
  { ta: 'துவர்ப்பு', en: 'Astringent', color: 'var(--taste-astringent)' },
];

const HERO_IMAGE = 'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=1000&q=75';

export default function HeroSection({ cities = [], image }) {
  const navigate = useNavigate();

  const search = ({ q, location }) => {
    const params = new URLSearchParams();
    if (q) params.set('q', q);
    if (location) params.set('location', location);
    navigate(`/restaurants${params.toString() ? `?${params}` : ''}`);
  };

  return (
    <section className="hero">
      <div className="container hero-grid">
        <div className="hero-copy">
          <h1>Six tastes. One reserved table.</h1>
          <p className="hero-lead">
            Browse menus, see which tables are free tonight and book at the restaurants you want to try.
          </p>
          <SearchBar cities={cities} onSubmit={search} large />
          <ul className="tastes" aria-label="The six tastes of arusuvai">
            {TASTES.map((t) => (
              <li key={t.en} className="taste">
                <span className="taste-dot" style={{ background: t.color }} />
                <span lang="ta" className="taste-ta">{t.ta}</span>
                <span className="taste-en">{t.en}</span>
              </li>
            ))}
          </ul>
        </div>

        <div className="hero-plate" aria-hidden="true">
          <div className="plate-ring" />
          <div className="plate-photo">
            <SmartImage src={image || HERO_IMAGE} alt="" eager />
          </div>
        </div>
      </div>
    </section>
  );
}
