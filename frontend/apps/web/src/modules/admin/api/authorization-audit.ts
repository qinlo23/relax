import request from '@kite/platform/http'
import type { Result } from '@kite/contracts'
import type { AuthorizationAuditQuery, AuthorizationAuditVO } from '@/modules/admin/types/authorization-audit'
export const listAuthorizationAudits = (params: AuthorizationAuditQuery): Promise<Result<{ records: AuthorizationAuditVO[]; total: number }>> =>
  request.get('/admin/authorization-audits', { params })
