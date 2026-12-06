<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { requirementApi } from '@/modules/requirement/api/requirement'
import { errorText } from '@/modules/requirement/constants/requirement'
import type { RequirementMemberVO } from '@/modules/requirement/types/requirement'
const props = defineProps<{ administrators?: boolean }>()
const model = defineModel<number>()
const options = ref<RequirementMemberVO[]>([])
const loading = ref(false)
let sequence = 0
async function search(keyword = '') {
  const current = ++sequence
  loading.value = true
  try {
    const result = await requirementApi.members(keyword, props.administrators)
    if (current === sequence) options.value = result.data.filter((member) => !props.administrators || member.administrator)
  } catch (error) {
    ElMessage.error(errorText(error))
  } finally {
    if (current === sequence) loading.value = false
  }
}
onMounted(() => {
  void search()
})
</script>
<template>
  <el-select v-model="model" filterable remote clearable :remote-method="search" :loading="loading" placeholder="搜索并选择用户">
    <el-option v-for="member in options" :key="member.id" :label="member.name" :value="member.id" />
  </el-select>
</template>
