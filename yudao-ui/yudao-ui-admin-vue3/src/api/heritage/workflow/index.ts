export interface Case {
  id: number
  kind: string
  title: string
  archiveId: number
  archiveName: string
  archiveLevel?: string
  category: string
  severity: string
  description: string
  oldOwner: string
  newOwner: string
  directoryId: number
  directoryName?: string
  fileName?: string
  fileSize?: number
  resourceName?: string
  part?: string
  fileId: number
  resourceId: number
  creatorId: number
  creatorName: string
  status: string
  createdAt: string
  updatedAt: string
  lastReviewerId?: number
  history?: {
    id: number
    action: string
    note: string
    resultText?: string
    fileId?: number
    createdAt: string
    actorName: string
  }[]
  downloads?: { createdAt: string; actorName: string }[]
}
