<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useRequirementDetail } from '@/modules/requirement/composables/useRequirementDetail';
import {
  REQUIREMENT_STATUSES,
  REQUIREMENT_TYPES,
  REQUIREMENT_ACTIONS,
  CONTENT_FIELDS,
  statusType,
} from '@/modules/requirement/constants/requirement';
import RequirementActionDialog from '@/modules/requirement/components/RequirementActionDialog.vue';
const route = useRoute();
const router = useRouter();
const admin = route.path.startsWith('/admin/');
const base = admin ? '/admin/dashboard/requirements' : '/requirements';
const {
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
} = useRequirementDetail(admin);
const item = computed(() => detail.value?.requirement);
const actions = computed(() => detail.value?.actions.filter((action) => !['draft', 'publish'].includes(action)) ?? []);
const tab = ref('content');
const records = computed(() => detail.value?.records.filter((record) => (tab.value === 'comments' ? record.kind === 'COMMENT' : true)) ?? []);
</script>
<template>
  <section class="requirement-detail" :class="{ 'requirement-detail--front': !admin }" v-loading="busy">
    <el-button text @click="router.push(base)">← 返回工单列表</el-button><el-button text :disabled="busy" @click="load">刷新工单</el-button>
    <el-alert v-if="error" :title="error" type="error" :closable="false"><el-button @click="load">重新加载</el-button></el-alert>
    <template v-if="detail && item">
      <header class="requirement-detail__header">
        <div>
          <small>{{ item.number }} · {{ REQUIREMENT_TYPES[item.type] }}</small>
          <h1>{{ item.title }}</h1>
          <el-tag :type="statusType(item.status)">{{ REQUIREMENT_STATUSES[item.status] }}</el-tag> <el-tag type="info">{{ item.priority }}</el-tag>
        </div>
        <div class="requirement-detail__actions">
          <el-button v-if="detail.actions.includes('draft')" @click="edit">整理需求{{ detail.draft ? '（有草稿）' : '' }}</el-button
          ><el-button
            v-for="action in actions"
            :key="action"
            :type="['confirm', 'accept', 'deliver'].includes(action) ? 'primary' : 'default'"
            :disabled="busy"
            @click="openAction(action)"
            >{{ REQUIREMENT_ACTIONS[action] }}</el-button
          >
        </div>
      </header>
      <el-alert v-if="item.status === 'CONFIRMING'" title="当前版本等待提出人确认，确认前不能继续开发流转。" type="warning" :closable="false" />
      <div class="requirement-detail__layout">
        <main class="requirement-detail__main">
          <el-tabs v-model="tab">
            <el-tab-pane label="需求内容" name="content">
              <section class="requirement-detail__section">
                <h2>原始需求 <el-tag v-if="item.source === 'ORAL'" type="info">口头登记</el-tag></h2>
                <p class="requirement-detail__text">{{ item.originalDescription }}</p>
                <p v-if="item.registrationReason">登记说明：{{ item.registrationReason }}</p>
                <small>提出人 {{ item.requesterName }} · 登记账号 #{{ item.registrarId }} · {{ item.createTime }}</small>
              </section>
              <section class="requirement-detail__section">
                <h2>正式需求</h2>
                <template v-if="viewedVersion"
                  ><el-tag>v{{ viewedVersion.versionNumber }}</el-tag>
                  <el-tag :type="item.confirmedVersion === viewedVersion.versionNumber ? 'success' : 'warning'">{{
                    item.confirmedVersion === viewedVersion.versionNumber ? '已确认' : '未确认或历史版本'
                  }}</el-tag>
                  <h3>{{ viewedVersion.title }}</h3>
                  <template v-for="field in CONTENT_FIELDS" :key="field.key"
                    ><h4>{{ field.label }}</h4>
                    <p class="requirement-detail__text">{{ viewedVersion[field.key] || '暂未补充' }}</p></template
                  ></template
                >
                <el-empty v-else description="管理员尚未发布正式需求" :image-size="60" />
              </section>
              <section class="requirement-detail__section">
                <h2>开发记录</h2>
                <el-progress :percentage="item.progress" />
                <p>预计工作量：{{ item.estimatedDays ?? '待评估' }} {{ item.estimatedDays ? '人日' : '' }}</p>
                <article v-for="record in detail.records.filter((record) => record.kind === 'DEVELOPMENT')" :key="record.id">
                  <strong>{{ REQUIREMENT_ACTIONS[record.action] }}</strong> · {{ record.operatorName }} · {{ record.createTime }}
                  <p class="requirement-detail__text">{{ record.content }}</p>
                  <small>{{ record.afterValue }}</small>
                </article>
              </section>
              <section class="requirement-detail__section">
                <h2>验收记录</h2>
                <p v-if="!detail.records.some((record) => record.kind === 'ACCEPTANCE')">暂无验收记录</p>
                <article v-for="record in detail.records.filter((record) => record.kind === 'ACCEPTANCE')" :key="record.id">
                  <el-tag :type="record.action === 'accept' ? 'success' : 'danger'">{{ REQUIREMENT_ACTIONS[record.action] }}</el-tag> v{{
                    record.versionNumber
                  }}
                  · {{ record.operatorName }} · {{ record.createTime }}
                  <p class="requirement-detail__text">{{ record.content }}</p>
                </article>
              </section>
            </el-tab-pane>
            <el-tab-pane label="沟通记录" name="comments" />
            <el-tab-pane label="版本与操作记录" name="history" />
          </el-tabs>
          <section v-if="tab === 'history'" class="requirement-detail__section">
            <h2>历史版本与字段差异</h2>
            <el-select v-model="selectedVersion" placeholder="选择历史版本"
              ><el-option
                v-for="version in detail.versions"
                :key="version.id"
                :value="version.versionNumber"
                :label="`v${version.versionNumber} · ${version.updateTime}`"
            /></el-select>
            <template v-if="viewedVersion"
              ><p>发布账号 #{{ viewedVersion.updateBy }} · {{ viewedVersion.updateTime }} · {{ viewedVersion.reason || '首次发布' }}</p>
              <p v-if="previousVersion">对比 v{{ previousVersion.versionNumber }} → v{{ viewedVersion.versionNumber }}</p>
              <h3>标题</h3>
              <del v-if="previousVersion && previousVersion.title !== viewedVersion.title">{{ previousVersion.title }}</del>
              <p>{{ viewedVersion.title }}</p>
              <template v-for="field in CONTENT_FIELDS" :key="field.key"
                ><h4>
                  {{ field.label }}
                  <el-tag v-if="previousVersion && previousVersion[field.key] !== viewedVersion[field.key]" size="small" type="warning"
                    >有变更</el-tag
                  >
                </h4>
                <p
                  v-if="previousVersion && previousVersion[field.key] !== viewedVersion[field.key]"
                  class="requirement-detail__text requirement-detail__old"
                >
                  修改前：{{ previousVersion[field.key] || '空' }}
                </p>
                <p class="requirement-detail__text">{{ viewedVersion[field.key] || '暂未补充' }}</p></template
              ></template
            >
          </section>
          <section v-if="tab !== 'content'" class="requirement-detail__section">
            <h2>{{ tab === 'comments' ? '讨论与补充说明' : '操作时间线' }}</h2>
            <el-button v-if="detail.actions.includes('comment')" @click="openAction('comment')">发表评论</el-button
            ><el-empty v-if="!records.length" description="暂无记录" :image-size="60" /><el-timeline
              ><el-timeline-item v-for="record in records" :key="record.id" :timestamp="record.createTime"
                ><strong>{{ record.operatorName }} · {{ REQUIREMENT_ACTIONS[record.action] }}</strong
                ><span v-if="record.versionNumber"> · v{{ record.versionNumber }}</span>
                <p class="requirement-detail__text">{{ record.content }}</p>
                <small v-if="record.beforeValue !== record.afterValue"
                  >{{ REQUIREMENT_STATUSES[record.beforeValue as keyof typeof REQUIREMENT_STATUSES] || record.beforeValue }} →
                  {{ REQUIREMENT_STATUSES[record.afterValue as keyof typeof REQUIREMENT_STATUSES] || record.afterValue }}</small
                >
                <div v-for="file in detail.attachments.filter((file) => file.recordId === record.id)" :key="file.id">
                  <el-button link type="primary" @click="download(file.id)">{{ file.fileName }}</el-button>
                </div></el-timeline-item
              ></el-timeline
            >
          </section>
        </main>
        <aside class="requirement-detail__aside">
          <h3>基础信息与排期</h3>
          <dl>
            <dt>提出人</dt>
            <dd>{{ item.requesterName }}</dd>
            <dt>需求负责人</dt>
            <dd>{{ item.ownerName || '待分配' }}</dd>
            <dt>开发负责人</dt>
            <dd>{{ item.developerName || '待分配' }}</dd>
            <dt>业务期望完成</dt>
            <dd>{{ item.expectedDate || '未指定' }}</dd>
            <dt>计划开始 / 完成</dt>
            <dd>{{ item.plannedStart || '待排期' }} / {{ item.plannedEnd || '待排期' }}</dd>
            <dt>实际开始 / 完成</dt>
            <dd>{{ item.actualStart || '未开始' }} / {{ item.actualEnd || '未完成' }}</dd>
            <dt>更新时间</dt>
            <dd>{{ item.updateTime }}</dd>
          </dl>
          <h3>相关附件</h3>
          <p v-if="!detail.attachments.length">暂无附件</p>
          <div v-for="file in detail.attachments" :key="file.id">
            <el-button link type="primary" @click="download(file.id)">{{ file.fileName }} ({{ Math.ceil(file.fileSize / 1024) }}KB)</el-button>
          </div>
        </aside>
      </div>
      <el-drawer v-model="editing" title="整理正式需求" size="min(760px, 95vw)" :close-on-click-modal="!busy" :show-close="!busy">
        <el-alert
          title="保存草稿不会改变正式版本。发布后将等待提出人确认；已确认需求发生正文或标题变更时必须重新确认。"
          type="info"
          :closable="false"
        />
        <el-form label-position="top" :disabled="busy" @submit.prevent="saveContent(false)"
          ><el-form-item label="正式标题" required><el-input v-model="editor.title" maxlength="200" /></el-form-item
          ><el-form-item
            v-for="field in CONTENT_FIELDS"
            :key="field.key"
            :label="field.label"
            :required="['features', 'acceptance'].includes(field.key)"
            ><el-input v-model="editor[field.key]" type="textarea" :rows="3" maxlength="20000" /></el-form-item
          ><el-form-item label="发布 / 变更原因"><el-input v-model="editor.reason" type="textarea" maxlength="2000" /></el-form-item
          ><el-button native-type="submit" :loading="busy">保存草稿</el-button
          ><el-button type="primary" :loading="busy" @click="saveContent(true)">发布并发起确认</el-button></el-form
        >
      </el-drawer>
      <RequirementActionDialog
        :action="dialogAction"
        :admin="admin"
        :busy="busy"
        :form="actionForm"
        @close="dialogAction = ''"
        @submit-action="submitAction"
      />
    </template>
  </section>
