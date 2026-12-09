<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { errorText } from '@/config/axios/request'
import { useSession } from '@/store/modules/user'
import { usePaged } from '@/hooks/usePaged'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import Paging from '@/components/Paging.vue'
import { getRoles, type Role } from '@/api/system/permission'
import { resetPassword, saveAccount, usersPath, type Account } from '@/api/system/user'
const session = useSession()
const { rows, total, page, size, keyword, error, loading, load, search, changePage } =
  usePaged<Account>(usersPath)
const roleList = ref<Role[]>([]),
  roleError = ref('')
async function loadRoles() {
  try {
    roleList.value = await getRoles()
    roleError.value = ''
  } catch (e) {
    roleError.value = errorText(e)
  }
}
onMounted(loadRoles)
const mode = ref(''),
  busy = ref(false),
  formError = ref('')
const accountBlank = () => ({
  id: 0,
  username: '',
  displayName: '',
  roleId: undefined as number | undefined,
  enabled: true,
  password: '',
})
const account = ref(accountBlank())
function editUser(row?: Account, reset = false) {
  account.value = row ? { ...row, password: '' } : accountBlank()
  formError.value = ''
  mode.value = reset ? 'reset' : 'account'
}
async function save() {
  busy.value = true
  formError.value = ''
  try {
    if (mode.value === 'reset') await resetPassword(account.value.id, account.value.password)
    else await saveAccount(account.value)
    await load()
    mode.value = ''
    ElMessage.success('已保存')
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <PageTitle title="用户管理" description="维护账号、登录状态与角色分配。">
    <el-button :icon="Plus" type="primary" @click="editUser()">创建用户</el-button>
  </PageTitle>
  <section class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        placeholder="搜索用户名或姓名"
        aria-label="检索"
        clearable
      />
      <el-button native-type="submit">查询</el-button>
    </form>
    <ErrorBox v-if="roleError" :message="roleError" @retry="loadRoles" />
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无匹配记录">
      <el-table-column prop="username" label="用户名" min-width="115" />

      <el-table-column prop="displayName" label="显示名称" min-width="120" />
      <el-table-column prop="roleName" label="角色" min-width="120" />
      <el-table-column label="账号状态" width="110">
        <template #default="{ row }">
          <span class="tag" :class="{ danger: !row.enabled }">
            {{ row.enabled ? '启用' : '停用' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="166">
        <template #default="{ row }">
          <span v-if="row.id === session.user?.id" class="muted">当前账号</span>
          <template v-else>
            <el-button link type="primary" @click="editUser(row)">编辑</el-button>
            <el-button link @click="editUser(row, true)">重置密码</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <Paging :page="page" :size="size" :total="total" @change="changePage" />
  </section>
  <el-dialog
    :model-value="!!mode"
    :title="mode === 'reset' ? '重置密码' : account.id ? '编辑用户' : '创建用户'"
    width="480px"
    destroy-on-close
    @close="mode = ''"
  >
    <form class="stack" @submit.prevent="save">
      <template v-if="mode === 'reset'">
        <p>
          为
          <b>{{ account.username }}</b>
          设置新密码。
        </p>
        <label>
          新密码（至少 12 位）
          <el-input
            v-model="account.password"
            type="password"
            show-password
            required
            minlength="12"
            autocomplete="new-password"
          />
        </label>
      </template>
      <template v-else>
        <label>
          用户名
          <el-input
            v-model="account.username"
            required
            maxlength="64"
            :disabled="!!account.id"
            autocomplete="off"
          />
        </label>
        <label>
          显示名称
          <el-input v-model="account.displayName" required maxlength="64" />
        </label>
        <label v-if="!account.id">
          初始密码（至少 12 位）
          <el-input
            v-model="account.password"
            type="password"
            required
            show-password
            minlength="12"
            autocomplete="new-password"
          />
        </label>
        <label>
          分配角色
          <el-select v-model="account.roleId" placeholder="选择角色">
            <el-option v-for="r in roleList" :key="r.id" :label="r.name" :value="r.id" />
          </el-select>
        </label>
        <label class="switch-row">
          启用账号
          <el-switch v-model="account.enabled" aria-label="启用账号" />
        </label>
      </template>
      <el-alert v-if="formError" type="error" :title="formError" :closable="false" />
      <div class="actions">
        <el-button @click="mode = ''">关闭</el-button>
        <el-button type="primary" native-type="submit" :loading="busy">保存</el-button>
      </div>
    </form>
  </el-dialog>
</template>
