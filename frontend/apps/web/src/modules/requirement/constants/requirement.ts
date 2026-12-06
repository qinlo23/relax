import type { RequirementStatus } from '@/modules/requirement/types/requirement'
export const REQUIREMENT_STATUSES: Record<RequirementStatus, string> = {
  DRAFT: '待整理',
  CONFIRMING: '待确认',
  ASSESSING: '待评估',
  SCHEDULING: '待排期',
  DEVELOPING: '开发中',
  ACCEPTING: '待验收',
  COMPLETED: '已完成',
  REJECTED: '已驳回',
  CANCELLED: '已取消',
}
export const REQUIREMENT_TYPES: Record<string, string> = { FEATURE: '功能新增', IMPROVEMENT: '功能优化', BUG: '问题反馈', OTHER: '其他' }
export const REQUIREMENT_ACTIONS: Record<string, string> = {
  create: '创建工单',
  draft: '保存草稿',
  publish: '发布并发起确认',
  confirm: '确认需求',
  revise: '提出修改意见',
  assess: '完成评估',
  schedule: '保存排期',
  start: '开始开发',
  progress: '记录开发进展',
  deliver: '提交验收',
  accept: '验收通过',
  return: '验收不通过',
  reject: '驳回需求',
  cancel: '取消工单',
  metadata: '调整优先级与负责人',
  comment: '发表评论',
}
export const CONTENT_FIELDS = [
  { key: 'background', label: '业务背景' },
  { key: 'goal', label: '需求目标' },
  { key: 'users', label: '使用角色' },
  { key: 'scenario', label: '使用场景' },
  { key: 'features', label: '功能需求' },
  { key: 'rules', label: '业务规则' },
  { key: 'exceptions', label: '异常情况' },
  { key: 'acceptance', label: '验收标准' },
] as const
export const emptyContent = () => ({
  revision: 0,
  title: '',
  background: '',
  goal: '',
  users: '',
  scenario: '',
  features: '',
  rules: '',
  exceptions: '',
  acceptance: '',
  reason: '',
})
export const statusType = (status: string): 'success' | 'warning' | 'danger' | 'info' | 'primary' =>
  status === 'COMPLETED'
    ? 'success'
    : ['CONFIRMING', 'ACCEPTING'].includes(status)
      ? 'warning'
      : status === 'REJECTED'
        ? 'danger'
        : status === 'CANCELLED'
          ? 'info'
          : 'primary'
export const errorText = (error: unknown) => (error instanceof Error ? error.message : '操作失败，请重试')
