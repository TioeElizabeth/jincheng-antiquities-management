<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search, Lock } from '@element-plus/icons-vue'
import { api, errorText, dateText } from '../api'
import { usePaged } from '../paged'
import { useSession } from '../session'
import PageTitle from '../components/PageTitle.vue'
import Paging from '../components/Paging.vue'
import ErrorBox from '../components/ErrorBox.vue'
interface Role {
  id: number
  code: string
  name: string
  permissions: string[]
}
interface Permission {
  code: string
  name: string
  kind: string
}
interface Account {
  id: number
  username: string
  displayName: string
  roleId: number
  roleName: string
  enabled: boolean
}
interface Audit {
  id: number
  username: string
  action: string
  target: string
  createdAt: string
}
const id = useRoute().path.slice(1),
  session = useSession(),
  users = id === 'users',
  roles = id === 'roles',
  audits = id === 'audits'
const roleList = ref<Role[]>([]),
  permissions = ref<Permission[]>([]),
  roleError = ref(''),
  roleLoading = ref(false)
const { rows, total, page, size, keyword, error, loading, load, search } = usePaged<
  Account | Audit
>('/system/' + id, () => ({}), !roles)
async function loadRoles() {
  roleLoading.value = true
  roleError.value = ''
  try {
    roleList.value = await api<Role[]>('/system/roles')
    if (roles) permissions.value = await api<Permission[]>('/system/permissions')
  } catch (e) {
    roleError.value = errorText(e)
  } finally {
    roleLoading.value = false
  }
}
onMounted(() => {
  if (!audits) void loadRoles()
})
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
const account = ref(accountBlank()),
  role = ref<Role>({ id: 0, name: '', code: '', permissions: [] })
const permissionGroups = computed(() =>
  [...new Set(permissions.value.map((p) => p.kind))].map((kind) => ({
    kind,
    items: permissions.value.filter((p) => p.kind === kind),
  })),
)
const kindNames: Record<string, string> = { MENU: '菜单权限', BUTTON: '操作按钮', API: '接口权限' }
const frozen = ['system:user:manage', 'system:role:manage']
function editUser(row?: Account, reset = false) {
  account.value = row ? { ...row, password: '' } : accountBlank()
  formError.value = ''
  mode.value = reset ? 'reset' : 'account'
}
function editRole(row?: Role) {
  role.value = row
    ? { ...row, permissions: [...row.permissions] }
    : { id: 0, name: '', code: '', permissions: [] }
  mode.value = 'role'
  formError.value = ''
}
async function save() {
  busy.value = true
  formError.value = ''
  try {
    if (mode.value === 'role') {
      const { id, name, code, permissions } = role.value
      await api('/system/roles' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', {
        name,
        ...(!id ? { code } : {}),
        permissions,
      })
      await loadRoles()
    } else {
      const { id, username, displayName, enabled, roleId, password } = account.value
      if (mode.value === 'reset')
        await api('/system/users/' + id + '/password', 'PUT', { newPassword: password })
      else {
        if (!roleId) throw new Error('请选择角色')
        await api('/system/users' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', {
          ...(!id ? { username, password } : {}),
          displayName,
          enabled,
          roleId,
        })
      }
      await load()
    }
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
  <PageTitle
    :title="users ? '用户管理' : roles ? '角色权限' : '操作日志'"
    :description="
      users
        ? '创建账号、分配角色，维护账号状态与登录凭据。'
        : roles
          ? '配置菜单、操作按钮与接口访问权限。'
          : '查询登录、业务变更与授权审计记录。'
    "
  >
    <el-button v-if="!audits" :icon="Plus" type="primary" @click="users ? editUser() : editRole()">
      {{ users ? '创建用户' : '创建角色' }}
    </el-button>
  </PageTitle>
  <section v-if="roles" class="panel">
    <ErrorBox v-if="roleError" :message="roleError" @retry="loadRoles" />
    <el-table v-else v-loading="roleLoading" :data="roleList" empty-text="暂无角色">
      <el-table-column label="角色名称" prop="name" />
      <el-table-column label="角色标识" prop="code" />
      <el-table-column label="已授权项">
        <template #default="{ row }">{{ row.permissions.length }} 项</template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="editRole(row)">
            {{ row.code === 'ADMIN' ? '查看权限' : '配置权限' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </section>
  <section v-else class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        :placeholder="users ? '搜索用户名或姓名' : '检索审计记录'"
        aria-label="检索"
        clearable
      />
      <el-button native-type="submit">查询</el-button>
    </form>
    <ErrorBox v-if="roleError" :message="roleError" @retry="loadRoles" />
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无匹配记录">
      <el-table-column prop="username" label="用户名" min-width="115" />
      <template v-if="users">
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
      </template>
      <template v-else>
        <el-table-column prop="action" label="操作类型" min-width="145" />
        <el-table-column prop="target" label="对象 / 结果" min-width="210" show-overflow-tooltip />
        <el-table-column label="记录时间" min-width="160">
          <template #default="{ row }">{{ dateText(row.createdAt) }}</template>
        </el-table-column>
      </template>
    </el-table>
    <Paging
      :page="page"
      :size="size"
      :total="total"
      @change="
        page = $event
        load()
      "
    />
  </section>
  <el-dialog
    :model-value="!!mode"
    :title="
      mode === 'role'
        ? role.id
          ? '角色权限'
          : '创建角色'
        : mode === 'reset'
          ? '重置密码'
          : account.id
            ? '编辑用户'
            : '创建用户'
    "
    :width="mode === 'role' ? '680px' : '480px'"
    destroy-on-close
    @close="mode = ''"
  >
    <form class="stack" @submit.prevent="save">
      <template v-if="mode === 'role'">
        <div class="form-grid">
          <label>
            角色标识
            <el-input
              v-model="role.code"
              required
              maxlength="48"
              :disabled="!!role.id"
              placeholder="例如 ARCHIVIST"
            />
          </label>
          <label>
            角色名称
            <el-input
              v-model="role.name"
              required
              maxlength="64"
              :disabled="role.code === 'ADMIN' && !!role.id"
            />
          </label>
        </div>
        <fieldset v-for="g in permissionGroups" :key="g.kind" class="permission-group">
          <legend>{{ kindNames[g.kind] || g.kind }}</legend>
          <el-checkbox-group v-model="role.permissions">
            <el-checkbox
              v-for="p in g.items"
              :key="p.code"
              :value="p.code"
              :disabled="(role.code === 'ADMIN' && !!role.id) || frozen.includes(p.code)"
            >
              {{ p.name }}
            </el-checkbox>
          </el-checkbox-group>
        </fieldset>
      </template>
      <template v-else-if="mode === 'reset'">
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
        <el-button
          v-if="mode !== 'role' || role.code !== 'ADMIN' || !role.id"
          type="primary"
          native-type="submit"
          :loading="busy"
        >
          保存
        </el-button>
      </div>
    </form>
  </el-dialog>
</template>
