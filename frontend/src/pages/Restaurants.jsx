import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import FilterPanel from '../components/FilterPanel';
import Pagination from '../components/Pagination';
import RestaurantList from '../components/RestaurantList';
import SearchBar from '../components/SearchBar';
import { FilterIcon } from '../components/Icons';
import useFetch from '../hooks/useFetch';
import { restaurantService } from '../services';

const SORTS = [
  { value: 'rating', label: 'Highest rated' },
  { value: 'price_low', label: 'Price: low to high' },
  { value: 'price_high', label: 'Price: high to low' },
  { value: 'name', label: 'Name A to Z' },
  { value: 'newest', label: 'Newest' },
];
const PAGE_SIZE = 9;

export default function Restaurants() {
  const [params, setParams] = useSearchParams();
  const [showFilters, setShowFilters] = useState(false);

  const q = params.get('q') || '';
  const location = params.get('location') || '';
  const cuisine = params.get('cuisine') || '';
  const price = Number(params.get('price')) || 0;
  const sort = params.get('sort') || 'rating';
  const page = Math.max(0, Number(params.get('page')) || 0);

  const filters = useFetch(() => restaurantService.filters(), []);
  const results = useFetch(
    () =>
      restaurantService.search({
        q: q || undefined,
        location: location || undefined,
        cuisine: cuisine || undefined,
        minPrice: price || undefined,
        maxPrice: price || undefined,
        sort,
        page,
        size: PAGE_SIZE,
      }),
    [q, location, cuisine, price, sort, page],
  );

  /** Updates the URL (so searches can be shared and the back button works); resets to page 1 unless paging. */
  const update = (changes) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([key, value]) => {
      if (value === '' || value === 0 || value == null) next.delete(key);
      else next.set(key, String(value));
    });
    if (!('page' in changes)) next.delete('page');
    setParams(next);
  };

  const hasFilters = !!(q || location || cuisine || price);
  const reset = () => setParams(new URLSearchParams());
  const data = results.data;

  return (
    <div className="container section-tight">
      <header className="page-head">
        <h1 className="page-title">Find a restaurant</h1>
        <SearchBar initialQuery={q} initialLocation={location} cities={filters.data?.cities || []} onSubmit={({ q: nq, location: nl }) => update({ q: nq, location: nl })} />
      </header>

      <div className="filters-layout">
        <div className={`filters-col ${showFilters ? 'is-open' : ''}`}>
          <FilterPanel
            cuisines={filters.data?.cuisines || []}
            cuisine={cuisine}
            price={price}
            hasFilters={hasFilters}
            onChange={update}
            onReset={reset}
          />
        </div>

        <section aria-live="polite">
          <div className="results-bar">
            <p className="muted" style={{ margin: 0 }}>
              {data ? `${data.totalElements} ${data.totalElements === 1 ? 'restaurant' : 'restaurants'}` : 'Searching...'}
              {location && <> near <strong>{location}</strong></>}
            </p>
            <div className="row">
              <button type="button" className="btn btn-ghost btn-sm filters-toggle" aria-expanded={showFilters} onClick={() => setShowFilters((s) => !s)}>
                <FilterIcon /> Filters
              </button>
              <label className="sort">
                <span className="sr-only">Sort by</span>
                <select className="input" value={sort} onChange={(e) => update({ sort: e.target.value })}>
                  {SORTS.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
                </select>
              </label>
            </div>
          </div>

          <RestaurantList
            restaurants={data?.content}
            loading={results.loading}
            error={results.error}
            onRetry={results.reload}
            emptyAction={hasFilters ? <button type="button" className="btn btn-primary" onClick={reset}>Clear search and filters</button> : null}
          />
          {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => { update({ page: p }); window.scrollTo({ top: 0, behavior: 'smooth' }); }} />}
        </section>
      </div>
    </div>
  );
}
