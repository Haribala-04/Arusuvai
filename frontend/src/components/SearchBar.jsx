import { useEffect, useState } from 'react';
import { PinIcon, SearchIcon } from './Icons';

/**
 * Restaurant name / cuisine + manual location search. Location is typed by the user - there is no
 * device location tracking anywhere in the app.
 */
export default function SearchBar({ initialQuery = '', initialLocation = '', cities = [], onSubmit, large = false }) {
  const [q, setQ] = useState(initialQuery);
  const [location, setLocation] = useState(initialLocation);

  useEffect(() => setQ(initialQuery), [initialQuery]);
  useEffect(() => setLocation(initialLocation), [initialLocation]);

  const submit = (e) => {
    e.preventDefault();
    onSubmit({ q: q.trim(), location: location.trim() });
  };

  return (
    <form className={`searchbar ${large ? 'searchbar-large' : ''}`} onSubmit={submit} role="search">
      <label className="searchbar-field">
        <SearchIcon />
        <span className="sr-only">Restaurant name or cuisine</span>
        <input
          type="search"
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder="Restaurant or cuisine, e.g. biryani"
          maxLength={100}
        />
      </label>
      <label className="searchbar-field">
        <PinIcon />
        <span className="sr-only">Location</span>
        <input
          type="text"
          list="city-options"
          value={location}
          onChange={(e) => setLocation(e.target.value)}
          placeholder="Area or city, e.g. Adyar"
          maxLength={100}
        />
        <datalist id="city-options">
          {cities.map((c) => (
            <option key={c} value={c} />
          ))}
        </datalist>
      </label>
      <button type="submit" className="btn btn-accent">Find a table</button>
    </form>
  );
}
