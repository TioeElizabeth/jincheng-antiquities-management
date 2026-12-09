<script setup lang="ts">
import {
  getArchive,
  getArchiveNames,
  getCategories,
  getNextArchiveCode,
} from '@/api/heritage/archive'
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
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

const property = useRoute().path === '/property'
const categoryId = ref<number>()
const session = useSession()
const levels = ['国保', '省保', '市县保', '未定级']
const districts = ['城区', '泽州县', '高平市', '阳城县', '陵川县', '沁水县']
const level = ref('')
const district = ref('')
const categories = ref<Category[]>([])
const catError = ref('')
const { rows, total, page, size, keyword, error, loading, load, search, changePage } =
  usePaged<Archive>('/archives', () => ({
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
      form.value.code = await getNextArchiveCode()
    } catch {
      form.value.code = ''
    }
  }
}
type NameOption = { value: string }
async function fetchNames(queryString: string, callback: (items: NameOption[]) => void) {
  try {
    const result = await getArchiveNames(queryString)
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
async function inspect(id: number) {
  try {
    detail.value = await getArchive(id)
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
async function save() {
  if (!form.value.code.trim()) {
    formError.value = '请填写档案编号'
    return
  }
  if (!form.value.name.trim()) {
    formError.value = '请填写古名居名称'
    return
  }
  if (!form.value.categoryId || !form.value.district || !form.value.level) {
    formError.value = '请选择档案分类、所属区县和保护级别'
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
      '/archives' + (editId.value ? '/' + editId.value : ''),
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
    ElMessage.success('档案已保存')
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
    :title="property ? '产权台账' : '古名居档案'"
    :description="
      property ? '查看权属单位、产权性质和登记状态。' : '按名称、位置、区县与保护级别查阅档案。'
    "
  >
    <ExportButton
      :path="
        query('/exports/archives', {
          keyword,
          level,
          district,
          scope: property ? 'property' : 'archive',
        })
      "
      :name="property ? '台账' : '档案'"
    />
    <el-button v-if="session.has('archive:write')" type="primary" :icon="Plus" @click="edit()">
      {{ property ? '新增产权记录' : '新增档案' }}
    </el-button>
  </PageTitle>
  <ErrorBox v-if="catError" :message="catError" @retry="loadCats" />
  <section class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        :placeholder="property ? '搜索名称、位置或权属单位' : '搜索名称、编号或位置'"
        clearable
        aria-label="搜索产权记录"
      />
      <el-select
        v-if="!property"
        v-model="categoryId"
        clearable
        placeholder="全部分类"
        aria-label="档案分类"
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
      <el-table-column v-if="!property" prop="code" label="档案编号" min-width="140" />
      <el-table-column v-if="!property" prop="categoryName" label="档案分类" min-width="90" />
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
  <el-drawer
    :model-value="!!detail"
    :title="property ? '产权详情' : '档案详情'"
    @close="detail = undefined"
  >
    <template v-if="detail">
      <div class="record-hero">
        <span class="tag">{{ detail.level }}</span>
        <h2>{{ detail.name }}</h2>
        <span>{{ detail.code }}</span>
      </div>
      <dl class="detail-grid">
        <template
          v-for="[k, v] in [
            ['档案分类', detail.categoryName],
            ['区县', detail.district],
            ['所在位置', detail.location],
            ['产权单位', detail.ownerUnit],
            ['产权性质', detail.ownership],
            ['权属状态', detail.ownershipStatus],
            ['占地面积（㎡）', detail.area],
            ['经度', detail.longitude],
            ['纬度', detail.latitude],
            ['档案描述', detail.description],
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
    :title="editId ? '编辑档案' : '新增档案'"
    width="700px"
    destroy-on-close
  >
    <form class="form-grid" @submit.prevent="save">
      <label>
        档案编号
        <el-input v-model="form.code" required maxlength="40" />
      </label>
      <label>
        古名居名称
        <el-autocomplete
          v-if="!property"
          v-model="form.name"
          :fetch-suggestions="fetchNames"
          value-key="value"
          placeholder="可输入新名称，或从已有档案中选择"
          :trigger-on-focus="true"
          :debounce="250"
          clearable
        />
        <el-input v-else v-model="form.name" required maxlength="120" />
      </label>
      <label>
        档案分类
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
        档案描述
        <el-input type="textarea" v-model="form.description" :rows="3" maxlength="2000" />
      </label>
      <el-alert v-if="formError" class="full" type="error" :title="formError" :closable="false" />
      <div class="actions full">
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="busy" native-type="submit">
          {{ property ? '保存产权记录' : '保存档案' }}
        </el-button>
      </div>
    </form>
  </el-dialog>
</template>
