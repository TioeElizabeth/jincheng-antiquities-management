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
export const getArchivesOnMap = () => api<Archive[]>('/archives/points')
export const getArchive = (id: number) => api<Archive>('/archives/' + id)
export const getNextArchiveCode = () => api<string>('/archives/next-code')
export const getArchiveNames = (keyword: string) =>
  api<{ list: Archive[] }>(
    '/archives?page=1&size=20&keyword=' + encodeURIComponent(keyword),
  )
export const getCategories = () => api<Category[]>('/categories')
