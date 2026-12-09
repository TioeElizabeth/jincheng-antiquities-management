import { api } from '@/config/axios/request'
export interface Role {
  id: number
  code: string
  name: string
  permissions: string[]
}
export interface Permission {
  code: string
  name: string
  kind: string
}
export const getRoles = () => api<Role[]>('/system/roles')
export const getPermissions = () => api<Permission[]>('/system/permissions')
export function saveRole(role: Role) {
  const { id, code, name, permissions } = role
  return api('/system/roles' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', {
    name,
    permissions,
    ...(!id ? { code } : {}),
  })
}
