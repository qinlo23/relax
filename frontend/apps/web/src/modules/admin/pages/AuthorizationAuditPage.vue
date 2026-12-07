<script setup lang="ts">
import AdminPageHeader from '@/modules/admin/components/AdminPageHeader.vue';
import { AUDIT_ACTIONS, useAuthorizationAudit } from '@/modules/admin/composables/useAuthorizationAudit';
import type { AuthorizationAuditVO } from '@/modules/admin/types/authorization-audit';
const { query, rows, total, loading, selected, error, load, pretty } = useAuthorizationAudit();
</script>
<template>
  <section class="authorization-audit">
    <AdminPageHeader title="授权审计" subtitle="查看角色与权限的成功变更，记录不可修改或删除" />
    <el-form inline class="authorization-audit__filters" @submit.prevent="load(true)">
      <el-form-item label="操作人编号"><el-input-number v-model="query.operatorId" :min="1" :controls="false" :precision="0" /></el-form-item>
      <el-form-item label="操作类型"
        ><el-select v-model="query.action" clearable placeholder="全部操作"
          ><el-option v-for="(label, value) in AUDIT_ACTIONS" :key="value" :value="value" :label="label" /></el-select
      ></el-form-item>
      <el-form-item label="目标类型"
        ><el-select v-model="query.targetType" clearable placeholder="全部目标"
          ><el-option value="USER" label="用户" /><el-option value="ROLE" label="角色" /></el-select
      ></el-form-item>
      <el-form-item label="目标编号"><el-input-number v-model="query.targetId" :min="1" :controls="false" :precision="0" /></el-form-item>
      <el-form-item label="开始日期"><el-date-picker v-model="query.from" type="date" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item label="结束日期"><el-date-picker v-model="query.to" type="date" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item><el-button native-type="submit" type="primary" :loading="loading">查询</el-button></el-form-item>
    </el-form>
    <el-alert v-if="error" type="error" :title="error" :closable="false" />
    <el-table v-loading="loading" :data="rows" empty-text="暂无授权变更记录">
      <el-table-column prop="id" label="编号" width="90" />
      <el-table-column prop="createTime" label="操作时间" min-width="180" />
      <el-table-column label="操作人" min-width="160"
        ><template #default="{ row }"
          >{{ row.operatorName || '系统 / 注册流程' }}<span v-if="row.operatorId"> #{{ row.operatorId }}</span></template
        ></el-table-column
      >
      <el-table-column label="操作类型" min-width="140"
        ><template #default="{ row }">{{ AUDIT_ACTIONS[row.action] || row.action }}</template></el-table-column
      >
      <el-table-column label="目标" min-width="130"
        ><template #default="{ row }">{{ row.targetType === 'USER' ? '用户' : '角色' }} #{{ row.targetId }}</template></el-table-column
      >
      <el-table-column prop="traceId" label="追踪编号" min-width="170" show-overflow-tooltip />
      <el-table-column label="变更内容" width="110"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="selected = row as AuthorizationAuditVO">查看差异</el-button></template
        ></el-table-column
      >
    </el-table>
    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :page-sizes="[20, 50, 100]"
      :total="total"
      layout="total, sizes, prev, pager, next"
      @current-change="load()"
      @size-change="load(true)"
    />
    <el-dialog :model-value="Boolean(selected)" title="授权变更详情" width="min(900px, 95vw)" @close="selected = undefined">
      <template v-if="selected"
        ><p>{{ AUDIT_ACTIONS[selected.action] }} · {{ selected.operatorName || '系统' }} · {{ selected.createTime }}</p>
        <div class="authorization-audit__diff">
          <section>
            <h3>修改前</h3>
            <pre>{{ pretty(selected.beforeValue) }}</pre>
          </section>
          <section>
            <h3>修改后</h3>
            <pre>{{ pretty(selected.afterValue) }}</pre>
          </section>
        </div>
      </template>
    </el-dialog>
  </section>
</template>
<style scoped lang="scss">
.authorization-audit {
  color: var(--color-text);
  &__filters {
    margin: 24px 0;
    .el-select {
      width: 160px;
    }
  }
  &__diff {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 20px;
    section {
      min-width: 0;
    }
    pre {
      padding: 16px;
      white-space: pre-wrap;
      overflow-wrap: anywhere;
      background: var(--color-surface-soft);
      border: 1px solid var(--color-border);
      border-radius: var(--radius-ui);
    }
  }
  .el-pagination {
    margin-top: 24px;
    overflow: auto;
  }
  @media (max-width: 760px) {
    &__diff {
      grid-template-columns: 1fr;
    }
  }
}
</style>
