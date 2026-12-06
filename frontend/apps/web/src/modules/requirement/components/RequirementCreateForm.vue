<script setup lang="ts">
import { ref } from 'vue'
import { useRequirementCreate } from '@/modules/requirement/composables/useRequirementCreate'
import { REQUIREMENT_TYPES } from '@/modules/requirement/constants/requirement'
import RequirementMemberSelect from '@/modules/requirement/components/RequirementMemberSelect.vue'
import RequirementFileUpload from '@/modules/requirement/components/RequirementFileUpload.vue'
const props = defineProps<{ admin: boolean }>()
const emit = defineEmits<{ 'created-success': [id: number] }>()
const uploading = ref(false)
const { form, busy, submit } = useRequirementCreate(props.admin, (id) => emit('created-success', id))
</script>
<template>
  <el-form :model="form" label-position="top" :disabled="busy" @submit.prevent="submit">
    <el-form-item label="需求标题" required
      ><el-input v-model="form.title" maxlength="200" show-word-limit placeholder="用一句话描述你希望解决的问题"
    /></el-form-item>
    <el-form-item label="需求类型"
      ><el-select v-model="form.type"><el-option v-for="(label, value) in REQUIREMENT_TYPES" :key="value" :label="label" :value="value" /></el-select
    ></el-form-item>
    <el-form-item v-if="admin" label="需求提出人" required><RequirementMemberSelect v-model="form.requesterId" /></el-form-item>
    <el-form-item label="原始需求描述" required
      ><el-input
        v-model="form.description"
        type="textarea"
        :rows="8"
        maxlength="20000"
        show-word-limit
        placeholder="当前遇到了什么问题？希望达到什么效果？无需填写技术方案。"
    /></el-form-item>
    <el-form-item label="期望完成日期"
      ><el-date-picker v-model="form.expectedDate" type="date" value-format="YYYY-MM-DD" clearable /><span class="requirement-create__hint"
        >业务期望日期，开发计划会在评估后另行确定。</span
      ></el-form-item
    >
    <template v-if="admin">
      <el-form-item label="口头需求"><el-switch v-model="form.oral" /></el-form-item>
      <template v-if="form.oral">
        <el-form-item label="登记来源与补录原因" required
          ><el-input v-model="form.registrationReason" type="textarea" maxlength="2000"
        /></el-form-item>
        <el-form-item label="补录实际开始时间"
          ><el-date-picker v-model="form.actualStart" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
        /></el-form-item>
      </template>
    </template>
    <el-form-item label="相关附件"
      ><RequirementFileUpload v-model="form.attachmentIds" :admin="admin" :disabled="busy" @uploading-change="uploading = $event"
    /></el-form-item>
    <el-alert title="提交后原始描述会永久保留，后续可在工单内补充说明。" type="info" :closable="false" />
    <el-button class="requirement-create__submit" native-type="submit" type="primary" :loading="busy" :disabled="uploading">提交需求</el-button>
  </el-form>
</template>
<style scoped lang="scss">
.requirement-create {
  &__hint {
    color: var(--color-muted-foreground);
    margin-left: 12px;
  }
  &__submit {
    margin-top: 24px;
  }
}
</style>
