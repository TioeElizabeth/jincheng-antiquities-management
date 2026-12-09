import { api } from '@/config/axios/request'

export interface Account {
  id: number
  username: string
  displayName: string
  roleId: number
  roleName: string
  enabled: boolean
  phone: string
  email: string
  avatar: string
  sex: string
  unit: string
  remark: string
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
  phone: string
  email: string
  avatar: string
  sex: string
  unit: string
  remark: string
}) {
  const { id, username, password, ...profile } = account
  if (!profile.roleId) throw new Error('请选择角色')
  return api(usersPath + (id ? '/' + id : ''), id ? 'PUT' : 'POST', {
    ...(!id ? { username, password } : {}),
    displayName: profile.displayName,
    roleId: profile.roleId,
    enabled: profile.enabled,
    phone: profile.phone,
    email: profile.email,
    avatar: profile.avatar,
    sex: profile.sex,
    unit: profile.unit,
    remark: profile.remark,
  })
}

export function updateProfile(profile: {
  displayName: string
  phone: string
  email: string
  avatar: string
  sex: string
  unit: string
  remark: string
}) {
  return api('/auth/profile', 'PUT', profile)
}
