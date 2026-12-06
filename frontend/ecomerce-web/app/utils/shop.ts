export const SHOP_NAME = 'Northline'
export const FREE_SHIPPING_MIN = 50

export const CATEGORY_IMAGES: Record<string, string> = {
  Audio: 'https://images.unsplash.com/photo-1484704849700-f032a5652da5?auto=format&fit=crop&w=900&q=80',
  Wearables: 'https://images.unsplash.com/photo-1523381210434-271e8be1f52b?auto=format&fit=crop&w=900&q=80',
  Home: 'https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=900&q=80',
  Accessories: 'https://images.unsplash.com/photo-1590874103328-eac38a94180d?auto=format&fit=crop&w=900&q=80'
}

export function salePercent(price: number | string | null | undefined, compareAt: number | string | null | undefined) {
  const current = Number(price || 0)
  const original = Number(compareAt || 0)
  if (!original || original <= current) {
    return 0
  }
  return Math.round((1 - current / original) * 100)
}

export function formatCount(value: number | string | null | undefined) {
  return new Intl.NumberFormat('en-US').format(Number(value || 0))
}

export function orderStatusColor(status: string) {
  if (status === 'confirmed' || status === 'delivered' || status === 'paid') {
    return 'success'
  }
  if (status === 'cancelled' || status === 'stock_failed' || status === 'payment_failed') {
    return 'error'
  }
  if (
    status === 'pending'
    || status === 'awaiting_payment'
    || status === 'stock_reserved'
    || status === 'shipped'
  ) {
    return 'warning'
  }
  return 'neutral'
}

export type Review = {
  name: string
  rating: number
  title: string
  body: string
  date: string
}

const REVIEW_POOL: Review[] = [
  { name: 'Maya R.', rating: 5, title: 'Better than expected', body: 'Arrived fast, finish is clean, and it actually matches the photos. Using it every day.', date: 'Aug 2026' },
  { name: 'James K.', rating: 5, title: 'Solid build', body: 'No cheap plastic feel. Packaging was proper retail, not a poly bag with a sticker.', date: 'Jul 2026' },
  { name: 'Priya S.', rating: 4, title: 'Would buy again', body: 'A little smaller than I pictured, but the quality makes up for it. Keeping it.', date: 'Jul 2026' },
  { name: 'Alex M.', rating: 5, title: 'Gift hit', body: 'Bought this as a gift and immediately got asked where it was from. That’s the test.', date: 'Jun 2026' },
  { name: 'Elena V.', rating: 4, title: 'Quietly excellent', body: 'Does exactly what it says. Not flashy — which is the point.', date: 'May 2026' },
  { name: 'Noah T.', rating: 5, title: 'In stock, shipped', body: 'Checkout actually checked inventory. No “sorry we sold out” email two days later.', date: 'Apr 2026' }
]

export function productReviews(productId: number, count = 3): Review[] {
  const start = Number(productId || 1) % REVIEW_POOL.length
  return Array.from({ length: count }, (_, index) => REVIEW_POOL[(start + index) % REVIEW_POOL.length])
}
