import { api } from '@/config/axios/request'

export interface User {
  id: number
  username: string
  displayName: string
  roleId: number
  roleName: string
  permissions: string[]
  phone?: string
  email?: string
  avatar?: string
  sex?: string
  unit?: string
  remark?: string
}

export const login = (username: string, password: string) =>
  api<{ token: string; user: User }>('/auth/login', 'POST', { username, password })

export const getLoginUser = () => api<User>('/auth/me')
