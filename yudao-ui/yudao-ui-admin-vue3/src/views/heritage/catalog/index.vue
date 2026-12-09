<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, FolderOpened } from '@element-plus/icons-vue'
import { api, errorText } from '@/config/axios/request'
import { type Category } from '@/api/heritage/archive'
import { useSession } from '@/store/modules/user'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
const directories = useRoute().path === '/directories',
  path = directories ? '/directories' : '/categories',
  session = useSession()
const rows = ref<Category[]>([]),
  error = ref(''),
  loading = ref(false),
  busy = ref(false),
  open = ref(false),
  formError = ref('')
const form = ref({ id: 0, name: '', description: '', parentId: undefined as number | undefined })
const manage = computed(() => session.has('category:manage'))
type DirectoryNode = Category & { children: DirectoryNode[] }
const catalog = computed(() => {
  if (!directories) return rows.value
  const nodes = new Map<number, DirectoryNode>(
    rows.value.map((row) => [row.id, { ...row, children: [] }]),
  )
  const roots: DirectoryNode[] = []
  for (const node of nodes.values()) {
    const parent = node.parentId && nodes.get(node.parentId)
    if (parent) parent.children.push(node)
    else roots.push(node)
  }
  return roots
})
async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await api<Category[]>(path)
  } catch (e) {
    error.value = errorText(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
function edit(r?: Category) {
  form.value = {
    id: r?.id || 0,
    name: r?.name || '',
    description: r?.description || '',
    parentId: r?.parentId,
  }
  formError.value = ''
  open.value = true
}
async function save() {
  busy.value = true
  formError.value = ''
  try {
    const f = form.value
    await api(path + (f.id ? '/' + f.id : ''), f.id ? 'PUT' : 'POST', {
      name: f.name,
      description: f.description,
      ...(directories ? { parentId: f.parentId } : {}),
    })
    open.value = false
    ElMessage.success('已保存')
    await load()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <PageTitle
    :title="directories ? '资源编目' : '档案分类'"
    :description="directories ? '维护数字资源的归档目录。' : '维护古名居档案使用的分类。'"
  >
    <el-button v-if="manage" type="primary" :icon="Plus" @click="edit()">
      新增{{ directories ? '目录' : '分类' }}
    </el-button>
  </PageTitle>
  <section class="panel">
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table
      v-else
      v-loading="loading"
      :data="catalog"
      row-key="id"
      default-expand-all
      empty-text="暂无记录"
    >
      <el-table-column label="名称" min-width="160">
        <template #default="{ row }">
          <span class="cell-icon">
            <el-icon><FolderOpened /></el-icon>
            {{ row.name }}
          </span>
        </template>
      </el-table-column>
      <el-table-column v-if="directories" label="上级目录" min-width="130">
        <template #default="{ row }">
          {{ rows.find((r) => r.id === row.parentId)?.name || '根目录' }}
        </template>
      </el-table-column>
      <el-table-column prop="description" label="说明" min-width="180" />
      <el-table-column v-if="manage || directories" label="操作" width="160">
        <template #default="{ row }">
          <router-link
            v-if="directories"
            :to="{ path: '/resources', query: { directoryId: row.id } }"
            class="text-link"
          >
            查看资源
          </router-link>
          <el-button v-if="manage" link type="primary" @click="edit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
  </section>
  <el-dialog
    v-model="open"
    :title="(form.id ? '编辑' : '新增') + (directories ? '目录' : '分类')"
    width="480px"
  >
    <form class="stack" @submit.prevent="save">
      <label>
        名称
        <el-input v-model="form.name" required maxlength="80" />
      </label>
      <label v-if="directories">
        上级目录
        <el-select v-model="form.parentId" clearable placeholder="根目录">
          <el-option
            v-for="r in rows.filter((r) => r.id !== form.id)"
            :key="r.id"
            :value="r.id"
            :label="r.name"
          />
        </el-select>
      </label>
      <label>
        说明
        <el-input v-model="form.description" type="textarea" maxlength="500" />
      </label>
      <el-alert v-if="formError" type="error" :title="formError" :closable="false" />
      <div class="actions">
        <el-button @click="open = false">取消</el-button>
        <el-button native-type="submit" type="primary" :loading="busy">保存</el-button>
      </div>
    </form>
  </el-dialog>
</template>
