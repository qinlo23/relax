# 前端编码规范

| 属性     | 值         |
| -------- | ---------- |
| 状态     | 已批准     |
| 负责人   | 仓库 Owner |
| 创建时间 | 2026-12-24 |
| 更新时间 | 2026-12-24 |
| 适用版本 | 全部       |

## 1. 背景与目标

本文档汇总前端 Vue 3 + TypeScript 的命名、代码放置、组件、API 与工程化约定。详细规则以 `.agents/skills/` 下 SKILL 为准，本文档提供速查与项目实际差异。

## 2. 命名速查

| 对象          | 风格                     | 示例                              |
| ------------- | ------------------------ | --------------------------------- |
| 页面          | PascalCase + `Page` 后缀 | `BlogListPage.vue`                |
| 组件          | PascalCase               | `BlogCard.vue`                    |
| Composable    | camelCase + `use` 前缀   | `useBlogList.ts`                  |
| Store         | dot.case + `.store` 后缀 | `priceItem.store.ts`              |
| 目录/普通文件 | kebab-case               | `user-profile/`、`format-date.ts` |
| 变量/函数     | camelCase                | `getUserInfo`、`isLoading`        |
| 常量          | UPPER_SNAKE_CASE         | `MAX_PAGE_SIZE`                   |
| 类型/接口     | PascalCase               | `UserInfo`、`ArticleVO`           |
| CSS 类        | BEM                      | `blog-card__title--featured`      |

## 3. 代码放置规则（强制）

- 新增业务代码只放 `apps/web/src/modules/<feature>/`。
- 框架级能力只放 `apps/web/src/core/`。
- 跨模块复用（至少两个模块使用）放 `apps/web/src/shared/`。
- 禁止新增全局 `views/`、`components/`、`api/` 等按层目录。

## 4. 页面与逻辑分离

- 页面组件只做展示与协调，业务逻辑进 `composables/`、`store/` 或 `services/`。
- 网络请求必须走 `api/` 层（经 `core/http` 的 Axios 实例），禁止在组件中直接调用 Axios。

## 5. 组件规范

- 使用 `<script setup lang="ts">`，Props 用类型定义 + `withDefaults`，Emits 用类型声明。
- Props 用 camelCase，模板中自动转 kebab-case；布尔 Props 用 `is/has/can` 前缀。
- 组件样式必须 `scoped`，SCSS 使用 BEM 命名。

## 6. TypeScript 规范

- 禁止 `any`，优先 `unknown` 或具体类型；禁止 `@ts-ignore`，用 `@ts-expect-error`。
- 对象形状用 `interface`，联合/工具类型用 `type`；类型导入用 `import type`。
- 入参类型用 `*DTO`，展示类型用 `*VO`，放模块 `types/` 下。

## 7. 导入顺序与路径

- 顺序：Vue 核心 → 第三方库 → 类型导入 → 项目内模块。
- 使用 `@/` 别名，禁止相对路径回溯 `../../../`。
- 优先从模块 `index.ts` 入口导入。

## 8. 工程化

- 包管理 pnpm，只维护根 `pnpm-lock.yaml`；内部依赖用 `workspace:*`。
- 类型检查 `pnpm type-check`（vue-tsc），构建 `pnpm build`（类型检查 + vite build）。
- `auto-imports.d.ts`、`components.d.ts` 由 unplugin 自动生成，不提交、不手改。
- 环境变量用 `import.meta.env.VITE_*`，类型声明在 `src/core/config/env.d.ts`。

## 9. 相关文档

- [naming-convention](../../.agents/skills/naming-convention/SKILL.md)
- [project-structure](../../.agents/skills/project-structure/SKILL.md)
- [component-guide](../../.agents/skills/component-guide/SKILL.md)
- [typescript-guide](../../.agents/skills/typescript-guide/SKILL.md)
- [api-guide](../../.agents/skills/api-guide/SKILL.md)
- [code-style](../../.agents/skills/code-style/SKILL.md)
- [engineering-toolchain](../../.agents/skills/engineering-toolchain/SKILL.md)
- [git-workflow](../../.agents/skills/git-workflow/SKILL.md)
