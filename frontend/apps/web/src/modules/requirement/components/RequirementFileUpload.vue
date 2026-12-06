<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { requirementApi } from '@/modules/requirement/api/requirement'
import { errorText } from '@/modules/requirement/constants/requirement'
const props = defineProps<{ admin: boolean; disabled?: boolean }>()
const model = defineModel<number[]>({ default: () => [] })
const emit = defineEmits<{ 'uploading-change': [value: boolean] }>()
const names = ref<{ id: number; name: string }[]>([])
const uploading = ref(false)
async function select(event: Event) {
  const input = event.target as HTMLInputElement
  const selected = Array.from(input.files ?? [])
  if (selected.length + model.value.length > 5) {
    ElMessage.warning('每次最多五个附件')
    input.value = ''
    return
  }
  uploading.value = true
  emit('uploading-change', true)
  try {
    for (const file of selected) {
      if (file.size > 10 * 1024 * 1024) throw new Error('单文件不能超过 10MB')
      const result = await requirementApi.upload(props.admin, file)
      model.value = [...model.value, result.data]
      names.value.push({ id: result.data, name: file.name })
    }
  } catch (error) {
    ElMessage.error(errorText(error))
  } finally {
    uploading.value = false
    emit('uploading-change', false)
    input.value = ''
  }
}
function remove(id: number) {
  model.value = model.value.filter((value) => value !== id)
  names.value = names.value.filter((file) => file.id !== id)
}
</script>
<template>
  <div class="requirement-files">
    <input
      aria-label="选择附件"
      type="file"
      multiple
      accept=".png,.jpg,.jpeg,.webp,.pdf,.txt,.docx,.xlsx"
      :disabled="disabled || uploading"
      @change="select"
    />
    <p class="requirement-files__hint">图片、PDF、UTF-8 文本及 Office 文档；最多 5 个，每个不超过 10MB。{{ uploading ? '上传中…' : '' }}</p>
    <el-tag v-for="file in names" :key="file.id" closable :disable-transitions="true" @close="remove(file.id)">{{ file.name }}</el-tag>
  </div>
</template>
<style scoped lang="scss">
.requirement-files {
  width: 100%;
  &__hint {
    color: var(--color-muted-foreground);
    font-size: 12px;
  }
  .el-tag {
    margin: 4px;
  }
}
</style>
