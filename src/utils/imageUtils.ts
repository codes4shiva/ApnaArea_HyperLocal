/**
 * Image Utility Functions
 * Handles safe image loading with deterministic fallbacks
 */

/**
 * Generate a deterministic avatar URL from a name
 * Uses DiceBear Avataaars API for consistent, friendly avatars
 * @param name - User's name
 * @returns Avatar URL
 */
export function getAvatarUrl(name?: string): string {
  if (!name || !name.trim()) {
    return 'https://api.dicebear.com/7.x/avataaars/svg?seed=default';
  }
  const seed = encodeURIComponent(name.trim());
  return `https://api.dicebear.com/7.x/avataaars/svg?seed=${seed}`;
}

/**
 * Generate a deterministic placeholder image URL
 * Uses picsum.photos with seed for consistent results
 * @param slug - Unique identifier for the image
 * @param width - Image width (default 600)
 * @param height - Image height (default 400)
 * @returns Image URL
 */
export function getPlaceholderImageUrl(slug: string, width = 600, height = 400): string {
  if (!slug) {
    return `https://picsum.photos/${width}/${height}?random=${Math.random()}`;
  }
  return `https://picsum.photos/seed/${encodeURIComponent(slug)}/${width}/${height}`;
}

/**
 * Generate initials from a name for fallback display
 * @param name - User's name
 * @returns Two-letter initials
 */
export function getInitials(name?: string): string {
  if (!name) return '?';
  const parts = name.trim().split(/\s+/);
  if (parts.length >= 2) {
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }
  return parts[0].substring(0, 2).toUpperCase();
}

/**
 * Generate a background color based on name hash (for initials display)
 * @param name - User's name
 * @returns Tailwind color class
 */
export function getInitialsBgColor(name?: string): string {
  const colors = [
    'bg-violet-600',
    'bg-blue-600',
    'bg-emerald-600',
    'bg-orange-600',
    'bg-pink-600',
    'bg-indigo-600',
    'bg-cyan-600',
    'bg-rose-600',
  ];
  
  if (!name) return colors[0];
  
  let hash = 0;
  for (let i = 0; i < name.length; i++) {
    hash = ((hash << 5) - hash) + name.charCodeAt(i);
    hash = hash & hash; // Convert to 32bit integer
  }
  
  const index = Math.abs(hash) % colors.length;
  return colors[index];
}
