import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { requirementApi } from '@/modules/requirement/api/requirement'
import { errorText } from '@/modules/requirement/constants/requirement'
import type { CreateRequirementDTO } from '@/modules/requirement/types/requirement'
export function useRequirementCreate(admin: boolean, created: (id: number) => void) {
  const form = reactive<CreateRequirementDTO>({ title: '', type: 'FEATURE', description: '', oral: admin, registrationReason: '', attachmentIds: [] })
  const busy = ref(false)
  async function submit() {
    if (busy.value) return
    if (!form.title.trim() || !form.description.trim()) {
      ElMessage.warning('请填写标题和需求描述')
      return
    }
    if (admin && !form.requesterId) {
      ElMessage.warning('请选择需求提出人')
      return
    }
    if (form.oral && !form.registrationReason.trim()) {
      ElMessage.warning('请填写口头登记原因')
      return
    }
    busy.value = true
    try {
      const response = await requirementApi.create(admin, { ...form })
      ElMessage.success('工单已提交')
      created(response.data)
    } catch (error) {
      ElMessage.error(errorText(error))
    } finally {
      busy.value = false
    }
  }
  return { form, busy, submit }
}
