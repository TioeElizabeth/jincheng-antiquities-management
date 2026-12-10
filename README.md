# 晋城古名居管理系统

面向古名居保护工作的中文管理后台。工作台汇总档案、已上架资源、未闭环隐患、本人待办和近期操作。业务人员可以登记产权变更、挂接数字资源、审核下载申请，从隐患上报跟踪到整改验收。菜单与原型的逐项对应见 [菜单与功能](docs/menu.md)。

模块、包和前端目录见[工程结构](docs/structure.md)。

## 本地启动

准备 Docker Engine（或 Docker Desktop）、Compose v2 和 Node.js 22。以下命令从仓库根目录执行。

```sh
node script/init-env.mjs
docker compose up -d --build
docker compose logs -f api
```

首次启动会下载镜像和依赖。看到 Spring Boot 启动并完成管理员初始化后，打开 [本地工作台](http://127.0.0.1:8090)。用本机 `.env` 中的 `ADMIN_USERNAME` 和 `ADMIN_PASSWORD` 登录。脚本分别生成数据库 root 密码、应用数据库密码、Redis 密码和首个管理员密码，遇到已有 `.env` 会停止。也可复制 `.env.example`，自行填写独立随机值。

管理员初始化只在用户表为空时运行。各实例通过数据库行锁串行检查，避免同时创建引导账号。首次登录后，可从右上角账号菜单修改密码，并从部署环境移除 `ADMIN_PASSWORD`。既有账号通过用户管理重置密码。

### 导入演示数据

```sh
node script/import-demo.mjs
```

脚本通过 Compose 的 MySQL 容器执行 `sql/mysql/demo.sql`。演示数据含六份 `DEMO-JC-` 档案、一份原创 GLB 院落模型、一份可下载的原创文本、一条隐患、一位虚构文保员以及消息；数据名称带「演示」。重复导入保留已有修改。正式业务库只需运行 Flyway 迁移。

### 角色与业务范围

| 默认角色 | 授权范围 |
| --- | --- |
| 系统管理员 `ADMIN` | 全部业务、用户、角色权限和全站审计。可创建、编辑、停用账号，分配角色、重置他人密码。内建管理员角色受保护。 |
| 业务管理员 `MANAGER` | 跨记录维护档案、分类目录、文保员；发起业务、处理产权及隐患两级审核、审核资源与下载。 |
| 业务录入员 `EDITOR` | 浏览业务数据，创建并编辑本人档案，发起权属变更、隐患上报、本人整改、资源挂接与下载申请。 |
| 只读查看员 `VIEWER` | 浏览档案、分类、上架资源、已生效或闭环事项、组织及统计，管理自己的消息已读状态。 |
| 市文物局文物科科长 `CITY_CHIEF` | 国保、省保事项复核，维护全域档案、目录、组织与数字资源审核。 |
| 县文物局管理科科长 `COUNTY_CHIEF` | 其余保护级别事项复核，维护全域档案、资源与下载审核。 |
| 文化站站长 `STATION_CHIEF` | 产权、隐患及验收初审，可发起变更、上报整改、录入本人档案和申请资源。 |
| 文保员 `GUARDIAN` | 查阅档案、上报本人巡查隐患、填报整改及申请使用资源。 |

每个账号分配一个角色，角色关联多项权限。角色编辑页按菜单、按钮、API 展示权限项。账号及授权管理保留给内建系统管理员；其他权限可以配置到自定义角色。普通用户看到自己的近期操作，具备审计权限的用户可查全站记录。

录入员编辑档案时，服务端核对创建者。更新携带版本号，并发更新返回 409。两级业务审核至少需要一位发起人和两位不同的审核人，发起人不能自审，初审人不能复核自己的决定。产权变更生效与台账回写同事务，原权属被其他业务更改时拒绝覆盖。

隐患提交后，提交人可在「隐患上报」查看状态和待处理岗位。具备文化站初审权限的另一名账号进入「隐患上报审核」，从列表点击「审核」处理。详情按事件先后显示经办人资料。提交人、对应业务审核人和该经办人本人可以查看联系电话。

资源上架后可浏览目录与元数据。申请人凭自己已通过的下载申请获取文件，系统记录下载人和时间。内置系统管理员可以审核本人提交的下载申请，系统会单独记录自审日志。审核人可读取审批所需的原件。单个文件限 4 MiB，文件内容随 MySQL 备份；多个后端共享同一份文件。县级视频对接分组不在本期交付范围内。

## 用户资料、头像与权限边界

用户管理由系统管理员维护，列表和表单包含用户名、姓名、手机、邮箱、性别、所属单位、备注和头像。头像在浏览器端裁切为 160×160 的 JPEG 后随表单提交，保存在 `sys_user.avatar`，无需额外文件服务；服务端限制头像载荷不超过 200000 字符、手机号格式和邮箱格式。

权限按两条路径拆分，互不冲突：

| 操作 | 允许角色 | 说明 |
| --- | --- | --- |
| 创建、编辑、停用账号，分配角色，重置密码 | 仅系统管理员 | 后端同时校验 `system:user:manage` 与管理员角色；编辑他人时不能修改自己 |
| 修改本人姓名、手机、邮箱、性别、单位、备注、头像 | 任意已登录账号 | `PUT /api/auth/profile`，只更新资料字段，不能修改角色、启用状态或密码 |
| 修改密码 | 任意已登录账号 | 原密码校验，成功后撤销全部会话 |
| 查看全站用户列表与审计 | 仅系统管理员 | 普通账号访问用户管理接口返回 403，前端菜单同时隐藏 |

角色或启用状态变化会递增账号版本并撤销旧会话；仅修改姓名、手机、邮箱、头像等资料不会撤销会话。当前登录用户通过 `GET /api/auth/me` 返回头像和资料，右上角账号菜单提供“个人资料”入口。

### 本地演示账号

演示库预置以下账号；角色账号使用独立密码，便于验证分级权限：

| 用户名 | 角色 | 初始密码 |
| --- | --- | --- |
| `admin` | 管理员 | 本机 `.env` 的 `ADMIN_PASSWORD` |
| `city` | 市文物局文物科科长 | `Jincheng@2026` |
| `county` | 县文物局管理科科长 | `Jincheng@2026` |
| `station` | 文化站站长 | `Jincheng@2026` |
| `guardian` | 文保员 | `Jincheng@2026` |

演示账号仅用于本地验收。正式部署后应通过用户管理重置密码，或移除演示数据。

## 档案与产权台账

档案主数据与产权数据分表保存：

- `heritage_archive`：档案编号、名称、分类、区县、位置、保护级别、描述、WGS84 坐标、创建人、版本。
- `heritage_property`：与档案一对一关联的产权单位、产权性质、权属状态、面积，`archive_id` 唯一。

独立的档案管理及分类入口已隐藏。产权台账、产权变更、隐患上报和地图点位以 `heritage_property` 为入口，通过既有外键读取文物编号、名称和坐标。产权变更复核通过后回写产权单位，记录版本同步递增，避免并发覆盖。

工作台保留原有统计及近期动态。资源编目通过目录树与节点卡片查看挂接资源，组织架构显示从名册汇总的区县、单位、文保员与责任点位。资源总览支持刷新、全屏、三维点位与院落模型。

新增档案时：

- 档案编号自动取当前 `JC-` 编号的最大数字加一，三位补零，例如 `JC-010` 之后默认为 `JC-011`，仍可手动修改。
- 古名居名称可直接输入，也可从已有 `heritage_archive.name` 中联想选择。
- 档案页“导出档案”下载 `档案.csv`；产权台账仍下载 `产权台账.csv`。



在“文物可视化 → 文物资源总览”切换“区县分布”和“院落模型”。区县分布读取当前档案的 WGS84 坐标；档案编辑后刷新总览即可显示新位置。缺坐标的记录仍可在档案列表查询。地图支持旋转、缩放、点选，也可使用键盘选择档案。底图保留 2017 年的来源时间。

松风院是为演示制作的虚构院落。其 211 个节点包含正房、东西厢房、门房、柱础、木窗、屋脊与铺地；未使用实地测绘数据。公开演示模型可直接下载。业务系统内的资源文件按提交、审核与申请授权流程分发。运行 `node script/build-model.mjs` 可按相同参数重建 GLB。[模型文件](yudao-ui/yudao-ui-admin-vue3/public/models/courtyard.glb) · [生成源代码](script/build-model.mjs)

区县几何使用 geoBoundaries gbOpen CHN ADM3 的六区县子集，由 Lee Beryman 与 OpenStreetMap 贡献者提供，按 ODbL 1.0 分发。原始快照、许可、处理范围和数据署名见[边界数据说明](yudao-ui/yudao-ui-admin-vue3/public/geo/ATTRIBUTION.txt)。本项目其余原创代码、文档和模型使用 MIT。

## 当前验收状态

2026-12-09 在独立验收库 `heritage_modular`（`8280`/`8281` 双实例）与本机 MySQL、Redis 上完成最终验收，全部通过：

- `mvn test`：框架、系统模块、遗产模块单元测试全部通过。
- `npm run check`、`npm run build`：Vue 3 管理后台类型检查与生产构建通过。
- `verification/browser.mjs`：21 个工作台入口、区县地图、WebGL 院落模型、GLB 文件校验、权限页、个人资料、真实登录/编辑/退出全部通过。
- `script/verify-cluster.mjs`：双实例共享会话、撤权、停用/启用、改密、重置、跨实例退出、审计全部通过。
- `script/verify-workflows.mjs`：产权两级复核、隐患上报/整改/两级验收、资源审核/下载授权、组织权限全部通过。

浏览器验收截图位于 `%LOCALAPPDATA%\JinchengValidation\modular-evidence`。本机标准演示环境为后端 `8080`、前端 `8090`；`8280/8281/8290` 是独立验收实例，验收结束后已停止。



| 组件 | 本项目使用方式 |
| --- | --- |
| Java 17、Spring Boot 3.4.13、Spring Security | Maven 构建。Bean Validation 校验请求，BCrypt 保存密码，服务端校验功能权限与记录归属。 |
| MySQL 8.4、MyBatis Spring Boot 3.0.4、Spring JDBC | MyBatis 映射系统管理数据，业务 DAL 使用参数绑定和 Spring JDBC。MySQL 持久化档案、流程、文件、账号、RBAC、消息与审计。 |
| Flyway | 启动时顺序执行 `yudao-server/src/main/resources/db/migration` 下的迁移，状态保存在 `flyway_schema_history`。 |
| Redis 7.4 | 所有实例共享有时限的会话与权限缓存。数据库承担持久授权。 |
| Vue 3.5、TypeScript 5.9、Vite 7.1、Vue Router 4.5、Pinia 3、Element Plus 2.11 | 单页工作台；Vite 开发代理或 Nginx 将同源 `/api/` 请求转发到后端，路由和按钮使用登录身份返回的权限。精确版本见 npm 锁文件。 |

[Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) 提供接口调试，[OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs) 可导入 API 客户端。登录接口为 `POST /api/auth/login`，请求体包含 `username`、`password`。在 Swagger 的 Authorize 中输入登录响应 `data.token`，由工具生成 Bearer 请求头。

用户管理接口为 `/api/system/users`，仅系统管理员可用，支持按用户名、姓名、手机或邮箱检索；`POST` 创建、`PUT /{id}` 更新、`PUT /{id}/password` 重置密码。本人资料接口为 `PUT /api/auth/profile`，登录账号均可调用，只更新姓名、手机、邮箱、性别、单位、备注和头像。

普通接口返回 `{code,message,data}`，成功码为 0，分页数据含 `list`、`total`。页码从 1 起，单页最多 100 条。401 表示需要重新登录，403 表示缺少权限，409 表示数据或状态冲突。文件和台账下载直接返回二进制或 CSV。

### 多实例与缓存失效

登录生成 256 位随机令牌，Redis 只以令牌的 SHA-256 摘要建索引，会话有效期 8 小时。退出时删除共享会话键。每次认证同时读取 MySQL 的账号启用状态、账号版本和角色版本。停用、重新分配角色、改密或重置密码递增账号版本，已签发的旧令牌随即失效，重新启用也不会恢复旧会话。

角色修改与角色版本递增在同一事务中提交。权限缓存键包含角色 ID 和版本，有效期 30 分钟。事务提交后的新请求使用新版本，旧缓存自然过期。Redis 不可用时受保护接口拒绝继续认证。扩容时，各实例必须指向同一业务数据库和专用 Redis 实例。

## 测试

```sh
mvn -B -f pom.xml verify
cd yudao-ui/yudao-ui-admin-vue3
npm ci
npm run check
npm run format:check
npm run build
cd ../..
```

在**独立验收库**执行以下命令。验收会创建带批次号的角色、账号、业务记录并保留审计，浏览器测试会修改一份演示档案的说明。请确保环境中的 `ADMIN_PASSWORD` 是该验收库当前的管理员密码。

```sh
docker compose --profile cluster up -d --build
node script/import-demo.mjs
node --env-file=.env script/verify-cluster.mjs
node --env-file=.env script/verify-workflows.mjs
cd verification
npm ci
npx playwright install chromium
node --env-file=../.env browser.mjs
cd ..
```

双实例脚本默认直连 A（8080）和 B（8081）。它在 A 登录，持同一令牌访问 B，再分别验证撤权、停用、改密、重置、退出和审计。业务脚本通过不同账号操作，检查两级审批、退回重报、整改材料、资源下载和组织权限。Linux 的浏览器验收主机可使用 `npx playwright install --with-deps chromium` 安装浏览器依赖。已有 Edge 的 Windows 主机可设置 `$env:BROWSER_CHANNEL='msedge'`。

修改宿主端口时，在 `.env` 中配置 `WEB_PORT`、`API_PORT`、`PEER_PORT`，同时为验收脚本设置 `WEB_BASE`、`API_BASE`、`PEER_BASE` 三个完整地址。CI 在 PR 和推送到 main 时构建镜像，在 MySQL、Redis 和两个 Java 进程上运行同样的验收。

后端镜像构建默认从 Maven Central 下载依赖。主站限流时可通过 `MAVEN_CENTRAL_URL` 指定镜像地址。GitHub Actions 使用 Google Cloud 托管的 Maven Central 镜像。

### 使用本机 MySQL 和 Redis 开发

创建独立的 UTF-8 数据库、仅有该库权限的数据库账号和带密码的 Redis。Java 进程读取环境变量；`DB_URL` 为完整 JDBC URL，`DB_USER`、`DB_PASSWORD` 为数据库账号，`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 为 Redis 连接，`SERVER_PORT` 默认为 8080。将这些值和初始化账号配置写入本地 `.env`。开发机回环连接可以使用 `jdbc:mysql://127.0.0.1:3306/heritage?allowPublicKeyRetrieval=true&sslMode=DISABLED`。

```sh
mvn -B -f pom.xml package
node --env-file=.env script/start-api.mjs
```

在另一个终端运行 `node --env-file=.env script/start-api.mjs 8081` 可启动第二个实例。在 `yudao-ui/yudao-ui-admin-vue3` 目录运行 `npm ci`、`npm run dev`，打开 Vite 输出的地址。开发代理默认连接 `http://127.0.0.1:8080`，可通过 `VITE_API_PROXY` 指定目标。本机 MySQL 通过环境变量 MYSQL_CLIENT、MYSQL_HOST、MYSQL_PORT、MYSQL_DATABASE、DB_USER、DB_PASSWORD 指定客户端与独立演示库，再执行 `node script/import-demo.mjs`。导入器会读取真实 GLB，与 SQL 放入同一连接。

## 部署与维护

- Compose 将 Web 和两个调试 API 端口绑定到回环地址，MySQL、Redis 在容器网络内通信。正式部署时通过 HTTPS 反向代理公开 Web，限制直连后端和 Swagger。连接外部 MySQL 时使用经验证的 TLS 并给应用账号授予迁移所需的本库权限。
- `docker compose logs -f api web` 可看启动和转发错误。升级前备份 MySQL；更新代码后运行 `docker compose up -d --build`。保留已应用的迁移，通过新增 `V<n>__描述.sql` 演进。对迁移失败应先核对实际执行的 DDL、备份及历史表，再恢复或修复。
- 备份应覆盖数据库全部表（含 BLOB、授权和审计），使用 `mysqldump --single-transaction --hex-blob`，在独立数据库演练还原。备份加密保管。回滚时匹配代码、数据库迁移版本；恢复旧数据库备份时，使用空的专用 Redis 重建会话和权限缓存，使用户重新登录。
- `docker compose --profile cluster down` 停止容器并保留命名卷。数据库和 Redis 密码轮换需要同步变更服务端凭据与应用配置；仅编辑 `.env` 无法重置已有 MySQL 账号。

已安装早期私有 V5 的数据库有专用兼容步骤，须先在副本演练。[接手数据库升级说明](docs/upgrade-preview.md)

## 贡献与持续维护

外部贡献采用 Fork、功能分支和 Pull Request。仓库提供 CODEOWNERS、PR 模板、GitHub Actions 和主分支保护配置。维护者可用具有仓库管理权限的 GitHub CLI 应用并读取保护规则。

```sh
gh api --method PUT repos/{owner}/{repo}/branches/main/protection --input docs/main-protection.json
gh api repos/{owner}/{repo}/branches/main/protection
```

规则要求一次代码所有者审核、最新分支通过 `verify`、解决评审对话，并对管理员生效。Dot 或其他维护工具接入工作区后从最新 main 开分支、运行验证、发 PR，由维护者审核合并。详细约定见 [贡献指南](CONTRIBUTING.md) 和 [维护交接](AGENTS.md)。

本项目原创代码与文档使用 [MIT 许可证](LICENSE)。院落线描由 Canvas 绘制，字体使用系统回退。第三方依赖保留各自的许可。
