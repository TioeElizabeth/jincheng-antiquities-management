import { login as loginApi, getLoginUser } from '@/api/login'
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { tokenKey } from '@/config/axios/request'
import { type User } from '@/api/login'

export const useSession = defineStore('session', () => {
  const user = ref<User | null>(null)
  function clear() {
    sessionStorage.removeItem(tokenKey)
    user.value = null
  }
  async function login(username: string, password: string) {
    const data = await loginApi(username, password)
    sessionStorage.setItem(tokenKey, data.token)
    user.value = data.user
  }
  async function refresh() {
    user.value = await getLoginUser()
  }
  function has(permission: string) {
    return user.value?.permissions.includes(permission) ?? false
  }
  return { user, clear, login, refresh, has }
})
