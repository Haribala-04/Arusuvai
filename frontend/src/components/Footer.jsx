import { Link } from 'react-router-dom';
import Logo from './Logo';
import { MailIcon, PhoneIcon, PinIcon } from './Icons';

const SOCIAL = [
  { label: 'Instagram', href: 'https://www.instagram.com/' },
  { label: 'Facebook', href: 'https://www.facebook.com/' },
  { label: 'X', href: 'https://x.com/' },
  { label: 'YouTube', href: 'https://www.youtube.com/' },
];

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer-grid">
        <div>
          <Logo light />
          <p className="footer-about">
            Find the right restaurant, see which tables are free and reserve yours in under a minute.
          </p>
        </div>

        <nav aria-label="Footer">
          <h4>Explore</h4>
          <ul className="footer-list">
            <li><Link to="/restaurants">Restaurants</Link></li>
            <li><Link to="/about">About Us</Link></li>
            <li><Link to="/contact">Contact</Link></li>
            <li><Link to="/register">Create an account</Link></li>
          </ul>
        </nav>

        <div>
          <h4>Contact</h4>
          <ul className="footer-list">
            <li><PinIcon /> Chennai, Tamil Nadu, India</li>
            <li><MailIcon /> <a href="mailto:hello@arusuvai.example">hello@arusuvai.example</a></li>
            <li><PhoneIcon /> <a href="tel:+910000000000">+91 00000 00000</a></li>
          </ul>
        </div>

        <div>
          <h4>Follow us</h4>
          <ul className="footer-list">
            {SOCIAL.map((s) => (
              <li key={s.label}>
                <a href={s.href} target="_blank" rel="noopener noreferrer">{s.label}</a>
              </li>
            ))}
          </ul>
        </div>
      </div>
      <div className="container footer-base">
        <span>© {new Date().getFullYear()} Arusuvai. A portfolio project.</span>
      </div>
    </footer>
  );
}
