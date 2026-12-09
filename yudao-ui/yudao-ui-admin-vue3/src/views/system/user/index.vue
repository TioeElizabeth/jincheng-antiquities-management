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
import AvatarUpload from '@/components/AvatarUpload.vue'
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
  phone: '',
  email: '',
  avatar: '',
  sex: '未知',
  unit: '',
  remark: '',
  roleId: undefined as number | undefined,
  enabled: true,
  password: '',
})
const account = ref(accountBlank())

function editUser(row?: Account, reset = false) {
  account.value = row
    ? { ...row, password: '' }
    : accountBlank()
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
  <PageTitle title="用户管理" description="维护账号、姓名、联系方式、头像与角色分配。">
    <el-button :icon="Plus" type="primary" @click="editUser()">创建用户</el-button>
  </PageTitle>
  <section class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        placeholder="搜索用户名、姓名、手机或邮箱"
        aria-label="检索用户"
        clearable
      />
      <el-button native-type="submit">查询</el-button>
    </form>
    <ErrorBox v-if="roleError" :message="roleError" @retry="loadRoles" />
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无匹配记录">
      <el-table-column label="头像" width="70">
        <template #default="{ row }">
          <el-avatar :size="34" :src="row.avatar || undefined">
            {{ row.displayName?.slice(0, 1) }}
          </el-avatar>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="用户名" min-width="105" />
      <el-table-column prop="displayName" label="姓名" min-width="95" />
      <el-table-column prop="phone" label="手机" min-width="120" />
      <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
      <el-table-column prop="unit" label="单位" min-width="140" show-overflow-tooltip />
      <el-table-column prop="roleName" label="角色" min-width="130" />
      <el-table-column label="账号状态" width="96">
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
    width="720px"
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
        <AvatarUpload v-model="account.avatar" />
        <div class="form-grid">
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
            姓名
            <el-input v-model="account.displayName" required maxlength="64" />
          </label>
          <label>
            手机
            <el-input v-model="account.phone" maxlength="20" placeholder="选填" />
          </label>
          <label>
            邮箱
            <el-input v-model="account.email" maxlength="100" placeholder="选填" />
          </label>
          <label>
            性别
            <el-select v-model="account.sex" aria-label="性别">
              <el-option v-for="s in ['男', '女', '未知']" :key="s" :value="s" />
            </el-select>
          </label>
          <label>
            所属单位
            <el-input v-model="account.unit" maxlength="120" placeholder="选填" />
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
            <el-select v-model="account.roleId" placeholder="选择角色" aria-label="分配角色">
              <el-option v-for="r in roleList" :key="r.id" :label="r.name" :value="r.id" />
            </el-select>
          </label>
          <label class="switch-row full">
            启用账号
            <el-switch v-model="account.enabled" aria-label="启用账号" />
          </label>
          <label class="full">
            备注
            <el-input v-model="account.remark" type="textarea" :rows="2" maxlength="500" />
          </label>
        </div>
      </template>
      <el-alert v-if="formError" type="error" :title="formError" :closable="false" />
      <div class="actions">
        <el-button @click="mode = ''">关闭</el-button>
        <el-button type="primary" native-type="submit" :loading="busy">保存</el-button>
      </div>
    </form>
  </el-dialog>
</template>
