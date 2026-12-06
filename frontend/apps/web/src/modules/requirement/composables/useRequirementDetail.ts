import { computed, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { requirementApi } from '@/modules/requirement/api/requirement'
import { CONTENT_FIELDS, emptyContent, errorText } from '@/modules/requirement/constants/requirement'
import type { RequirementActionDTO, RequirementDetailVO } from '@/modules/requirement/types/requirement'
export function useRequirementDetail(admin: boolean) {
  const route = useRoute()
  const id = computed(() => String(route.params.id))
  const detail = ref<RequirementDetailVO>()
  const busy = ref(false)
  const error = ref('')
  const editor = reactive(emptyContent())
  const editing = ref(false)
  const dialogAction = ref('')
  const actionForm = reactive<RequirementActionDTO>({ revision: 0, content: '', attachmentIds: [] })
  const selectedVersion = ref<number>()
  let sequence = 0
  const viewedVersion = computed(() => detail.value?.versions.find((v) => v.versionNumber === selectedVersion.value) ?? detail.value?.versions[0])
  const previousVersion = computed(() => detail.value?.versions.find((v) => v.versionNumber === (viewedVersion.value?.versionNumber ?? 0) - 1))
  async function load() {
    const current = ++sequence
    busy.value = true
    error.value = ''
    try {
      const response = await requirementApi.detail(admin, id.value)
      if (current !== sequence) return
      detail.value = response.data
      selectedVersion.value = response.data.requirement.publishedVersion
    } catch (failure) {
      if (current === sequence) {
        error.value = errorText(failure)
        detail.value = undefined
      }
    } finally {
      if (current === sequence) busy.value = false
    }
  }
  function edit() {
    const source = detail.value?.draft ?? detail.value?.versions[0]
    Object.assign(editor, emptyContent(), {
      title: source?.title ?? detail.value?.requirement.title ?? '',
      revision: detail.value?.requirement.revision ?? 0,
      reason: detail.value?.draft?.reason ?? '',
    })
    for (const field of CONTENT_FIELDS) editor[field.key] = source?.[field.key] ?? ''
    editing.value = true
  }
  async function saveContent(publish: boolean) {
    if (busy.value) return
    busy.value = true
    try {
      await requirementApi.content(id.value, { ...editor }, publish)
      editing.value = false
      ElMessage.success(publish ? '已发布，等待提出人确认' : '草稿已保存')
      await load()
    } catch (failure) {
      ElMessage.error(errorText(failure))
    } finally {
      busy.value = false
    }
  }
  function openAction(action: string) {
    const item = detail.value?.requirement
    if (!item) return
    for (const key of Object.keys(actionForm)) delete actionForm[key as keyof RequirementActionDTO]
    Object.assign(actionForm, {
      revision: item.revision,
      versionNumber: item.publishedVersion,
      content: '',
      priority: item.priority,
      ownerId: item.ownerId,
      developerId: item.developerId,
      estimatedDays: item.estimatedDays,
      progress: item.progress,
      plannedStart: item.plannedStart,
      plannedEnd: item.plannedEnd,
      attachmentIds: [],
    })
    dialogAction.value = action
  }
  async function submitAction() {
    if (busy.value) return
    busy.value = true
    try {
      await requirementApi.action(admin, id.value, dialogAction.value, { ...actionForm })
      dialogAction.value = ''
      ElMessage.success('操作成功')
      await load()
    } catch (failure) {
      ElMessage.error(errorText(failure))
    } finally {
      busy.value = false
    }
  }
  async function download(fileId: number) {
    try {
      const response = await requirementApi.download(admin, id.value, fileId)
      window.open(response.data, '_blank', 'noopener,noreferrer')
    } catch (failure) {
      ElMessage.error(errorText(failure))
    }
  }
  watch(
    id,
    () => {
      editing.value = false
      dialogAction.value = ''
      detail.value = undefined
      void load()
    },
    { immediate: true },
  )
  return {
    detail,
    busy,
    error,
    load,
    editor,
    editing,
    edit,
    saveContent,
    dialogAction,
    actionForm,
    openAction,
    submitAction,
    selectedVersion,
    viewedVersion,
    previousVersion,
    download,
  }
}
