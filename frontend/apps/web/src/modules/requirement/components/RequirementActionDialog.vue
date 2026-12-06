<script setup lang="ts">
import { ref, watch } from 'vue'
import { REQUIREMENT_ACTIONS } from '@/modules/requirement/constants/requirement'
import type { RequirementActionDTO } from '@/modules/requirement/types/requirement'
import RequirementMemberSelect from '@/modules/requirement/components/RequirementMemberSelect.vue'
import RequirementFileUpload from '@/modules/requirement/components/RequirementFileUpload.vue'
const props = defineProps<{ action: string; admin: boolean; busy: boolean; form: RequirementActionDTO }>()
const emit = defineEmits<{ close: []; 'submit-action': [] }>()
const uploading = ref(false)
watch(
  () => props.action,
  () => {
    uploading.value = false
  },
)
</script>
<template>
  <el-dialog
    :model-value="Boolean(action)"
    :title="REQUIREMENT_ACTIONS[action]"
    width="min(600px, 95vw)"
    :close-on-click-modal="!busy"
    :show-close="!busy"
    @close="emit('close')"
  >
    <el-alert
      v-if="['confirm', 'accept'].includes(action)"
      :title="`本次操作针对正式需求 v${form.versionNumber}，请核对内容${action === 'accept' ? '及交付结果' : ''}后提交。`"
      type="info"
      :closable="false"
    />
    <el-form label-position="top" :disabled="busy" @submit.prevent="emit('submit-action')">
      <template v-if="action === 'metadata'"
        ><el-form-item label="优先级" required
          ><el-select v-model="form.priority"
            ><el-option v-for="value in ['P0', 'P1', 'P2', 'P3']" :key="value" :value="value" /></el-select></el-form-item
        ><el-form-item label="需求负责人" required><RequirementMemberSelect v-model="form.ownerId" capability="organize" /></el-form-item
      ></template>
      <template v-if="action === 'assess'"
        ><el-form-item label="预计工作量（人日）" required
          ><el-input-number v-model="form.estimatedDays" :min="0.01" :max="99999" :precision="2" :step="0.01" /></el-form-item
      ></template>
      <template v-if="action === 'schedule'">
        <el-form-item label="开发负责人" required><RequirementMemberSelect v-model="form.developerId" capability="develop" /></el-form-item>
        <el-form-item label="计划开始日期" required
          ><el-date-picker v-model="form.plannedStart" type="date" value-format="YYYY-MM-DD"
        /></el-form-item>
        <el-form-item label="计划完成日期" required><el-date-picker v-model="form.plannedEnd" type="date" value-format="YYYY-MM-DD" /></el-form-item>
      </template>
      <el-form-item v-if="action === 'progress'" label="开发进度（%）" required><el-slider v-model="form.progress" show-input /></el-form-item>
      <el-form-item v-if="action === 'deliver'" label="实际开发完成时间（留空使用当前时间）"
        ><el-date-picker v-model="form.actualEnd" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
      /></el-form-item>
      <el-form-item
        :label="action === 'assess' ? '评估说明、技术限制及风险' : action === 'deliver' ? '交付说明与验收方法' : '说明 / 原因'"
        :required="!['confirm', 'accept', 'start', 'schedule', 'metadata'].includes(action)"
        ><el-input v-model="form.content" type="textarea" :rows="5" maxlength="20000" show-word-limit
      /></el-form-item>
      <el-form-item label="相关附件"
        ><RequirementFileUpload :key="action" v-model="form.attachmentIds" :admin="admin" :disabled="busy" @uploading-change="uploading = $event"
      /></el-form-item>
      <el-button native-type="submit" type="primary" :loading="busy" :disabled="uploading">{{ REQUIREMENT_ACTIONS[action] }}</el-button>
    </el-form>
  </el-dialog>
</template>
