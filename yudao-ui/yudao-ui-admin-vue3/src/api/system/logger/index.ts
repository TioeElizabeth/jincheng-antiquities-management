export interface Audit {
  id: number
  username: string
  action: string
  target: string
  createdAt: string
}
export const auditPath = '/system/audits'
