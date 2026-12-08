<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api, errorText, dateText, type Archive, type Category } from '../api'
import { usePaged } from '../paged'
import { useSession } from '../session'
import PageTitle from '../components/PageTitle.vue'
import ErrorBox from '../components/ErrorBox.vue'
import Paging from '../components/Paging.vue'
const session = useSession(),
  route = useRoute(),
  property = route.path === '/property'
const categories = ref<Category[]>([]),
  categoryId = ref<number>(),
  level = ref(''),
  district = ref('')
const { rows, total, page, size, keyword, error, loading, load, search } = usePaged<Archive>(
  '/archives',
  () => ({ level: level.value, district: district.value, categoryId: categoryId.value }),
)
const levels = ['国家级', '省级', '市级', '县级', '未定级'],
  districts = ['城区', '泽州县', '高平市', '阳城县', '陵川县', '沁水县']
const catError = ref('')
async function loadCats() {
  try {
    categories.value = await api<Category[]>('/categories')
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
  categoryId: undefined as number | undefined,
  district: '',
  location: '',
  level: '',
  ownerUnit: '',
  ownership: '',
  ownershipStatus: '',
  area: 0,
  description: '',
  version: undefined as number | undefined,
})
const form = ref(blank())
const title = computed(() => (property ? '产权台账' : '古名物档案'))
function edit(row?: Archive) {
  editId.value = row?.id
  form.value = row ? { ...row } : { ...blank() }
  formError.value = ''
  dialog.value = true
}
function canEdit(row: Archive) {
  return (
    session.has('archive:write') &&
    (session.has('archive:manage') || row.creatorId === session.user?.id)
  )
}
async function inspect(id: number) {
  try {
    detail.value = await api<Archive>('/archives/' + id)
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
async function save() {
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
      district,
      location,
      level,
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
        district,
        location,
        level,
        ownerUnit,
        ownership,
        ownershipStatus,
        area,
        description,
        version,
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
    :title="title"
    :description="
      property
        ? '查看权属单位、产权性质与登记状态。'
        : '检索古名物档案，维护保护级别、所在地与权属信息。'
    "
  >
    <el-button v-if="session.has('archive:write')" type="primary" :icon="Plus" @click="edit()">
      新增档案
    </el-button>
  </PageTitle>
  <ErrorBox v-if="catError" :message="catError" @retry="loadCats" />
  <section class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        placeholder="搜索名称、编号或位置"
        clearable
        aria-label="搜索档案"
      />
      <el-select
        v-model="categoryId"
        placeholder="全部分类"
        clearable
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
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无匹配档案" row-key="id">
      <el-table-column prop="code" label="档案编号" min-width="115" />
      <el-table-column label="古名物名称" min-width="160">
        <template #default="{ row }">
          <button class="text-link" @click="inspect(row.id)">{{ row.name }}</button>
        </template>
      </el-table-column>
      <el-table-column
        :prop="property ? 'ownerUnit' : 'categoryName'"
        :label="property ? '权属单位' : '档案分类'"
        min-width="110"
      />
      <el-table-column prop="district" label="区县" min-width="86" />
      <el-table-column label="保护级别" min-width="95">
        <template #default="{ row }">
          <span class="tag">{{ row.level }}</span>
        </template>
      </el-table-column>
      <el-table-column
        :prop="property ? 'ownership' : 'ownershipStatus'"
        :label="property ? '产权性质' : '权属状态'"
        min-width="100"
      />
      <el-table-column fixed="right" label="操作" width="112">
        <template #default="{ row }">
          <el-button link type="primary" @click="inspect(row.id)">详情</el-button>
          <el-button v-if="canEdit(row)" link type="primary" @click="edit(row)">编辑</el-button>
        </template>
      </el-table-column>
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
  <el-drawer :model-value="!!detail" title="档案详情" @close="detail = undefined">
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
            ['权属单位', detail.ownerUnit],
            ['产权性质', detail.ownership],
            ['权属状态', detail.ownershipStatus],
            ['占地面积（㎡）', detail.area],
            ['档案描述', detail.description],
            ['更新时间', dateText(detail.updatedAt)],
          ]"
          :key="String(k)"
        >
          <dt>{{ k }}</dt>
          <dd>{{ v || '—' }}</dd>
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
        古名物名称
        <el-input v-model="form.name" required maxlength="120" />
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
        权属单位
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
      <label class="full">
        档案描述
        <el-input type="textarea" v-model="form.description" :rows="3" maxlength="2000" />
      </label>
      <el-alert v-if="formError" class="full" type="error" :title="formError" :closable="false" />
      <div class="actions full">
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="busy" native-type="submit">保存档案</el-button>
      </div>
    </form>
  </el-dialog>
</template>
