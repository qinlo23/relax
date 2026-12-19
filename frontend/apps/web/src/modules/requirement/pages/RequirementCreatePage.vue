<script setup lang="ts">
import { useRouter } from 'vue-router';
import RequirementCreateForm from '@/modules/requirement/components/RequirementCreateForm.vue';
const router = useRouter();
</script>
<template>
  <section class="requirement-create-page">
    <el-button text @click="router.push('/requirements')">← 我的工单</el-button>
    <h1>提交需求</h1>
    <p>描述业务诉求，处理进展将在这里持续更新。</p>
    <RequirementCreateForm :admin="false" @created-success="router.push(`/requirements/${$event}`)" />
  </section>
</template>
<style scoped lang="scss">
.requirement-create-page {
  max-width: 800px;
  margin: calc(var(--site-header-height) + 32px) auto 32px;
  padding: 24px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-surface);
  color: var(--color-text);
  p {
    color: var(--color-muted-foreground);
  }
}
</style>
