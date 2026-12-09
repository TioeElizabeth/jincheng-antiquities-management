# 晋城古名物管理系统维护约定

## 工作流

从最新上游 `main` 新建分支。阅读 `README.md` 和 `docs/menu.md` 后按需求修改。按业务阶段提交，通过 Pull Request 交由所有者审核合并。不要开启自动合并，不要直接推送主分支。

## 主要目录

| 路径 | 维护内容 |
| --- | --- |
| `backend/src/main/java/cn/jincheng/common` | 统一响应、分页、异常和 OpenAPI |
| `security`、`system`（同一 Java 根包） | Spring Security、Redis 会话、MyBatis 系统数据、RBAC 和审计 |
| `heritage/controller`、`heritage/service`、`heritage/dal` | 档案、目录、产权、资源、隐患、组织和工作台 |
| `backend/src/main/resources/db/migration` | Flyway 有序迁移 |
| `frontend/src` | Vue 路由、Pinia 会话、权限菜单、页面及共享组件 |
| `scripts`、`verification` | 初始化、演示数据、双实例、业务和浏览器验收 |

## 实现与验证

- Java 17，保持请求 VO 与持久化模型分离。控制器校验请求，服务负责事务、记录归属和合法状态转换。SQL 使用绑定参数，动态排序和表名使用服务端常量。中文注释应说明业务约束、事务或授权理由。
- 调整权限时，在新迁移中登记权限码及默认角色映射，同步修改后端校验、前端菜单/按钮及 README。权限依据取自服务端身份。校验自审、同一人复核、自行提权、旧令牌和跨实例访问。
- 账号安全变更递增用户版本，角色授权与角色版本递增同事务提交。Redis 缓存键包含版本。有已发布数据库的迁移须新增版本文件，禁止原地改历史迁移。
- 原型的整个视频对接分组不在本期范围内。演示脚本使用虚构数据，独立于生产迁移。不得提交 `.env`、客户数据、构建目录或来源不明的资源。
- 在根目录运行 `mvn -B -f backend/pom.xml verify`。在 `frontend` 运行 `npm ci`、`npm run check`、`npm run build`。
- 首次运行 `node scripts/init-env.mjs`、`docker compose --profile cluster up -d --build`。在独立测试库依次运行 `node scripts/import-demo.mjs`、`node --env-file=.env scripts/verify-cluster.mjs`、`node --env-file=.env scripts/verify-workflows.mjs`。浏览器验收见 README。
- 提交前检查 `git diff --check` 和文件清单。使用 `feat`、`fix`、`test`、`docs` 等提交前缀。验证结果按实际记录，列出环境限制。

- 三维渲染代码在 `frontend/src/three` 和三维组件。修改演示建筑后用 `node scripts/build-model.mjs` 重建 GLB，保持生成器与产物同步。改变地图数据前同步更新来源及许可。
- 代码使用 UTF-8、LF，Java 使用 Google Java Format 1.22.0，Vue、TypeScript 使用仓库锁定的 Prettier。前端运行 `npm run format:check`。
- 早期私有 V5 的升级见 `docs/upgrade-preview.md`。禁止在现网直接执行验收脚本或通用 Flyway repair。
