export type CartItem = {
  product_id: number
  quantity: number
  name: string
  price: number
  image_url: string
  line_total: number
}

export type Cart = {
  items: CartItem[]
  total: string
}

export function useCart() {
  const api = useApi()
  const { token } = useAuth()
  const cart = useState<Cart>('shop-cart', () => ({ items: [], total: '0.00' }))
  const count = computed(() => cart.value.items.reduce((sum, item) => sum + item.quantity, 0))

  async function refresh() {
    if (!token.value) {
      cart.value = { items: [], total: '0.00' }
      return
    }

    try {
      cart.value = await api<Cart>('/orders/api/cart')
    } catch {
      cart.value = { items: [], total: '0.00' }
    }
  }

  async function add(productId: number, quantity = 1) {
    cart.value = await api<Cart>('/orders/api/cart/items', {
      method: 'POST',
      body: { product_id: productId, quantity }
    })
  }

  async function setQty(productId: number, quantity: number) {
    cart.value = await api<Cart>('/orders/api/cart/items', {
      method: 'PUT',
      body: { product_id: productId, quantity }
    })
  }

  async function remove(productId: number) {
    cart.value = await api<Cart>(`/orders/api/cart/items/${productId}`, {
      method: 'DELETE'
    })
  }

  return { cart, count, refresh, add, setQty, remove }
}
