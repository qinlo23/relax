import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { requirementApi } from '@/modules/requirement/api/requirement'
import { errorText } from '@/modules/requirement/constants/requirement'
import type { RequirementQueryDTO, RequirementVO } from '@/modules/requirement/types/requirement'
export function useRequirementList(admin: boolean) {
  const query = reactive<RequirementQueryDTO>({
    page: 1,
    size: 20,
    keyword: '',
    status: '',
    type: '',
    priority: '',
    sort: 'updateTime',
    direction: 'desc',
    todo: false,
  })
  const rows = ref<RequirementVO[]>([])
  const total = ref(0)
  const statistics = ref<Record<string, number>>({})
  const busy = ref(false)
  const error = ref('')
  let sequence = 0
  async function load(reset = false) {
    if (reset) query.page = 1
    const current = ++sequence
    busy.value = true
    error.value = ''
    const results = await Promise.allSettled([requirementApi.list(admin, { ...query }), requirementApi.statistics(admin)])
    if (current !== sequence) return
    const [list, stats] = results
    if (list.status === 'fulfilled') {
      rows.value = list.value.data.records
      total.value = list.value.data.total
    } else {
      error.value = errorText(list.reason)
      ElMessage.error(error.value)
    }
    if (stats.status === 'fulfilled') statistics.value = stats.value.data
    else {
      error.value = errorText(stats.reason)
      ElMessage.error(error.value)
    }
    busy.value = false
  }
  function filterStatus(status: string) {
    query.status = query.status === status ? '' : status
    void load(true)
  }
  onMounted(() => {
    void load()
  })
  return { query, rows, total, statistics, busy, error, load, filterStatus }
}
