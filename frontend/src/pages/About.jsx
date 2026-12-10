import { Link } from 'react-router-dom';
import useFetch from '../hooks/useFetch';
import { publicService } from '../services';

export default function About() {
  const home = useFetch(() => publicService.home(), []);
  const count = home.data?.totalRestaurants;

  return (
    <div className="container section-tight prose-page">
      <h1 className="page-title">About Arusuvai</h1>
      <p className="lead">
        <span lang="ta">அறுசுவை</span> means "six tastes": sweet, sour, salty, bitter, pungent and astringent. A good meal balances all six,
        and a good evening starts with a table that is actually waiting for you.
      </p>

      <div className="about-grid">
        <section className="card card-pad">
          <h2>For diners</h2>
          <p>Search by name, cuisine or the area you want to eat in. Read the menu, check opening hours and see which tables are free for your group before you commit.</p>
          <p>Pick a date, a time and a table. Your booking stays in your dashboard, where you can review it or cancel while cancellation is still open.</p>
        </section>
        <section className="card card-pad">
          <h2>For restaurant owners</h2>
          <p>Add your restaurant, menu, opening hours and tables. Every reservation request lands in one list where you approve or reject it.</p>
          <p>Tables are blocked automatically while a booking is pending or confirmed, so two parties are never seated at the same table.</p>
        </section>
      </div>

      <section className="card card-pad about-note">
        <h2>Where we are</h2>
        <p>
          {count != null
            ? `${count} ${count === 1 ? 'restaurant is' : 'restaurants are'} listed today, from Chennai and Madurai to Coimbatore and Bengaluru.`
            : 'Restaurants from across Tamil Nadu and Bengaluru are listed here.'}{' '}
          Arusuvai does not track your location. You tell us the area you are interested in.
        </p>
        <div className="row">
          <Link to="/restaurants" className="btn btn-primary">Browse restaurants</Link>
          <Link to="/contact" className="btn btn-ghost">Contact us</Link>
        </div>
      </section>
    </div>
  );
}
