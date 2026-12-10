<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { FolderOpened, Plus } from '@element-plus/icons-vue'
import { api, dateText, errorText } from '@/config/axios/request'
import type { Category } from '@/api/heritage/archive'
import type { Case } from '@/api/heritage/workflow'
import { usePaged } from '@/hooks/usePaged'
import { useSession } from '@/store/modules/user'
import PageTitle from '@/components/PageTitle.vue'
import Paging from '@/components/Paging.vue'
import ErrorBox from '@/components/ErrorBox.vue'

interface Directory extends Category {
  resourceCount: number
  publishedCount: number
  pendingCount: number
}
interface DirectoryNode extends Directory {
  children: DirectoryNode[]
}
const session = useSession()
const rows = ref<Directory[]>([])
const selectedId = ref(0)
const selected = computed(() => rows.value.find((row) => row.id === selectedId.value))
const error = ref('')
const loading = ref(false)
const busy = ref(false)
const open = ref(false)
const formError = ref('')
const form = ref({ id: 0, name: '', description: '', parentId: undefined as number | undefined })
const manage = computed(() => session.has('category:manage'))
const {
  rows: resources,
  total,
  page,
  size,
  loading: resourceLoading,
  error: resourceError,
  load: loadResources,
  search,
  changePage,
} = usePaged<Case>('/cases', () => ({
  kind: 'RESOURCE',
  directoryId: selectedId.value || undefined,
}))

const nodes = computed(
  () => new Map(rows.value.map((row) => [row.id, { ...row, children: [] } as DirectoryNode])),
)
const root = computed<DirectoryNode>(() => {
  const tree: DirectoryNode = {
    id: 0,
    name: '晋城古名居数字资源总库',
    description: '',
    resourceCount: 0,
    publishedCount: 0,
    pendingCount: 0,
    children: [],
  }
  for (const node of nodes.value.values())
    (nodes.value.get(node.parentId ?? 0) || tree).children.push(node)
  return tree
})
const summary = computed(() => {
  const current = nodes.value.get(selectedId.value) || root.value
  const counts = { total: 0, published: 0, pending: 0 }
  const collect = (node: DirectoryNode) => {
    counts.total += node.resourceCount
    counts.published += node.publishedCount
    counts.pending += node.pendingCount
    node.children.forEach(collect)
  }
  collect(current)
  return [
    { label: '该节点及子级资源', value: counts.total, unit: '件' },
    { label: '直接下级目录', value: current.children.length, unit: '个' },
    { label: '已上架资源', value: counts.published, unit: '件' },
    { label: '待审核资源', value: counts.pending, unit: '件' },
  ]
})
async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await api<Directory[]>('/directories')
  } catch (e) {
    error.value = errorText(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
function pick(node: DirectoryNode) {
  selectedId.value = node.id
  search()
}
function edit(row?: Directory) {
  form.value = {
    id: row?.id || 0,
    name: row?.name || '',
    description: row?.description || '',
    parentId: row ? (row.parentId ?? undefined) : selectedId.value || undefined,
  }
  formError.value = ''
  open.value = true
}
async function save() {
  busy.value = true
  formError.value = ''
  try {
    const { id, ...body } = form.value
    await api('/directories' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', body)
    open.value = false
    ElMessage.success('目录已保存')
    await load()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <PageTitle title="资源编目" description="按目录查看挂接资源、上架及待审核情况。">
    <el-button v-if="manage" type="primary" :icon="Plus" @click="edit()">新增目录</el-button>
  </PageTitle>
  <ErrorBox v-if="error" :message="error" @retry="load" />
  <div v-else class="roster-layout" v-loading="loading">
    <aside class="panel org-tree">
      <h2>目录结构</h2>
      <el-tree
        :data="[root]"
        node-key="id"
        :props="{ label: 'name' }"
        :current-node-key="selectedId"
        :default-expanded-keys="[0]"
        highlight-current
        @node-click="pick"
      >
        <template #default="{ data }">
          <span class="tree-item">
            <el-icon><FolderOpened /></el-icon>
            <span>{{ data.name }}</span>
            <small v-if="data.resourceCount">{{ data.resourceCount }}</small>
          </span>
        </template>
      </el-tree>
    </aside>
    <section class="panel directory-detail">
      <div class="panel-heading">
        <div>
          <h2>{{ selected?.name || root.name }}</h2>
          <small>{{ selected?.description || '节点信息' }}</small>
        </div>
        <el-button v-if="manage && selected" link type="primary" @click="edit(selected)">
          编辑目录
        </el-button>
      </div>
      <dl class="summary-grid directory-summary" aria-label="目录资源概览">
        <div v-for="item in summary" :key="item.label" class="summary-tile">
          <dt>{{ item.label }}</dt>
          <dd>
            {{ item.value }}
            <small>{{ item.unit }}</small>
          </dd>
        </div>
      </dl>
      <div class="panel-heading">
        <h2>{{ selected ? '直接挂接资源' : '全部可见资源' }}</h2>
        <router-link
          v-if="session.has('resource:write')"
          :to="{ path: '/upload', query: { directoryId: selectedId || undefined } }"
          class="text-link"
        >
          挂接资源
        </router-link>
      </div>
      <ErrorBox v-if="resourceError" :message="resourceError" @retry="loadResources" />
      <el-table
        v-else
        v-loading="resourceLoading"
        :data="resources"
        row-key="id"
        empty-text="当前目录暂无直接挂接资源"
      >
        <el-table-column label="资源名称" min-width="160">
          <template #default="{ row }">
            <router-link
              :to="{
                path: '/resources',
                query: { caseId: row.id, directoryId: selectedId || undefined },
              }"
              class="text-link"
            >
              {{ row.title }}
            </router-link>
          </template>
        </el-table-column>
        <el-table-column label="类型" prop="category" min-width="90" />
        <el-table-column label="状态" prop="status" width="90" />
        <el-table-column label="上传人" prop="creatorName" min-width="90" />
        <el-table-column label="更新时间" min-width="136">
          <template #default="{ row }">{{ dateText(row.updatedAt) }}</template>
        </el-table-column>
      </el-table>
      <Paging :page="page" :size="size" :total="total" @change="changePage" />
    </section>
  </div>
  <el-dialog v-model="open" :title="form.id ? '编辑目录' : '新增目录'" width="480px">
    <form class="stack" @submit.prevent="save">
      <label>
        名称
        <el-input v-model="form.name" required maxlength="80" />
      </label>
      <label>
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

<style scoped>
.directory-detail {
  min-width: 0;
}
.directory-summary {
  padding: 0 18px;
  margin-top: 0;
}
.tree-item {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 7px;
}
.tree-item span {
  overflow: hidden;
  text-overflow: ellipsis;
}
.tree-item small {
  color: var(--muted);
}
</style>
