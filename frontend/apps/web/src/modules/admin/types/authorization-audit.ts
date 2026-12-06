export interface AuthorizationAuditQuery {
  page: number
  size: number
  operatorId?: number
  action?: string
  targetType?: string
  targetId?: number
  from?: string
  to?: string
}
export interface AuthorizationAuditVO {
  id: number
  operatorId?: number
  operatorName?: string
  action: string
  targetType: string
  targetId: number
  beforeValue: string
  afterValue: string
  traceId?: string
  createTime: string
}
