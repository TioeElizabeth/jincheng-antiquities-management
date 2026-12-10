<script setup lang="ts">
import {
  getProperty,
  findProperties,
  getCategories,
  getNextPropertyCode,
} from '@/api/heritage/archive'
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { jinchengDistricts } from '@/api/heritage/districts'
import { ElMessage } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api, query, errorText, dateText } from '@/config/axios/request'
import { type Archive, type Category } from '@/api/heritage/archive'
import ExportButton from '@/components/ExportButton.vue'
import { usePaged } from '@/hooks/usePaged'
import { useSession } from '@/store/modules/user'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import Paging from '@/components/Paging.vue'

const categoryId = ref<number>()
const session = useSession()
const levels = ['国保', '省保', '市县保', '未定级']
const districts = jinchengDistricts
const route = useRoute()
const router = useRouter()
const level = ref('')
const district = ref(typeof route.query.district === 'string' ? route.query.district : '')
const categories = ref<Category[]>([])
const catError = ref('')
const { rows, total, page, size, keyword, error, loading, load, search, changePage } =
  usePaged<Archive>('/properties', () => ({
    level: level.value,
    district: district.value,
    categoryId: categoryId.value,
  }))

async function loadCats() {
  try {
    categories.value = await getCategories()
    catError.value = ''
  } catch (e) {
    catError.value = errorText(e)
  }
}
onMounted(loadCats)
watch(
  () => route.query.district,
  (value) => {
    district.value = typeof value === 'string' ? value : ''
    search()
  },
)

const dialog = ref(false),
  detail = ref<Archive>(),
  editId = ref<number>(),
  busy = ref(false),
  formError = ref('')
