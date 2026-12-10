import { api, query } from '@/config/axios/request'
import type { Page } from '@/types/page'
export interface Archive {
  id: number
  code: string
  name: string
  categoryId: number
  longitude?: number | null
  latitude?: number | null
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
/** 使用产权台账分页查询，保留尚未录入坐标的记录用于区县汇总。 */
export async function getPropertyMapRecords() {
  const size = 100
  const fetchPage = (page: number) => api<Page<Archive>>(query('/properties', { page, size }))
  const first = await fetchPage(1)
  const records = new Map(first.list.map((row) => [row.id, row]))
  for (let page = 2; page <= Math.ceil(first.total / size); page++) {
    const result = await fetchPage(page)
    for (const row of result.list) records.set(row.id, row)
  }
  return [...records.values()]
}
export const getProperty = (id: number) => api<Archive>('/properties/' + id)
export const getNextPropertyCode = () => api<string>('/properties/next-code')
export const findProperties = (keyword: string) =>
  api<{ list: Archive[] }>('/properties?page=1&size=20&keyword=' + encodeURIComponent(keyword))
export const getCategories = () => api<Category[]>('/categories')
