import request from '@kite/platform/http'
import type { Result } from '@kite/contracts'
import type {
  CreateRequirementDTO,
  RequirementActionDTO,
  RequirementContentDTO,
  RequirementDetailVO,
  RequirementPageVO,
  RequirementQueryDTO,
  RequirementMemberVO,
} from '@/modules/requirement/types/requirement'
const base = (admin: boolean) => (admin ? '/admin/requirements' : '/requirements')
export const requirementApi = {
  list: (admin: boolean, params: RequirementQueryDTO): Promise<Result<RequirementPageVO>> => request.get(base(admin), { params }),
  statistics: (admin: boolean): Promise<Result<Record<string, number>>> => request.get(`${base(admin)}/statistics`),
  create: (admin: boolean, data: CreateRequirementDTO): Promise<Result<number>> => request.post(base(admin), data),
  detail: (admin: boolean, id: string): Promise<Result<RequirementDetailVO>> => request.get(`${base(admin)}/${id}`),
  action: (admin: boolean, id: string, action: string, data: RequirementActionDTO): Promise<Result<void>> =>
    request.post(`${base(admin)}/${id}/actions/${action}`, data),
  content: (id: string, data: RequirementContentDTO, publish: boolean): Promise<Result<void>> =>
    publish ? request.post(`/admin/requirements/${id}/versions`, data) : request.put(`/admin/requirements/${id}/draft`, data),
  members: (keyword = '', administrators = false): Promise<Result<RequirementMemberVO[]>> =>
    request.get('/admin/requirements/members', { params: { keyword, administrators } }),
  upload: (admin: boolean, file: File): Promise<Result<number>> => {
    const data = new FormData()
    data.append('file', file)
    return request.post(`${base(admin)}/attachments`, data, { headers: { 'Content-Type': 'multipart/form-data' }, timeout: 60000 })
  },
  download: (admin: boolean, id: string, fileId: number): Promise<Result<string>> =>
    request.get(`${base(admin)}/${id}/attachments/${fileId}/download`),
}
