export type RequirementStatus =
  'DRAFT' | 'CONFIRMING' | 'ASSESSING' | 'SCHEDULING' | 'DEVELOPING' | 'ACCEPTING' | 'COMPLETED' | 'REJECTED' | 'CANCELLED'
export interface RequirementVO {
  id: number
  number: string
  title: string
  type: string
  originalDescription: string
  requesterId: number
  requesterName: string
  registrarId: number
  source: string
  registrationReason?: string
  status: RequirementStatus
  priority: string
  ownerId?: number
  ownerName?: string
  developerId?: number
  developerName?: string
  expectedDate?: string
  plannedStart?: string
  plannedEnd?: string
  actualStart?: string
  actualEnd?: string
  estimatedDays?: number
  progress: number
  publishedVersion: number
  confirmedVersion: number
  revision: number
  createTime: string
  updateTime: string
}
export interface RequirementContentDTO {
  revision: number
  title: string
  background: string
  goal: string
  users: string
  scenario: string
  features: string
  rules: string
  exceptions: string
  acceptance: string
  reason: string
}
export interface RequirementVersionVO extends Omit<RequirementContentDTO, 'revision'> {
  id: number
  versionNumber: number
  createBy: number
  updateBy: number
  updateTime: string
  published: boolean
}
export interface RequirementRecordVO {
  id: number
  kind: string
  action: string
  content?: string
  beforeValue?: string
  afterValue?: string
  versionNumber: number
  operatorName: string
  createTime: string
}
export interface RequirementAttachmentVO {
  id: number
  recordId?: number
  fileName: string
  fileSize: number
}
export interface RequirementDetailVO {
  requirement: RequirementVO
  draft?: RequirementVersionVO
  versions: RequirementVersionVO[]
  records: RequirementRecordVO[]
  attachments: RequirementAttachmentVO[]
  actions: string[]
}
export interface RequirementMemberVO {
  id: number
  name: string
  organizer: boolean
  developer: boolean
}
export interface CreateRequirementDTO {
  title: string
  type: string
  description: string
  expectedDate?: string
  requesterId?: number
  oral: boolean
  registrationReason: string
  actualStart?: string
  attachmentIds: number[]
}
export interface RequirementActionDTO {
  revision: number
  versionNumber?: number
  content?: string
  priority?: string
  ownerId?: number
  developerId?: number
  plannedStart?: string
  plannedEnd?: string
  actualEnd?: string
  estimatedDays?: number
  progress?: number
  attachmentIds?: number[]
}
export interface RequirementQueryDTO {
  page: number
  size: number
  keyword: string
  status: string
  type: string
  priority: string
  requesterId?: number
  ownerId?: number
  developerId?: number
  from?: string
  to?: string
  sort: string
  direction: string
  todo: boolean
}
export interface RequirementPageVO {
  records: RequirementVO[]
  total: number
}
