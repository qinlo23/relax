<script setup lang="ts">
import { hasPermission } from '@/core/auth';
import { computed, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useRequirementList } from '@/modules/requirement/composables/useRequirementList';
import { REQUIREMENT_STATUSES, REQUIREMENT_TYPES, statusType } from '@/modules/requirement/constants/requirement';
import RequirementCreateForm from '@/modules/requirement/components/RequirementCreateForm.vue';
import RequirementMemberSelect from '@/modules/requirement/components/RequirementMemberSelect.vue';
const route = useRoute();
const router = useRouter();
const admin = route.path.startsWith('/admin/');
const base = admin ? '/admin/dashboard/requirements' : '/requirements';
const { query, rows, total, statistics, busy, error, load, filterStatus } = useRequirementList(admin);
const creating = ref(false);
const allCount = computed(() => Object.values(statistics.value).reduce((sum, value) => sum + value, 0));
function created(id: number) {
  creating.value = false;
  void router.push(`${base}/${id}`);
}
</script>
<template>
  <section class="requirement-list" :class="{ 'requirement-list--front': !admin }">
    <header class="requirement-list__header">
      <div>
        <h1>{{ admin ? '需求工单工作台' : '我的需求工单' }}</h1>
        <p>从提出到交付，让每一项需求都有记录。</p>
      </div>
      <el-button
        v-if="!admin || hasPermission('requirement:create')"
        type="primary"
        @click="admin ? (creating = true) : router.push('/requirements/new')"
        >{{ admin ? '登记需求' : '提交需求' }}</el-button
      >
    </header>
    <div class="requirement-list__statistics">
      <button type="button" :class="{ 'is-active': !query.status }" @click="filterStatus('')">
        <span>全部</span><strong>{{ allCount }}</strong>
      </button>
      <button
        v-for="(label, status) in REQUIREMENT_STATUSES"
        :key="status"
        type="button"
        :class="{ 'is-active': query.status === status, 'is-pending': ['DRAFT', 'CONFIRMING', 'ACCEPTING'].includes(status) }"
        @click="filterStatus(status)"
      >
        <span>{{ label }}</span
        ><strong>{{ statistics[status] ?? 0 }}</strong>
      </button>
    </div>
    <el-radio-group v-model="query.todo" @change="load(true)"
      ><el-radio-button :value="false">{{ admin ? '全部工单' : '我提出的' }}</el-radio-button
      ><el-radio-button :value="true">{{ admin ? '待我处理' : '待我确认 / 验收' }}</el-radio-button></el-radio-group
    >
    <el-form class="requirement-list__filters" inline @submit.prevent="load(true)">
      <el-form-item><el-input v-model="query.keyword" placeholder="搜索编号或标题" clearable @clear="load(true)" /></el-form-item>
      <el-form-item
        ><el-select v-model="query.status" placeholder="全部状态" clearable
          ><el-option v-for="(label, status) in REQUIREMENT_STATUSES" :key="status" :label="label" :value="status" /></el-select
      ></el-form-item>
      <el-form-item
        ><el-select v-model="query.type" placeholder="全部类型" clearable
          ><el-option v-for="(label, type) in REQUIREMENT_TYPES" :key="type" :label="label" :value="type" /></el-select
      ></el-form-item>
      <template v-if="admin">
        <el-form-item
          ><el-select v-model="query.priority" placeholder="全部优先级" clearable
            ><el-option v-for="value in ['P0', 'P1', 'P2', 'P3']" :key="value" :value="value" /></el-select
        ></el-form-item>
        <el-form-item label="提出人"><RequirementMemberSelect v-model="query.requesterId" /></el-form-item>
        <el-form-item label="需求负责人"><RequirementMemberSelect v-model="query.ownerId" capability="organize" /></el-form-item>
        <el-form-item label="开发负责人"><RequirementMemberSelect v-model="query.developerId" capability="develop" /></el-form-item>
      </template>
      <el-form-item label="创建日期"
        ><el-date-picker v-model="query.from" type="date" value-format="YYYY-MM-DD" placeholder="开始日期"
      /></el-form-item>
      <el-form-item><el-date-picker v-model="query.to" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" /></el-form-item>
      <el-form-item
        ><el-select v-model="query.sort"><el-option label="更新时间" value="updateTime" /><el-option label="创建时间" value="createTime" /></el-select
      ></el-form-item>
      <el-form-item
        ><el-select v-model="query.direction"><el-option label="最新优先" value="desc" /><el-option label="最早优先" value="asc" /></el-select
      ></el-form-item>
      <el-form-item><el-button native-type="submit" :loading="busy">查询</el-button></el-form-item>
    </el-form>
    <el-alert v-if="error" :title="error" type="error" :closable="false" />
    <el-table v-loading="busy" :data="rows" empty-text="暂无符合条件的工单" stripe>
      <el-table-column label="编号 / 标题" min-width="260"
        ><template #default="{ row }"
          ><RouterLink class="requirement-list__link" :to="`${base}/${row.id}`"
            ><small>{{ row.number }}</small
            ><strong>{{ row.title }}</strong></RouterLink
          ></template
        ></el-table-column
      >
      <el-table-column label="类型" width="100"
        ><template #default="{ row }">{{ REQUIREMENT_TYPES[row.type] }}</template></el-table-column
      >
      <el-table-column v-if="admin" prop="requesterName" label="提出人" width="100" />
      <el-table-column prop="priority" label="优先级" width="80" />
      <el-table-column label="状态" width="110"
        ><template #default="{ row }"
          ><el-tag :type="statusType(row.status)">{{ REQUIREMENT_STATUSES[row.status as keyof typeof REQUIREMENT_STATUSES] }}</el-tag></template
        ></el-table-column
      >
      <el-table-column prop="ownerName" label="需求负责人" width="110" />
      <el-table-column v-if="admin" prop="developerName" label="开发负责人" width="110" />
      <el-table-column prop="expectedDate" label="期望完成" width="120" />
      <el-table-column prop="createTime" label="创建时间" min-width="170" />
      <el-table-column prop="updateTime" label="更新时间" min-width="170" />
    </el-table>
    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      @current-change="load()"
      @size-change="load(true)"
    />
    <el-drawer v-model="creating" title="登记需求 / 口头需求" size="min(680px, 95vw)" destroy-on-close
      ><RequirementCreateForm :admin="true" @created-success="created"
    /></el-drawer>
  </section>
