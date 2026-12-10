const base = { width: '1em', height: '1em', viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 2, strokeLinecap: 'round', strokeLinejoin: 'round', 'aria-hidden': true };

export const StarIcon = (p) => (
  <svg {...base} fill="currentColor" stroke="none" {...p}><path d="M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4 6.1 20.5l1.2-6.5L2.5 9.4l6.6-.9z" /></svg>
);
export const PinIcon = (p) => (
  <svg {...base} {...p}><path d="M12 21s7-6.2 7-11.5A7 7 0 0 0 5 9.5C5 14.8 12 21 12 21z" /><circle cx="12" cy="9.5" r="2.5" /></svg>
);
export const ClockIcon = (p) => (
  <svg {...base} {...p}><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
);
export const PhoneIcon = (p) => (
  <svg {...base} {...p}><path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z" /></svg>
);
export const MailIcon = (p) => (
  <svg {...base} {...p}><rect x="3" y="5" width="18" height="14" rx="2" /><path d="M3 7l9 6 9-6" /></svg>
);
export const SearchIcon = (p) => (
  <svg {...base} {...p}><circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5" /></svg>
);
export const CheckIcon = (p) => (
  <svg {...base} strokeWidth={3} {...p}><path d="M5 12.5l4.5 4.5L19 7.5" /></svg>
);
export const MenuIcon = (p) => (
  <svg {...base} {...p}><path d="M4 7h16M4 12h16M4 17h16" /></svg>
);
export const CloseIcon = (p) => (
  <svg {...base} {...p}><path d="M6 6l12 12M18 6L6 18" /></svg>
);
export const CalendarIcon = (p) => (
  <svg {...base} {...p}><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M3 10h18M8 3v4M16 3v4" /></svg>
);
export const UsersIcon = (p) => (
  <svg {...base} {...p}><circle cx="9" cy="8" r="3.5" /><path d="M2.5 20a6.5 6.5 0 0 1 13 0M16 4.5a3.5 3.5 0 0 1 0 7M18 14.5a6.5 6.5 0 0 1 3.5 5.5" /></svg>
);
export const FilterIcon = (p) => (
  <svg {...base} {...p}><path d="M4 5h16l-6 8v6l-4-2v-4z" /></svg>
);

/** Illustration used wherever a photo is missing or fails to load. */
export function PlateIcon({ className }) {
  return (
    <svg className={className} viewBox="0 0 120 120" fill="none" aria-hidden="true">
      <circle cx="60" cy="60" r="46" stroke="#f7f0e0" strokeWidth="3" />
      <circle cx="60" cy="60" r="32" stroke="#f7f0e0" strokeWidth="2" opacity="0.6" />
      <path d="M12 22v28M18 22v28M24 22v28M12 50c0 4 3 6 6 6s6-2 6-6M18 56v42" stroke="#e3a72f" strokeWidth="3" strokeLinecap="round" />
      <path d="M104 22c-7 6-9 18-5 28h5M104 50v48" stroke="#e3a72f" strokeWidth="3" strokeLinecap="round" />
    </svg>
  );
}

/** Six-wedge mark: the six tastes of "arusuvai". */
export function BrandMark({ className }) {
  const wedges = [
    ['M0 0 L0 -20 A20 20 0 0 1 17.3 -10Z', 'var(--taste-pungent)'],
    ['M0 0 L17.3 -10 A20 20 0 0 1 17.3 10Z', 'var(--taste-sweet)'],
    ['M0 0 L17.3 10 A20 20 0 0 1 0 20Z', '#f7f0e0'],
    ['M0 0 L0 20 A20 20 0 0 1 -17.3 10Z', 'var(--taste-salty)'],
    ['M0 0 L-17.3 10 A20 20 0 0 1 -17.3 -10Z', 'var(--taste-astringent)'],
    ['M0 0 L-17.3 -10 A20 20 0 0 1 0 -20Z', 'var(--taste-sour)'],
  ];
  return (
    <svg className={className} viewBox="0 0 64 64" aria-hidden="true">
      <circle cx="32" cy="32" r="30" fill="#0f3d2e" />
      <g transform="translate(32 32)">
        {wedges.map(([d, fill]) => (
          <path key={d} d={d} fill={fill} stroke="#0f3d2e" strokeWidth="1.2" />
        ))}
      </g>
    </svg>
  );
}
