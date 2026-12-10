import RestaurantCard from './RestaurantCard';
import { EmptyState, ErrorState } from './States';

export default function RestaurantList({ restaurants, loading, error, onRetry, emptyAction, skeletons = 6 }) {
  if (error) return <ErrorState message={error} onRetry={onRetry} />;

  if (loading && !restaurants) {
    return (
      <div className="grid-cards" aria-busy="true" aria-label="Loading restaurants">
        {Array.from({ length: skeletons }, (_, i) => (
          <div key={i} className="skeleton" style={{ height: 360, borderRadius: 'var(--radius-lg)' }} />
        ))}
      </div>
    );
  }

  if (!restaurants || restaurants.length === 0) {
    return (
      <EmptyState title="No restaurants match your search" action={emptyAction}>
        Try a different area or cuisine, or clear the filters to see everything.
      </EmptyState>
    );
  }

  return (
    <div className={`grid-cards ${loading ? 'is-refreshing' : ''}`}>
      {restaurants.map((r) => (
        <RestaurantCard key={r.id} restaurant={r} />
      ))}
    </div>
  );
}