</template>
<style scoped lang="scss">
.requirement-detail {
  max-width: 1500px;
  margin: 0 auto;
  padding: 24px;
  color: var(--color-text);
  &--front {
    margin-top: calc(var(--site-header-height) + 24px);
  }
  &__header {
    display: flex;
    justify-content: space-between;
    gap: 24px;
    padding: 16px 0 24px;
    h1 {
      margin: 8px 0;
      font-size: 26px;
    }
    small {
      color: var(--color-muted-foreground);
    }
  }
  &__actions {
    display: flex;
    flex-wrap: wrap;
    align-content: flex-start;
    justify-content: flex-end;
    gap: 8px;
    max-width: 600px;
    .el-button {
      margin: 0;
    }
  }
  &__layout {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 300px;
    gap: 24px;
    margin-top: 20px;
  }
  &__main {
    min-width: 0;
  }
  &__aside,
  &__section {
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-sm);
    padding: 20px;
    margin-bottom: 16px;
  }
  &__aside {
    align-self: start;
    overflow-wrap: anywhere;
    dt {
      color: var(--color-muted-foreground);
      font-size: 12px;
    }
    dd {
      margin: 0 0 16px;
    }
    .el-button {
      white-space: normal;
      height: auto;
      text-align: left;
    }
  }
  &__section {
    h2 {
      margin-top: 0;
      font-size: 18px;
    }
    h4 {
      margin-bottom: 8px;
    }
    article {
      padding: 12px 0;
      border-bottom: 1px solid var(--color-border);
    }
    .el-timeline {
      margin-top: 24px;
    }
  }
  &__text {
    white-space: pre-wrap;
    overflow-wrap: anywhere;
  }
  &__old {
    color: var(--color-muted-foreground);
    text-decoration: line-through;
  }
  @media (max-width: 900px) {
    &__layout {
      grid-template-columns: 1fr;
    }
    &__aside {
      grid-row: 1;
    }
    &__header {
      flex-direction: column;
    }
    &__actions {
      justify-content: flex-start;
    }
  }
}
</style>
