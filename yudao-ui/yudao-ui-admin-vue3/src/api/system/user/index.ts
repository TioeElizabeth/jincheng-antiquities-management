import { api } from '@/config/axios/request'
export interface Account {
  id: number
  username: string
  displayName: string
  roleId: number
  roleName: string
  enabled: boolean
}
export const usersPath = '/system/users'
export const resetPassword = (id: number, newPassword: string) =>
  api(usersPath + '/' + id + '/password', 'PUT', { newPassword })
export function saveAccount(account: {
  id: number
  username: string
  password: string
  displayName: string
  roleId?: number
  enabled: boolean
}) {
  const { id, username, password, displayName, roleId, enabled } = account
  if (!roleId) throw new Error('请选择角色')
  return api(usersPath + (id ? '/' + id : ''), id ? 'PUT' : 'POST', {
    ...(!id ? { username, password } : {}),
    displayName,
    enabled,
    roleId,
  })
}
