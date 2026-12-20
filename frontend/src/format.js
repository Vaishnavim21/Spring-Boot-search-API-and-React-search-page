const usd = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

export function formatPrice(priceCents) {
  return usd.format(priceCents / 100);
}

const CATEGORY_LABELS = { TOOLS: 'Tools', OFFICE: 'Office', ELECTRONICS: 'Electronics' };

export function formatCategory(category) {
  return CATEGORY_LABELS[category] ?? category;
}
