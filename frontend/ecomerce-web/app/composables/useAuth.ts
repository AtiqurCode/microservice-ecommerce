type AuthUser = {
  id: number
  name: string
  email: string
  role: 'customer' | 'admin'
  phone?: string | null
  address?: string | null
}

export function useAuth() {
  const token = useCookie<string | null>('auth_token', { maxAge: 60 * 60 * 24 * 7 })
  const user = useState<AuthUser | null>('auth-user', () => null)
  const api = useApi()
  const isAdmin = computed(() => user.value?.role === 'admin')

  async function loadUser() {
    if (!token.value) {
      user.value = null
      return
    }

    try {
      user.value = await api<AuthUser>('/auth/api/me')
    } catch {
      token.value = null
      user.value = null
    }
  }

  async function login(email: string, password: string) {
    const response = await api<{ token: string, user: AuthUser }>('/auth/api/login', {
      method: 'POST',
      body: { email, password }
    })
    token.value = response.token
    user.value = response.user
  }

  async function register(name: string, email: string, password: string, passwordConfirmation: string) {
    const response = await api<{ token: string, user: AuthUser }>('/auth/api/register', {
      method: 'POST',
      body: {
        name,
        email,
        password,
        password_confirmation: passwordConfirmation
      }
    })
    token.value = response.token
    user.value = response.user
  }

  async function updateProfile(payload: { name?: string, phone?: string | null, address?: string | null }) {
    user.value = await api<AuthUser>('/auth/api/me', {
      method: 'PATCH',
      body: payload
    })
  }

  async function logout() {
    try {
      await api('/auth/api/logout', { method: 'POST' })
    } catch {
      // token is dropped locally either way
    }
    token.value = null
    user.value = null
  }

  return { token, user, isAdmin, loadUser, login, register, updateProfile, logout }
}
