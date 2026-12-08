import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api, tokenKey, type User } from './api'

export const useSession = defineStore('session', () => {
  const user = ref<User | null>(null)
  function clear() {
    sessionStorage.removeItem(tokenKey)
    user.value = null
  }
  async function login(username: string, password: string) {
    const data = await api<{ token: string; user: User }>('/auth/login', 'POST', {
      username,
      password,
    })
    sessionStorage.setItem(tokenKey, data.token)
    user.value = data.user
  }
  async function refresh() {
    user.value = await api<User>('/auth/me')
  }
  function has(permission: string) {
    return user.value?.permissions.includes(permission) ?? false
  }
  return { user, clear, login, refresh, has }
})
