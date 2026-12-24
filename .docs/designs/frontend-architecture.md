# 前端架构设计

| 属性     | 值         |
| -------- | ---------- |
| 状态     | 已批准     |
| 负责人   | 仓库 Owner |
| 创建时间 | 2026-12-24 |
| 更新时间 | 2026-12-24 |
| 适用版本 | 全部       |

## 1. 背景与目标

前端（Kite Studio）基于 Vue 3 + TypeScript + Vite，使用 pnpm workspace 管理。本文档说明 monorepo 结构、`apps/web` 内部分层与业务模块组织，供前端开发确定代码落点。

## 2. 技术栈

| 类别   | 技术                                                    |
| ------ | ------------------------------------------------------- |
| 框架   | Vue 3.5（Composition API + `<script setup lang="ts">`） |
| 语言   | TypeScript 6                                            |
| 构建   | Vite 8                                                  |
| UI     | Element Plus 2                                          |
| 状态   | Pinia 4                                                 |
| 路由   | Vue Router 5                                            |
| HTTP   | Axios                                                   |
| 样式   | SCSS + BEM                                              |
| 图表   | ECharts 6 + vue-echarts                                 |
| 包管理 | pnpm 11（Node 22.12+）                                  |

## 3. Monorepo 结构

```text
frontend/
├── apps/
│   └── web/            # 单应用 @kite/web：前台 / 与后台 /admin
├── packages/
│   └── ui/             # 公共样式与主题系统 @kite/ui
├── tsconfig.base.json  # 公共 TS 配置
├── pnpm-workspace.yaml
└── pnpm-lock.yaml
```

`apps/web` 统一提供前台（`/`）与后台（`/admin`），共享构建、路由入口与依赖；`packages/ui` 只保留样式与主题系统，不含业务组件与业务图片。

## 4. apps/web/src 分层

```text
src/
├── core/          # 框架级能力（与业务无关）
│   ├── auth/      # 认证、权限指令
│   ├── http/      # Axios 实例、拦截器、请求封装
│   ├── router/    # 路由与路由模块
│   ├── plugins/   # 插件注册（含 echarts）
│   ├── config/    # 应用配置、env 类型
│   └── composables/
├── shared/        # 跨模块复用（组件、类型、常量、api、静态资源）
├── modules/       # 业务模块
├── layouts/       # 布局骨架（FrontLayout、AdminLayout）
├── App.vue
└── main.ts
```

三层职责与强制边界见 `.agents/skills/project-structure/SKILL.md`。

## 5. 业务模块

`src/modules/` 下共 10 个业务模块：

| 模块        | 职责                                                  |
| ----------- | ----------------------------------------------------- |
| admin       | 后台管理页面（内容、菜单、轮播、角色/用户、授权审计） |
| ai          | AI 聊天                                               |
| auth        | 登录弹窗与表单逻辑（前台弹窗 + 后台登录页共用）       |
| blog        | 个人博客（列表、详情、简历、GitHub 统计）             |
| gallery     | 画廊                                                  |
| home        | 首页（Hero、特性、Spotlight）                         |
| meditation  | 冥想                                                  |
| price       | 价格查询                                              |
| requirement | 需求工单                                              |
| user        | 个人资料与内容管理                                    |

每个模块内部按 `pages/components/api/store/composables/constants/types` 组织，通过 `index.ts` 对外导出。

## 6. 构建与测试

- 构建产物输出到 `dist/web`，Nginx 部署见 `docker/nginx/`。
- 浏览器端权限/功能检查位于 `apps/web/tests/`（Playwright），对预览服务执行模拟 API 检查。

## 7. 变更历史

| 日期       | 内容                       | 负责人 |
| ---------- | -------------------------- | ------ |
| 2026-12-24 | 按当前结构编写前端架构说明 | —      |
