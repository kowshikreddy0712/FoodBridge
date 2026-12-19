const CATEGORY_IMAGES = {
  'Prepared Meals': 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=900&q=80',
  'Bakery': 'https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=900&q=80',
  'Fresh Produce': 'https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=900&q=80',
  'Dairy & Chilled': 'https://images.unsplash.com/photo-1628088062854-d1870b4553da?auto=format&fit=crop&w=900&q=80',
  'Packaged Dry Goods': 'https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=900&q=80'
};

export const FALLBACK_FOOD_IMAGE =
  'https://images.unsplash.com/photo-1498837167922-ddd27525d352?auto=format&fit=crop&w=900&q=80';

export function getFoodImage(photoUrl, category) {
  if (photoUrl && photoUrl.trim()) {
    return photoUrl.trim();
  }
  return CATEGORY_IMAGES[category] || FALLBACK_FOOD_IMAGE;
}

export function formatCountdown(expiryAt, nowMs = Date.now()) {
  if (!expiryAt) return '—';
  const diffMs = new Date(expiryAt).getTime() - nowMs;
  if (diffMs <= 0) return 'Expired';
  const totalMins = Math.floor(diffMs / 60000);
  const days = Math.floor(totalMins / 1440);
  const hours = Math.floor((totalMins % 1440) / 60);
  const mins = totalMins % 60;
  if (days > 0) return `${days}d ${hours}h left`;
  if (hours > 0) return `${hours}h ${mins}m left`;
  return `${mins}m left`;
}