const blank = () => ({
  code: '',
  name: '',
  categoryId: categories.value[0]?.id as number | undefined,
  district: '',
  location: '',
  level: '',
  ownerUnit: '',
  ownership: '集体',
  ownershipStatus: '权属清晰',
  area: 0,
  description: '',
  longitude: undefined as number | undefined,
  latitude: undefined as number | undefined,
  version: undefined as number | undefined,
})
const form = ref(blank())
async function edit(row?: Archive) {
  editId.value = row?.id
  form.value = {
    ...blank(),
    ...row,
    longitude: row?.longitude ?? undefined,
    latitude: row?.latitude ?? undefined,
  }
  if (!form.value.categoryId) form.value.categoryId = categories.value[0]?.id
  formError.value = ''
  dialog.value = true
  if (!row) {
    try {
      form.value.code = await getNextPropertyCode()
    } catch {
      form.value.code = ''
    }
  }
}
type NameOption = { value: string }
async function fetchNames(queryString: string, callback: (items: NameOption[]) => void) {
  try {
    const result = await findProperties(queryString)
    const seen = new Set<string>()
    const items: NameOption[] = []
    for (const archive of result.list) {
      if (!archive.name || seen.has(archive.name)) continue
      seen.add(archive.name)
      items.push({ value: archive.name })
    }
    callback(items)
  } catch {
    callback([])
  }
}
function canEdit(row: Archive) {
  return (
    session.has('archive:write') &&
    (session.has('archive:manage') || row.creatorId === session.user?.id)
  )
}
watch(
  () => route.query.recordId,
  (value) => {
    const id = Number(value)
    if (Number.isSafeInteger(id) && id > 0) void inspect(id)
  },
  { immediate: true },
)
function closeDetail() {
  detail.value = undefined
  if (route.query.recordId) {
    const { recordId, ...query } = route.query
    void router.replace({ query })
  }
}
async function inspect(id: number) {
  try {
    detail.value = await getProperty(id)
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
async function save() {
  if (!form.value.code.trim()) {
    formError.value = '请填写文物编号'
    return
  }
  if (!form.value.name.trim()) {
    formError.value = '请填写古名居名称'
    return
  }
  if (!form.value.categoryId || !form.value.district || !form.value.level) {
    formError.value = '请选择文物分类、所属区县和保护级别'
    return
  }
  busy.value = true
  formError.value = ''
  try {
    const {
      code,
      name,
      categoryId,
      district: d,
      location,
      level: l,
      ownerUnit,
      ownership,
      ownershipStatus,
      area,
      description,
      version,
    } = form.value
    await api(
      '/properties' + (editId.value ? '/' + editId.value : ''),
      editId.value ? 'PUT' : 'POST',
      {
        code,
        name,
        categoryId,
        district: d,
        location,
        level: l,
        ownerUnit,
        ownership,
        ownershipStatus,
        area,
        description,
        version,
        longitude: form.value.longitude,
        latitude: form.value.latitude,
        updateCoordinates: true,
      },
    )
    dialog.value = false
    ElMessage.success('产权记录已保存')
    if (detail.value && detail.value.id === editId.value) await inspect(detail.value.id)
    await load()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <PageTitle title="产权台账" description="查看文物位置、产权单位、产权性质和登记状态。">
    <ExportButton
      :path="
        query('/exports/archives', {
          keyword,
          level,
          district,
          scope: 'property',
          categoryId,
        })
      "
      name="台账"
    />
    <el-button v-if="session.has('archive:write')" type="primary" :icon="Plus" @click="edit()">
      新增产权记录
    </el-button>
  </PageTitle>
  <ErrorBox v-if="catError" :message="catError" @retry="loadCats" />
  <section class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        placeholder="搜索名称、编号、位置或权属单位"
        clearable
        aria-label="搜索产权记录"
      />
      <el-select
        v-model="categoryId"
        clearable
        placeholder="全部分类"
        aria-label="文物分类"
        @change="search"
      >
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select
        v-model="level"
        clearable
        placeholder="全部级别"
        aria-label="保护级别"
        @change="search"
      >
        <el-option v-for="l in levels" :key="l" :value="l" />
      </el-select>
      <el-select
        v-model="district"
        clearable
        placeholder="全部区县"
        aria-label="区县"
        @change="search"
      >
        <el-option v-for="d in districts" :key="d" :value="d" />
      </el-select>
      <el-button native-type="submit">查询</el-button>
    </form>
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无匹配的产权记录" row-key="id">
      <el-table-column prop="code" label="文物编号" min-width="140" />
      <el-table-column prop="categoryName" label="文物分类" min-width="90" />
      <el-table-column label="名称" min-width="180">
        <template #default="{ row }">
          <button class="text-link" @click="inspect(row.id)">{{ row.name }}</button>
        </template>
      </el-table-column>
      <el-table-column label="保护级别" width="96">
        <template #default="{ row }">
          <span class="tag">{{ row.level }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="location" label="位置" min-width="170" show-overflow-tooltip />
      <el-table-column prop="ownerUnit" label="产权单位" min-width="150" show-overflow-tooltip />
      <el-table-column prop="ownership" label="性质" width="82" />
      <el-table-column label="权属状态" width="104">
        <template #default="{ row }">
          <span class="tag" :class="row.ownershipStatus === '权属清晰' ? '' : 'pending'">
            {{ row.ownershipStatus }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="面积（㎡）" width="104">
        <template #default="{ row }">
          {{ row.area ? Number(row.area).toLocaleString() : '—' }}
        </template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" width="112">
        <template #default="{ row }">
          <el-button link type="primary" @click="inspect(row.id)">详情</el-button>
          <el-button v-if="canEdit(row)" link type="primary" @click="edit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Paging :page="page" :size="size" :total="total" @change="changePage" />
  </section>
  <el-drawer :model-value="!!detail" title="产权详情" @close="closeDetail">
    <template v-if="detail">
      <div class="record-hero">
        <span class="tag">{{ detail.level }}</span>
        <h2>{{ detail.name }}</h2>
        <span>{{ detail.code }}</span>
      </div>
      <div class="actions property-detail-actions">
        <router-link
          v-if="session.has('dashboard:read')"
          :to="{ path: '/overview', query: { propertyId: detail.id } }"
          class="text-link"
        >
          在地图中查看
        </router-link>
        <el-button v-if="canEdit(detail)" link type="primary" @click="edit(detail)">
          编辑产权记录
        </el-button>
      </div>
      <dl class="detail-grid">
        <template
          v-for="[k, v] in [
            ['文物分类', detail.categoryName],
            ['区县', detail.district],
            ['所在位置', detail.location],
            ['产权单位', detail.ownerUnit],
            ['产权性质', detail.ownership],
            ['权属状态', detail.ownershipStatus],
            ['占地面积（㎡）', detail.area],
            ['经度', detail.longitude],
            ['纬度', detail.latitude],
            ['文物描述', detail.description],
            ['更新时间', dateText(detail.updatedAt)],
          ]"
          :key="String(k)"
        >
          <dt>{{ k }}</dt>
          <dd>{{ v ?? '—' }}</dd>
        </template>
      </dl>
    </template>
  </el-drawer>
  <el-dialog
    v-model="dialog"
    :title="editId ? '编辑产权记录' : '新增产权记录'"
    width="700px"
    destroy-on-close
  >
    <form class="form-grid" @submit.prevent="save">
      <label>
        文物编号
        <el-input v-model="form.code" required maxlength="40" />
      </label>
      <label>
        古名居名称
        <el-autocomplete
          v-model="form.name"
          :fetch-suggestions="fetchNames"
          value-key="value"
          placeholder="可输入新名称，或从已有档案中选择"
          :trigger-on-focus="true"
          :debounce="250"
          clearable
        />
      </label>
      <label>
        文物分类
        <el-select v-model="form.categoryId" placeholder="选择分类">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </label>
      <label>
        保护级别
        <el-select v-model="form.level" filterable allow-create default-first-option>
          <el-option v-for="l in levels" :key="l" :value="l" />
        </el-select>
      </label>
      <label>
        区县
        <el-select v-model="form.district">
          <el-option v-for="d in districts" :key="d" :value="d" />
        </el-select>
      </label>
      <label>
        所在位置
        <el-input v-model="form.location" required maxlength="200" />
      </label>
      <label>
        产权单位
        <el-input v-model="form.ownerUnit" required maxlength="120" />
      </label>
      <label>
        产权性质
        <el-select v-model="form.ownership">
          <el-option v-for="o in ['国有', '集体', '私有', '其他']" :key="o" :value="o" />
        </el-select>
      </label>
      <label>
        权属状态
        <el-select v-model="form.ownershipStatus">
          <el-option v-for="o in ['权属清晰', '存在争议', '手续办理中']" :key="o" :value="o" />
        </el-select>
      </label>
      <label>
        占地面积（㎡）
        <el-input-number v-model="form.area" :min="0" :precision="2" />
      </label>
      <label>
        经度（WGS84）
        <el-input-number
          v-model="form.longitude"
          :min="-180"
          :max="180"
          :step="0.001"
          :precision="6"
        />
      </label>
      <label>
        纬度（WGS84）
        <el-input-number
          v-model="form.latitude"
          :min="-90"
          :max="90"
          :step="0.001"
          :precision="6"
        />
      </label>
      <label class="full">
        文物描述
        <el-input type="textarea" v-model="form.description" :rows="3" maxlength="2000" />
      </label>
      <el-alert v-if="formError" class="full" type="error" :title="formError" :closable="false" />
      <div class="actions full">
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="busy" native-type="submit">保存产权记录</el-button>
      </div>
    </form>
  </el-dialog>
</template>