</template>
<style scoped lang="scss">
.requirement-list {
  padding: 24px;
  color: var(--color-text);
  max-width: 1680px;
  margin: 0 auto;
  &--front {
    margin-top: calc(var(--site-header-height) + 24px);
  }
  &__header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;
    h1 {
      margin: 0;
      font-size: 26px;
    }
    p {
      color: var(--color-muted-foreground);
    }
  }
  &__statistics {
    display: grid;
    grid-template-columns: repeat(10, minmax(82px, 1fr));
    gap: 8px;
    overflow: auto;
    margin: 20px 0;
    button {
      text-align: left;
      border: 1px solid var(--color-border);
      border-radius: var(--radius-sm);
      background: var(--color-surface);
      color: var(--color-text);
      padding: 12px;
      cursor: pointer;
      span {
        display: block;
        font-size: 12px;
      }
      strong {
        font-size: 24px;
      }
      &.is-active {
        border-color: var(--color-primary);
      }
      &.is-pending span {
        color: var(--color-primary);
      }
    }
  }
  &__filters {
    margin-top: 20px;
    .el-select {
      width: 150px;
    }
  }
  &__link {
    display: flex;
    flex-direction: column;
    text-decoration: none;
    color: var(--color-text);
    small {
      color: var(--color-muted-foreground);
    }
    &:hover strong {
      color: var(--color-primary);
    }
  }
  .el-pagination {
    margin-top: 24px;
    overflow: auto;
  }
  @media (max-width: 760px) {
    padding: 12px;
    &__header h1 {
      font-size: 22px;
    }
    &__statistics {
      grid-template-columns: repeat(10, 90px);
    }
  }
}
</style>
