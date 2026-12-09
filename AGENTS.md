# 晋城古名居管理系统维护约定

从最新上游 `main` 开分支，按功能阶段提交。维护工具与外部贡献者通过 PR 交由仓库所有者审核合并，关闭自动合并。提交前核对 [目录分工](docs/structure.md)、[菜单与业务](docs/menu.md) 和 [运行手册](README.md)。

## 模块与规范

- 根 POM 聚合 `yudao-dependencies`、`yudao-framework`、`yudao-module-system`、`yudao-module-heritage` 和 `yudao-server`。依赖版本在 BOM 统一管理，应用入口在 server。
- 模块内的 controller/admin 校验请求 VO，service 定义服务接口并由同包 Impl 承担事务，dal/mysql 与 dal/dataobject 负责查询与内部持久化投影。SQL 使用绑定参数。中文注释解释事务、授权与业务约束。
- 前端位于 `yudao-ui/yudao-ui-admin-vue3`。页面在 views，接口及类型在 api，通用请求在 config/axios，权限导航在 router，Pinia 状态在 store/modules，公共组件在 components。
- Java 使用 Google Java Format 1.22.0，前端使用项目锁定的 Prettier。提交使用 feat、fix、refactor、test、docs、build 等前缀。检查 `git diff --check`。
- 调整权限时同步维护迁移、后端授权、前端按钮与角色说明。账号安全变更递增用户版本。角色变更在同一事务中写入权限与角色版本。验证自审、同人复核、他人记录、停用与跨实例撤权。
- Flyway 脚本位于 `yudao-server/src/main/resources/db/migration`。发布后的迁移只增不改。早期私有 V5 兼容步骤见 [升级说明](docs/upgrade-preview.md)。
- 原型发布物、私有人员资料、凭据和运行时数据均留在仓库之外。三维模型由 `node script/build-model.mjs` 生成，改变区县数据时同时维护数据署名与许可。

## 启动与验证

```sh
mvn -B verify
cd yudao-ui/yudao-ui-admin-vue3
npm ci
npm run check
npm run format:check
npm run build
cd ../..
node script/init-env.mjs
docker compose --profile cluster up -d --build
node script/import-demo.mjs
node --env-file=.env script/verify-cluster.mjs
node --env-file=.env script/verify-workflows.mjs
cd verification
npm ci
npx playwright install chromium
node --env-file=../.env browser.mjs
```

验收在独立库中运行。演示导入使用 `sql/mysql/demo.sql` 与原创 GLB，保留已有编辑。附带实际执行结果及未验证环境，禁止在生产业务库运行演示或验收脚本。
