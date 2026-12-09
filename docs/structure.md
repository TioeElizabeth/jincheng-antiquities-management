# 工程结构

根目录沿用参考工程的 Maven reactor 组织方式。业务包使用本项目命名空间 `cn.jincheng`。参考工程的 Vue 3 子目录指向独立仓库，本项目将前端源码直接放在对应目录，克隆一次即可构建整套系统。

| 与参考工程对应的目录 | 本项目职责 |
| --- | --- |
| `yudao-dependencies` | BOM 统一声明内部模块、Spring Boot、MyBatis 和 OpenAPI 版本 |
| `yudao-framework/yudao-common` | CommonResult、PageResult、业务异常和审计契约 |
| `yudao-framework/yudao-spring-boot-starter-web` | 全局异常处理与 OpenAPI 配置 |
| `yudao-framework/yudao-spring-boot-starter-security` | Bearer 过滤器、认证主体和会话解析接口 |
| `yudao-module-system` | 账号、角色、权限、登录会话、Redis 缓存、操作日志；实现框架的认证与审计契约 |
| `yudao-module-heritage` | 档案、产权、数字资源、隐患、消息与组织目录；直接使用公共框架 |
| `yudao-server` | 应用启动、配置及 Flyway 迁移，聚合两个业务模块 |
| `yudao-ui/yudao-ui-admin-vue3` | Vue 3 管理后台，按 `api`、`config`、`hooks`、`layout`、`router`、`store/modules`、`views` 等组织 |
| `script`、`sql/mysql`、`verification` | 启动、三维模型生成、独立演示数据、API 与浏览器验收 |

Java 模块使用 `controller/admin/<业务>/vo`、`service/<业务>`、`dal/mysql` 和 `dal/dataobject` 分层。请求与响应按用途命名为 `*ReqVO`、`*RespVO`，数据库内部的账号投影单独存放。档案使用 MyBatis XML 与类型化分页、坐标、详情 VO；产权导出与列表共用同一套筛选。`heritage_archive` 保存档案主数据，`heritage_property` 以唯一 `archive_id` 保存产权单位、性质、权属状态和面积；产权变更只回写产权表。事务位于 Service 实现。系统管理由三个独立控制器分别负责用户、角色与审计。框架通过接口向系统模块请求会话认证和审计写入，避免模块循环依赖。

后端参考本地提供的 ruoyi-vue-pro。Vue 3 的目录依据其子目录 README 所指的前端工程核对。[参考前端目录](https://github.com/yudaocode/yudao-ui-admin-vue3/tree/master/src)
