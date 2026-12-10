<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, OfficeBuilding, Location, User, Grid } from '@element-plus/icons-vue'
import { api, query, errorText } from '@/config/axios/request'
import ExportButton from '@/components/ExportButton.vue'
import { usePaged } from '@/hooks/usePaged'
import { useSession } from '@/store/modules/user'
import PageTitle from '@/components/PageTitle.vue'
import Paging from '@/components/Paging.vue'
import ErrorBox from '@/components/ErrorBox.vue'
interface Guardian {
  id: number
  name: string
  district: string
  unit: string
  site: string
  phone: string
}
interface Unit {
  district: string
  unit: string
  members: number
  siteCount: number
}
interface OrgNode {
  key: string
  label: string
  district: string
  unit: string
  children?: OrgNode[]
}
const units = ref<Unit[]>([])
const orgError = ref('')
const orgLoading = ref(true)
const summary = computed(() => [
  {
    label: '已覆盖区县',
    value: new Set(units.value.map((unit) => unit.district)).size,
    unit: '个',
    icon: Location,
  },
  { label: '基层文保单位', value: units.value.length, unit: '个', icon: OfficeBuilding },
  {
    label: '登记文保员',
    value: units.value.reduce((sum, unit) => sum + unit.members, 0),
    unit: '人',
    icon: User,
  },
  {
    label: '登记责任点位',
    value: units.value.reduce((sum, unit) => sum + unit.siteCount, 0),
    unit: '处',
    icon: Grid,
  },
])
const selected = ref({ district: '', unit: '' })
const tree = computed<OrgNode[]>(() => {
  const districts = new Map<string, OrgNode>()
  for (const row of units.value) {
    let district = districts.get(row.district)
    if (!district) {
      district = {
        key: JSON.stringify([row.district]),
        label: row.district,
        district: row.district,
        unit: '',
        children: [],
      }
      districts.set(row.district, district)
    }
    district.children!.push({
      key: JSON.stringify([row.district, row.unit]),
      label: row.unit + '（' + row.members + '）',
      district: row.district,
      unit: row.unit,
    })
  }
  return [
    { key: 'city', label: '晋城市', district: '', unit: '', children: [...districts.values()] },
  ]
})
async function loadUnits() {
  orgError.value = ''
  orgLoading.value = true
  try {
    units.value = await api<Unit[]>('/organization')
  } catch (e) {
    orgError.value = errorText(e)
  } finally {
    orgLoading.value = false
  }
}
function selectNode(node: OrgNode) {
  selected.value = { district: node.district, unit: node.unit }
  search()
}
onMounted(loadUnits)
const session = useSession(),
  { rows, total, page, size, keyword, error, loading, load, search, changePage } =
    usePaged<Guardian>('/guardians', () => selected.value)
const blank = () => ({ id: 0, name: '', district: '', unit: '', site: '', phone: '' }),
  form = ref(blank()),
  dialog = ref(false),
  busy = ref(false),
  formError = ref('')
function edit(row?: Guardian) {
  form.value = row ? { ...row } : { ...blank(), ...selected.value }
  formError.value = ''
  dialog.value = true
}
async function save() {
  busy.value = true
  formError.value = ''
  try {
    const { id, ...payload } = form.value
    await api('/guardians' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', payload)
    dialog.value = false
    ElMessage.success('名册已更新')
    await Promise.all([load(), loadUnits()])
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
async function remove(row: Guardian) {
  try {
    await ElMessageBox.confirm('确认移除“' + row.name + '”的文保员登记？', '移除文保员', {
      type: 'warning',
      confirmButtonText: '移除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await api('/guardians/' + row.id, 'DELETE')
    await Promise.all([load(), loadUnits()])
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
</script>
<template>
  <PageTitle title="组织架构" description="按所属区域与单位查阅文保员及责任点位。">
    <ExportButton :path="query('/exports/guardians', { keyword, ...selected })" name="名册" />
    <el-button
      v-if="session.has('organization:manage')"
      :icon="Plus"
      type="primary"
      @click="edit()"
    >
      新增文保员
    </el-button>
  </PageTitle>
  <dl v-loading="orgLoading" class="summary-grid" aria-label="组织概览">
    <div v-for="item in summary" :key="item.label" class="summary-tile">
      <el-icon class="summary-icon"><component :is="item.icon" /></el-icon>
      <dt>{{ item.label }}</dt>
      <dd>
        {{ orgError ? '—' : item.value }}
        <small>{{ item.unit }}</small>
      </dd>
    </div>
  </dl>
  <div class="roster-layout">
    <aside class="panel org-tree">
      <h2>市县乡行政体系</h2>
      <ErrorBox v-if="orgError" :message="orgError" @retry="loadUnits" />
      <el-tree
        v-else
        :data="tree"
        node-key="key"
        highlight-current
        default-expand-all
        current-node-key="city"
        @node-click="selectNode"
      />
    </aside>
    <section class="panel">
      <div class="panel-heading">
        <h2>文保员名册</h2>
        <small>{{ selected.unit || selected.district || '全市' }}</small>
      </div>
      <form class="filters" @submit.prevent="search">
        <el-input
          v-model="keyword"
          :prefix-icon="Search"
          placeholder="搜索文保员或单位"
          clearable
          aria-label="搜索名册"
        />
        <el-button native-type="submit">查询</el-button>
      </form>
      <ErrorBox v-if="error" :message="error" @retry="load" />
      <el-table v-else v-loading="loading" :data="rows" empty-text="暂无文保员记录">
        <el-table-column prop="name" label="姓名" />
        <el-table-column prop="district" label="所属区域" />
        <el-table-column prop="unit" label="所属单位" min-width="140" />
        <el-table-column prop="site" label="责任点位" min-width="140" />
        <el-table-column prop="phone" label="联系电话" min-width="125" />
        <el-table-column v-if="session.has('organization:manage')" label="操作" width="115">
          <template #default="{ row }">
            <el-button link type="primary" @click="edit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Paging :page="page" :size="size" :total="total" @change="changePage" />
    </section>
  </div>
  <el-dialog v-model="dialog" :title="form.id ? '编辑文保员' : '新增文保员'" width="480px">
    <form class="stack" @submit.prevent="save">
      <label>
        姓名
        <el-input v-model="form.name" required maxlength="64" />
      </label>
      <label>
        所属区域
        <el-input v-model="form.district" required maxlength="64" />
      </label>
      <label>
        所属单位
        <el-input v-model="form.unit" required maxlength="120" />
      </label>
      <label>
        责任点位
        <el-input v-model="form.site" required maxlength="120" />
      </label>
      <label>
        联系电话
        <el-input v-model="form.phone" type="tel" maxlength="32" />
      </label>
      <el-alert v-if="formError" type="error" :title="formError" :closable="false" />
      <div class="actions">
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" native-type="submit" :loading="busy">保存</el-button>
      </div>
    </form>
  </el-dialog>
</template>
