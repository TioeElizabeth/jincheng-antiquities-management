# 贡献指南

下载源码可在仓库页面选择 **Code → Download ZIP**。贡献代码时请 Fork 仓库，从上游最新的 `main` 建立功能分支。

```sh
git clone https://github.com/<你的账号>/jincheng-antiquities-management.git
cd jincheng-antiquities-management
git remote add upstream https://github.com/TioeElizabeth/jincheng-antiquities-management.git
git fetch upstream main
git switch -c feat/brief-name upstream/main
```

1. 按 README 安装依赖，在独立库中验证功能。变更权限时还需验证双实例，界面变更请从浏览器实际操作。
2. 按逻辑分阶段提交。提交信息可使用 `feat(archive): 增加档案筛选`、`fix(auth): 修复会话撤销` 等格式。
3. 推送到自己的 Fork，从该分支向上游 `main` 创建 Pull Request。填写实现范围、实际测试结果、迁移和界面影响。
4. 等待 `verify` 检查通过并由代码所有者审核。收到修改意见后更新同一分支，新的提交需要重新审核。由维护者在 GitHub 合并。

维护者本人是 PR 作者时，GitHub 禁止自审。需要另一位具备相应代码所有者和审查权限的维护者参与；请在变更维护团队时同步更新 CODEOWNERS。Dot 和自动化工具也按贡献者流程工作。

申请增加演示素材时，请附上原创说明或可再分发许可。样例请使用虚构人员和单位，涉及连接信息的文件请使用占位值。
