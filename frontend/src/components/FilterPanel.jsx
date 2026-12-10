import { PRICE_LABELS } from '../utils/format';

/** Cuisine and price filters. `price` is 0 for "any" or a level from 1 to 4. */
export default function FilterPanel({ cuisines = [], cuisine, price, onChange, onReset, hasFilters }) {
  return (
    <aside className="filter-panel" aria-label="Filters">
      <div className="row-between">
        <h3 style={{ margin: 0 }}>Filters</h3>
        {hasFilters && (
          <button type="button" className="btn-link small" onClick={onReset}>
            Clear all
          </button>
        )}
      </div>

      <fieldset className="filter-group">
        <legend>Cuisine</legend>
        <div className="pill-group">
          <button type="button" className={`pill ${!cuisine ? 'is-active' : ''}`} aria-pressed={!cuisine} onClick={() => onChange({ cuisine: '' })}>
            All
          </button>
          {cuisines.map((c) => (
            <button
              key={c}
              type="button"
              className={`pill ${cuisine === c ? 'is-active' : ''}`}
              aria-pressed={cuisine === c}
              onClick={() => onChange({ cuisine: cuisine === c ? '' : c })}
            >
              {c}
            </button>
          ))}
        </div>
      </fieldset>

      <fieldset className="filter-group">
        <legend>Price range</legend>
        <div className="pill-group">
          <button type="button" className={`pill ${!price ? 'is-active' : ''}`} aria-pressed={!price} onClick={() => onChange({ price: 0 })}>
            Any
          </button>
          {[1, 2, 3, 4].map((level) => (
            <button
              key={level}
              type="button"
              className={`pill ${price === level ? 'is-active' : ''}`}
              aria-pressed={price === level}
              aria-label={`${'₹'.repeat(level)} ${PRICE_LABELS[level]}`}
              title={PRICE_LABELS[level]}
              onClick={() => onChange({ price: price === level ? 0 : level })}
            >
              {'₹'.repeat(level)}
            </button>
          ))}
        </div>
      </fieldset>
    </aside>
  );
}
