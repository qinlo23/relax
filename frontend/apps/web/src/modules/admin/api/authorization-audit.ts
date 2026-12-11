import request from '@/core/http/request'
import type { Result } from '@/shared/types'
import type { AuthorizationAuditQuery, AuthorizationAuditVO } from '@/modules/admin/types/authorization-audit'
export const listAuthorizationAudits = (params: AuthorizationAuditQuery): Promise<Result<{ records: AuthorizationAuditVO[]; total: number }>> =>
  request.get('/admin/authorization-audits', { params })
