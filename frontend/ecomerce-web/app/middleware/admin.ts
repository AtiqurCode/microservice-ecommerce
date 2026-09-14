export default defineNuxtRouteMiddleware(async (to) => {
  const token = useCookie('auth_token')
  if (!token.value) {
    return navigateTo({
      path: '/login',
      query: { redirect: to.fullPath }
    })
  }

  const { user, loadUser } = useAuth()
  if (!user.value) {
    await loadUser()
  }

  if (user.value?.role !== 'admin') {
    return navigateTo('/')
  }
})
