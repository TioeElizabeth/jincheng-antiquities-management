<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search, Upload, Download } from '@element-plus/icons-vue'
import {
  api,
  query,
  download,
  dateText,
  errorText,
  type Case,
  type Page,
  type Archive,
  type Category,
} from '../api'
import { usePaged } from '../paged'
import { useSession } from '../session'
import { pages } from '../menu'
import PageTitle from '../components/PageTitle.vue'
import ErrorBox from '../components/ErrorBox.vue'
import Paging from '../components/Paging.vue'
const id = useRoute().path.slice(1),
  session = useSession()
const resource = ['resources', 'downloads', 'upload', 'publish'].includes(id),
  kind =
    id === 'changes'
      ? 'PROPERTY'
      : id === 'downloads'
        ? 'DOWNLOAD'
        : resource
          ? 'RESOURCE'
          : 'HAZARD'
const myDownloads = ref(false),
  status = ref('')
const lanes: Record<string, string> = {
  resources: '已上架',
  publish: '待审核',
  review: '待初审,待复核',
  rectify: '待整改',
  accept: '待验收初审,待验收复核',
}
const descriptions: Record<string, string> = {
  changes: '登记权属变更，经初审与复核后更新产权台账。',
  resources: '浏览已上架资源，提交使用申请并下载获批文件。',
  downloads: '核对资源使用用途，审核下载申请。',
  upload: '上传资源文件，选择所属目录并提交审核。',
  publish: '审核挂接文件的内容、格式与归档目录。',
  hazards: '查询隐患点位、风险等级及治理进度。',
  report: '登记现场发现的隐患，跟踪上报进度。',
  review: '对上报材料进行初审与复核。',
  rectify: '填报整改过程与结果，提交后进入验收。',
  accept: '核验整改成效，完成两级验收后归档。',
}
const statuses =
  kind === 'PROPERTY'
    ? ['待初审', '待复核', '已生效', '已退回']
    : kind === 'HAZARD'
      ? ['待初审', '待复核', '待整改', '待验收初审', '待验收复核', '已闭环', '已退回']
      : kind === 'DOWNLOAD'
        ? ['待审核', '已通过', '已驳回']
        : ['待审核', '已上架', '已驳回']
const { rows, total, page, size, keyword, error, loading, load, search } = usePaged<Case>(
  '/cases',
  () => ({
    kind: myDownloads.value ? 'DOWNLOAD' : kind,
    status: myDownloads.value ? '' : status.value || lanes[id],
    mine: myDownloads.value || undefined,
  }),
)
const canWrite = computed(() => session.has(resource ? 'resource:write' : 'workflow:write'))
const canCreate = computed(
  () => canWrite.value && ['changes', 'report', 'hazards', 'upload'].includes(id),
)
const canReview = computed(() => session.has(resource ? 'resource:review' : 'workflow:review'))
const title = pages.find((p) => p.id === id)?.name
const showStatus = computed(() => !myDownloads.value && (!lanes[id] || lanes[id].includes(',')))
const selectable = computed(() => (lanes[id] ? lanes[id].split(',') : statuses))
const createTitle =
  kind === 'PROPERTY' ? '发起产权变更' : kind === 'RESOURCE' ? '挂接资源' : '上报隐患'
const directories = ref<Category[]>([]),
  archives = ref<Archive[]>([]),
  lookupError = ref(''),
  lookupBusy = ref(false)
let lookupSeq = 0
async function lookup(keyword = '') {
  const seq = ++lookupSeq
  lookupBusy.value = true
  lookupError.value = ''
  try {
    const res = await api<Page<Archive>>(query('/archives', { page: 1, size: 30, keyword }))
    if (seq === lookupSeq) archives.value = res.list
  } catch (e) {
    if (seq === lookupSeq) lookupError.value = errorText(e)
  } finally {
    if (seq === lookupSeq) lookupBusy.value = false
  }
}
const dialog = ref(false),
  busy = ref(false),
  formError = ref(''),
  file = ref<File>(),
  fileId = ref<number>(),
  formKind = ref(kind)
