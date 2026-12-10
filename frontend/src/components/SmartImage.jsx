import { useEffect, useState } from 'react';
import { assetUrl } from '../services/api';
import { PlateIcon } from './Icons';

/** Image that falls back to a drawn plate when the URL is missing or fails to load. */
export default function SmartImage({ src, alt = '', className = '', eager = false }) {
  const [failed, setFailed] = useState(false);
  const resolved = assetUrl(src);

  useEffect(() => setFailed(false), [src]);

  if (!resolved || failed) {
    return (
      <div className={`img-fallback ${className}`} role={alt ? 'img' : undefined} aria-label={alt || undefined}>
        <PlateIcon />
      </div>
    );
  }
  return (
    <img
      className={`smart-img ${className}`}
      src={resolved}
      alt={alt}
      loading={eager ? 'eager' : 'lazy'}
      onError={() => setFailed(true)}
    />
  );
}
