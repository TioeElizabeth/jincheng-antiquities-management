import { api } from '@/config/axios/request'
export interface Archive {
  id: number
  code: string
  name: string
  categoryId: number
  longitude?: number
  latitude?: number
  categoryName: string
  district: string
  location: string
  level: string
  ownerUnit: string
  ownership: string
  ownershipStatus: string
  area: number
  description: string
  creatorId: number
  updatedAt: string
  version: number
}
export interface Category {
  id: number
  name: string
  description: string
  parentId?: number
}
export const getPropertyPoints = () => api<Archive[]>('/properties/points')
export const getProperty = (id: number) => api<Archive>('/properties/' + id)
export const getNextPropertyCode = () => api<string>('/properties/next-code')
export const findProperties = (keyword: string) =>
  api<{ list: Archive[] }>('/properties?page=1&size=20&keyword=' + encodeURIComponent(keyword))
export const getCategories = () => api<Category[]>('/categories')
