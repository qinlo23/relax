import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listAuthorizationAudits } from '@/modules/admin/api/authorization-audit'
import type { AuthorizationAuditQuery, AuthorizationAuditVO } from '@/modules/admin/types/authorization-audit'
export const AUDIT_ACTIONS: Record<string, string> = {
  USER_ROLES: '分配用户角色',
  ROLE_PERMISSIONS: '配置角色权限',
  ROLE_CREATE: '新增角色',
  ROLE_UPDATE: '修改角色',
  ROLE_ENABLE: '启用角色',
  ROLE_DISABLE: '禁用角色',
  ROLE_DELETE: '删除角色',
}
export function useAuthorizationAudit() {
  const query = reactive<AuthorizationAuditQuery>({ page: 1, size: 20 })
  const rows = ref<AuthorizationAuditVO[]>([])
  const total = ref(0)
  const loading = ref(false)
  const selected = ref<AuthorizationAuditVO>()
  const error = ref('')
  let sequence = 0
  async function load(reset = false) {
    if (reset) query.page = 1
    const current = ++sequence
    loading.value = true
    error.value = ''
    try {
      const response = await listAuthorizationAudits({ ...query })
      if (current === sequence) {
        rows.value = response.data.records
        total.value = response.data.total
      }
    } catch (failure) {
      if (current === sequence) {
        error.value = failure instanceof Error ? failure.message : '加载失败'
        ElMessage.error(error.value)
      }
    } finally {
      if (current === sequence) loading.value = false
    }
  }
  function pretty(value: string) {
    try {
      return JSON.stringify(JSON.parse(value), null, 2)
    } catch {
      return value
    }
  }
  onMounted(() => {
    void load()
  })
  return { query, rows, total, loading, selected, error, load, pretty }
}