const empty = () => ({
  title: '',
  description: '',
  archiveId: undefined as number | undefined,
  newOwner: '',
  category: '',
  severity: '',
  directoryId: undefined as number | undefined,
  resourceId: undefined as number | undefined,
})
const form = ref(empty())
async function create(row?: Case) {
  form.value = empty()
  formKind.value = row ? 'DOWNLOAD' : kind
  if (row) {
    form.value.resourceId = row.id
    form.value.title = row.title + ' · 使用申请'
  }
  file.value = undefined
  fileId.value = undefined
  formError.value = ''
  lookupError.value = ''
  dialog.value = true
  if (['HAZARD', 'PROPERTY'].includes(formKind.value)) await lookup()
  if (formKind.value === 'RESOURCE')
    try {
      directories.value = await api<Category[]>('/directories')
    } catch (e) {
      formError.value = errorText(e)
    }
}
function pick(e: Event) {
  file.value = (e.target as HTMLInputElement).files?.[0]
  fileId.value = undefined
}
async function save() {
  const k = formKind.value,
    f = form.value
  if (
    ((k === 'HAZARD' || k === 'PROPERTY') && !f.archiveId) ||
    (k === 'HAZARD' && (!f.category || !f.severity)) ||
    (k === 'RESOURCE' && !f.directoryId)
  ) {
    formError.value = '请补全关联档案、目录或隐患分类'
    return
  }
  busy.value = true
  formError.value = ''
  try {
    if (file.value && !fileId.value) {
      const body = new FormData()
      body.append('file', file.value)
      fileId.value = (await api<{ id: number }>('/files', 'POST', body)).id
    }
    await api('/cases', 'POST', { ...f, kind: k, fileId: fileId.value })
    dialog.value = false
    ElMessage.success('已提交')
    await load()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
const detail = ref<Case>(),
  action = ref(''),
  note = ref(''),
  actionError = ref('')
async function inspect(row: Case) {
  try {
    detail.value = await api<Case>('/cases/' + row.id)
    action.value = ''
    actionError.value = ''
    note.value = ''
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
const actionLabels: Record<string, string> = {
  APPROVE: '通过审核',
  REJECT: '退回审批',
  RECTIFY: '提交整改结果',
  RESUBMIT: '重新提交',
  CREATE: '提交申请',
}
const actions = computed(() => {
  const r = detail.value
  if (!r) return []
  const mine = r.creatorId === session.user?.id
  if (
    canReview.value &&
    !mine &&
    ['待审核', '待初审', '待复核', '待验收初审', '待验收复核'].includes(r.status)
  ) {
    if (['待复核', '待验收复核'].includes(r.status) && r.lastReviewerId === session.user?.id)
      return []
    return ['APPROVE', 'REJECT']
  }
  if (mine && canWrite.value && r.status === '待整改') return ['RECTIFY']
  if (mine && canWrite.value && r.status === '已退回') return ['RESUBMIT']
  return []
})
async function submitAction() {
  if (!detail.value) return
  busy.value = true
  actionError.value = ''
  try {
    await api('/cases/' + detail.value.id + '/actions', 'POST', {
      action: action.value,
      note: note.value,
    })
    detail.value = undefined
    ElMessage.success('处理结果已保存')
    await load()
  } catch (e) {
    actionError.value = errorText(e)
  } finally {
    busy.value = false
  }
}
async function fetchFile(row: Case, attachment = false) {
  try {
    await download('/cases/' + row.id + (attachment ? '/attachment' : '/download'), row.title)
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
function tagClass(s: string) {
  return s.includes('退') || s === '已驳回' ? 'danger' : s.startsWith('待') ? 'pending' : ''
}
</script>
<template>
  <PageTitle :title="title || ''" :description="descriptions[id]">
    <el-button v-if="canCreate" :icon="Plus" type="primary" @click="create()">
      {{ createTitle }}
    </el-button>
  </PageTitle>
  <section class="panel">
    <div v-if="id === 'resources'" class="tabs">
      <button
        :class="{ active: !myDownloads }"
        @click="
          myDownloads = false
          search()
        "
      >
        已上架资源
      </button>
      <button
        :class="{ active: myDownloads }"
        @click="
          myDownloads = true
          search()
        "
      >
        我的下载申请
      </button>
    </div>
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        placeholder="按名称检索"
        aria-label="检索记录"
        clearable
      />
      <el-select
        v-if="showStatus"
        v-model="status"
        placeholder="全部状态"
        clearable
        aria-label="状态"
        @change="search"
      >
        <el-option v-for="s in selectable" :key="s" :value="s" />
      </el-select>
      <el-button native-type="submit">查询</el-button>
    </form>
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无符合条件的记录">
      <el-table-column label="事项名称" min-width="190">
        <template #default="{ row }">
          <button class="text-link" @click="inspect(row)">{{ row.title }}</button>
        </template>
      </el-table-column>
      <el-table-column v-if="!resource" prop="archiveName" label="关联档案" min-width="126" />
      <el-table-column v-if="kind === 'HAZARD'" prop="severity" label="隐患等级" width="95" />
      <el-table-column prop="creatorName" label="提交人" min-width="100" />
      <el-table-column label="状态" min-width="112">
        <template #default="{ row }">
          <span class="tag" :class="tagClass(row.status)">{{ row.status }}</span>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" min-width="150">
        <template #default="{ row }">{{ dateText(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" :width="id === 'resources' ? 150 : 80">
        <template #default="{ row }">
          <el-button link type="primary" @click="inspect(row)">详情</el-button>
          <el-button
            v-if="id === 'resources' && !myDownloads && session.has('resource:apply')"
            link
            type="primary"
            @click="create(row)"
          >
            申请使用
          </el-button>
          <el-button
            v-if="
              row.kind === 'DOWNLOAD' &&
              row.status === '已通过' &&
              row.creatorId === session.user?.id
            "
            link
            type="primary"
            @click="fetchFile(row)"
          >
            下载
          </el-button>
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
  <el-dialog
    v-model="dialog"
    :title="formKind === 'DOWNLOAD' ? '资源使用申请' : createTitle"
    width="600px"
    destroy-on-close
  >
    <form class="stack" @submit.prevent="save">
      <label>
        事项名称
        <el-input v-model="form.title" required maxlength="150" />
      </label>
      <label v-if="['PROPERTY', 'HAZARD'].includes(formKind)">
        关联档案
        <el-select
          v-model="form.archiveId"
          filterable
          remote
          :remote-method="lookup"
          :loading="lookupBusy"
          placeholder="输入名称检索档案"
        >
          <el-option
            v-for="r in archives"
            :key="r.id"
            :label="r.name + ' · ' + r.code"
            :value="r.id"
          />
        </el-select>
      </label>
      <ErrorBox v-if="lookupError" :message="lookupError" @retry="lookup()" />
      <template v-if="formKind === 'PROPERTY'">
        <label>
          变更类型
          <el-select v-model="form.category">
            <el-option v-for="v in ['归属调整', '使用权划转', '移交']" :key="v" :value="v" />
          </el-select>
        </label>
        <label>
          变更后权属单位
          <el-input v-model="form.newOwner" required maxlength="160" />
        </label>
      </template>
      <div class="form-grid" v-if="formKind === 'HAZARD'">
        <label>
          隐患类型
          <el-select v-model="form.category">
            <el-option
              v-for="v in ['文物本体病害', '环境风险', '安防缺失', '其他']"
              :key="v"
              :value="v"
            />
          </el-select>
        </label>
        <label>
          隐患等级
          <el-select v-model="form.severity">
            <el-option v-for="v in ['一级', '二级', '三级']" :key="v" :value="v" />
          </el-select>
        </label>
      </div>
      <template v-if="formKind === 'RESOURCE'">
        <label>
          挂接目录
          <el-select v-model="form.directoryId" filterable>
            <el-option v-for="d in directories" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </label>
        <label>
          资源类型
          <el-select v-model="form.category">
            <el-option
              v-for="v in ['影像资料', '测绘图纸', '三维模型', '文档资料']"
              :key="v"
              :value="v"
            />
          </el-select>
        </label>
      </template>
      <label>
        {{ formKind === 'DOWNLOAD' ? '使用用途' : '事项说明' }}
        <el-input v-model="form.description" type="textarea" :rows="3" required maxlength="2000" />
      </label>
      <label v-if="formKind !== 'DOWNLOAD'">
        {{
          formKind === 'HAZARD'
            ? '佐证材料（选填）'
            : formKind === 'PROPERTY'
              ? '变更佐证材料'
              : '资源文件'
        }}
        <input type="file" :required="formKind !== 'HAZARD'" @change="pick" />
      </label>
      <el-alert v-if="formError" :title="formError" type="error" :closable="false" />
      <div class="actions">
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" native-type="submit" :loading="busy">提交</el-button>
      </div>
    </form>
  </el-dialog>
  <el-drawer :model-value="!!detail" title="事项详情" @close="detail = undefined">
    <template v-if="detail">
      <div class="record-hero">
        <span class="tag" :class="tagClass(detail.status)">{{ detail.status }}</span>
        <h2>{{ detail.title }}</h2>
        <span>{{ detail.creatorName }} · {{ dateText(detail.createdAt) }}</span>
      </div>
      <dl class="detail-grid">
        <template
          v-for="[name, v] in [
            ['关联档案', detail.archiveName],
            ['类别', detail.category],
            ['等级', detail.severity],
            ['原权属单位', detail.oldOwner],
            ['新权属单位', detail.newOwner],
            ['说明', detail.description],
          ].filter((pair) => pair[1])"
          :key="name"
        >
          <dt>{{ name }}</dt>
          <dd>{{ v }}</dd>
        </template>
      </dl>
      <el-button
        v-if="detail.fileId && (canReview || detail.creatorId === session.user?.id)"
        :icon="Download"
        @click="fetchFile(detail, true)"
      >
        下载附件
      </el-button>
      <h3>流转记录</h3>
      <ul v-if="detail.history?.length" class="timeline">
        <li v-for="(h, n) in detail.history" :key="n">
          <b>{{ actionLabels[h.action] || h.action }}</b>
          · {{ h.actorName }}
          <p>{{ h.note }}</p>
          <small>{{ dateText(h.createdAt) }}</small>
        </li>
      </ul>
      <p v-else class="muted">暂无流转记录</p>
      <div v-if="actions.length && !action" class="actions">
        <el-button
          v-for="a in actions"
          :key="a"
          :type="a === 'REJECT' ? 'default' : 'primary'"
          @click="action = a"
        >
          {{ actionLabels[a] }}
        </el-button>
      </div>
      <form v-if="action" class="stack" @submit.prevent="submitAction">
        <label>
          {{ actionLabels[action] }} · 处理说明
          <el-input v-model="note" required type="textarea" maxlength="1000" :rows="3" />
        </label>
        <el-alert v-if="actionError" :title="actionError" type="error" :closable="false" />
        <div class="actions">
          <el-button @click="action = ''">取消</el-button>
          <el-button type="primary" native-type="submit" :loading="busy">确认提交</el-button>
        </div>
      </form>
    </template>
  </el-drawer>
</template>
