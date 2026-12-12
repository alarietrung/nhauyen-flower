export function formatVnd(value) {
  const num = Number(value ?? 0);
  if (Number.isNaN(num)) return '0 đ';
  return `${Math.round(num).toLocaleString('en-US')} đ`;
}

export function formatDateTime(isoString) {
  if (!isoString) return '';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return isoString;
  return date.toLocaleString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function productImageUrl(image) {
  if (!image) {
    return 'https://placehold.co/400x500/fdf2f8/db2777?text=Nh%C3%A3+Uy%C3%AAn';
  }
  if (image.startsWith('http://') || image.startsWith('https://') || image.startsWith('/')) {
    return image;
  }
  return `/images/${image}`;
}
