# 接手版本的兼容升级

新建数据库直接启动应用，Flyway 会依次迁移到 V7。正式升级前停止旧应用写入，在独立数据库与独立 Redis 库中还原备份并演练。下列步骤仅供安装过早期私有 V5 的维护者使用。

1. 用 `mysqldump --single-transaction --hex-blob` 备份旧业务库，将文件恢复到独立数据库。保存备份时限制访问，库中可能包含人员资料、附件和密码摘要。
2. 在副本执行以下查询。预期 V1 到 V4 的校验和依次为 `-132254481`、`570088181`、`585970630`、`853826740`。早期私有 V5 的校验和为 `1347823531`。其他组合应先核对相应迁移来源。

```sql
SELECT version, script, checksum, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT COUNT(*) FROM sys_user;
SELECT COUNT(*) FROM heritage_archive;
```

3. 只有上述版本匹配且现有迁移全部成功时，才在副本执行以下更新。原 V5 已经应用过，它会按用户名和角色标识前缀删除数据。公开版本以保留既有记录的脚本取代这份未发布的迁移，此步只登记该已知差异。应得到 1 行。

```sql
UPDATE flyway_schema_history
   SET checksum = 1650048632
 WHERE version = '5' AND script = 'V5__prototype_roles.sql'
   AND checksum = 1347823531 AND success = 1;
SELECT ROW_COUNT();
```

4. 将新版应用指向副本。首次启动会执行 V6、V7，补充缺失的基础角色，保留已有岗位及账号，添加可空坐标，并停用仍复用管理员密码摘要的四种旧演示账号。管理员可在核对归属并重置为独立密码后，再按需启用。
5. 核对迁移记录、账号数、档案数、角色绑定和已有业务权限，验证初审及复核。核对通过后，在维护窗口用新备份重复升级流程。回滚应还原应用与数据库的配套备份，切换到空的专用 Redis 会话库。已被旧 V5 删除的数据只能从执行该旧脚本之前的备份恢复。
