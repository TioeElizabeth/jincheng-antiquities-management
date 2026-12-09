<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { errorText } from '@/config/axios/request'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import {
  getRoles,
  getPermissions,
  saveRole,
  type Role,
  type Permission,
} from '@/api/system/permission'
const roleList = ref<Role[]>([]),
  permissions = ref<Permission[]>([]),
  roleError = ref(''),
  roleLoading = ref(false)
async function loadRoles() {
  roleLoading.value = true
  roleError.value = ''
  try {
    roleList.value = await getRoles()
    permissions.value = await getPermissions()
  } catch (e) {
    roleError.value = errorText(e)
  } finally {
    roleLoading.value = false
  }
}

onMounted(loadRoles)
const mode = ref(''),
  busy = ref(false),
  formError = ref('')
const role = ref<Role>({ id: 0, name: '', code: '', permissions: [] })
const permissionGroups = computed(() =>
  [...new Set(permissions.value.map((p) => p.kind))].map((kind) => ({
    kind,
    items: permissions.value.filter((p) => p.kind === kind),
  })),
)
const kindNames: Record<string, string> = { MENU: '菜单权限', BUTTON: '操作按钮', API: '接口权限' }
const frozen = ['system:user:manage', 'system:role:manage']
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
    await saveRole(role.value)
    await loadRoles()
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
  <PageTitle title="角色权限" description="配置角色的菜单、操作及接口权限。">
    <el-button :icon="Plus" type="primary" @click="editRole()">创建角色</el-button>
  </PageTitle>
  <section class="panel">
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
  <el-dialog
    :model-value="!!mode"
    :title="role.id ? '角色权限' : '创建角色'"
    width="680px"
    destroy-on-close
    @close="mode = ''"
  >
    <form class="stack" @submit.prevent="save">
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
      <el-alert v-if="formError" type="error" :title="formError" :closable="false" />
      <div class="actions">
        <el-button @click="mode = ''">关闭</el-button>
        <el-button
          v-if="role.code !== 'ADMIN' || !role.id"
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
