<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search, Upload, Download } from '@element-plus/icons-vue'
import { api, query, download, dateText, errorText } from '@/config/axios/request'
import { type Case } from '@/api/heritage/workflow'
import { type Page } from '@/types/page'
import { type Archive, type Category } from '@/api/heritage/archive'
import { usePaged } from '@/hooks/usePaged'
import { useSession } from '@/store/modules/user'
import { pages } from '@/router/modules/menu'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import Paging from '@/components/Paging.vue'
import ExportButton from '@/components/ExportButton.vue'
const route = useRoute()
const id = route.path.slice(1),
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
const directoryFilter = ref(Number(route.query.directoryId) || undefined)
const lanes: Record<string, string> = {
  resources: '已上架',
  publish: '待审核',
  review: '待初审,待复核',
  rectify: '待整改填报',
  accept: '待验收初审,待验收复核',
}
const descriptions: Record<string, string> = {
  changes: '文化站站长登记权属变更，自动抄送市 / 县文物科复核。',
  resources: '浏览已上架数字资源，提交使用申请并下载获批文件。',
  downloads: '市 / 县文物科审批资源使用申请，通过后方可下载。',
  upload: '市 / 县文物科上传资源文件，选择归档目录。',
  publish: '市 / 县文物科审核资源内容、格式与归档目录。',
  hazards: '查看隐患点位、类型、等级及整改闭环进度。',
  report: '文保员登记巡查发现的隐患，提交文化站站长初审。',
  review: '文化站站长初审，市 / 县文物科复核后确认立项。',
  rectify: '责任文保员填报整改过程与结果，提交验收。',
  accept: '站长验收初审、市 / 县文物科复核，闭环归档。',
}
const statuses =
  kind === 'PROPERTY'
    ? ['待初审', '待复核', '已生效', '已退回']
    : kind === 'HAZARD'
      ? ['待初审', '待复核', '待整改填报', '待验收初审', '待验收复核', '已闭环', '已退回']
      : kind === 'DOWNLOAD'
        ? ['待审核', '已通过', '已驳回']
        : ['待审核', '已上架', '已驳回']
const { rows, total, page, size, keyword, error, loading, load, search, changePage } =
  usePaged<Case>('/cases', () => ({
    kind: myDownloads.value ? 'DOWNLOAD' : kind,
    status: myDownloads.value ? '' : status.value || lanes[id],
    mine: myDownloads.value || id === 'report' || id === 'rectify' || undefined,
    directoryId: myDownloads.value ? undefined : directoryFilter.value,
  }))
const writePermission = computed(() =>
  kind === 'PROPERTY'
    ? 'property:write'
    : kind === 'HAZARD'
      ? 'hazard:write'
      : kind === 'RESOURCE'
        ? 'resource:write'
        : 'resource:apply',
)
const canWrite = computed(() => session.has(writePermission.value))
const canCreate = computed(() => canWrite.value && ['changes', 'report', 'upload'].includes(id))
const canReview = computed(() => session.has(resource ? 'resource:review' : 'workflow:review'))
/** 初审由文化站站长完成，复核按文物级别分市、县两级。 */
function showDownloads(own: boolean) {
  myDownloads.value = own
  search()
}
function reviewStepAllowed(status: string, level?: string) {
  if (resource) return session.has('resource:review')
  if (status.includes('复核')) {
    const city = ['国保', '省保', '国家级', '省级'].includes(level || '')
    return session.has(city ? 'workflow:review:final:city' : 'workflow:review:final:county')
  }
  return session.has('workflow:review:first')
}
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
async function loadDirectories() {
  directories.value = await api<Category[]>('/directories')
}
onMounted(async () => {
  if (id === 'resources') {
    try {
      await loadDirectories()
    } catch (e) {
      ElMessage.error(errorText(e))
    }
  }
  const caseId = Number(route.query.caseId)
  if (Number.isSafeInteger(caseId) && caseId > 0) await inspect({ id: caseId })
})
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
  part: '',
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
      await loadDirectories()
    } catch (e) {
      formError.value = errorText(e)
    }
}
function pick(e: Event) {
  file.value = (e.target as HTMLInputElement).files?.[0]
  fileId.value = undefined
}
async function uploadSelected() {
  if (!file.value || fileId.value) return fileId.value
  const body = new FormData()
  body.append('file', file.value)
  fileId.value = (await api<{ id: number }>('/files', 'POST', body)).id
  return fileId.value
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
    await api('/cases', 'POST', { ...f, kind: k, fileId: await uploadSelected() })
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
const resultText = ref('')
async function inspect(row: Pick<Case, 'id'>) {
  try {
    detail.value = await api<Case>('/cases/' + row.id)
    action.value = ''
    actionError.value = ''
    note.value = ''
    resultText.value = ''
    file.value = undefined
    fileId.value = undefined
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
  const reviewable = ['待审核', '待初审', '待复核', '待验收初审', '待验收复核']
  if (
    !mine &&
    canReview.value &&
    reviewable.includes(r.status) &&
    reviewStepAllowed(r.status, r.archiveLevel)
  ) {
    if (['待复核', '待验收复核'].includes(r.status) && r.lastReviewerId === session.user?.id)
      return []
    return ['APPROVE', 'REJECT']
  }
  if (mine && canWrite.value && r.status === '待整改填报') return ['RECTIFY']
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
      result: action.value === 'RECTIFY' ? resultText.value : undefined,
      fileId: ['RECTIFY', 'RESUBMIT'].includes(action.value) ? await uploadSelected() : undefined,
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
async function evidence(eventId: number) {
  if (!detail.value) return
  try {
    await download('/cases/' + detail.value.id + '/history/' + eventId + '/attachment', '流转材料')
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
</script>
<template>
  <PageTitle :title="title || ''" :description="descriptions[id]">
    <ExportButton
      v-if="id === 'hazards'"
      :path="query('/exports/hazards', { keyword, status })"
      name="台账"
    />
    <el-button v-if="canCreate" :icon="Plus" type="primary" @click="create()">
      {{ createTitle }}
    </el-button>
  </PageTitle>
  <section class="panel">
    <div v-if="id === 'resources'" class="tabs">
      <button :class="{ active: !myDownloads }" @click="showDownloads(false)">已上架资源</button>
      <button :class="{ active: myDownloads }" @click="showDownloads(true)">我的下载申请</button>
    </div>
    <form class="filters" @submit.prevent="search">
      <el-select
        v-if="id === 'resources' && !myDownloads"
        v-model="directoryFilter"
        placeholder="全部资源目录"
        aria-label="资源目录筛选"
        clearable
        filterable
        @change="search"
      >
        <el-option v-for="d in directories" :key="d.id" :label="d.name" :value="d.id" />
      </el-select>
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
      <el-table-column
        v-if="kind === 'RESOURCE' && !myDownloads"
        prop="directoryName"
        label="所属目录"
        min-width="120"
      />
      <el-table-column
        v-if="kind === 'DOWNLOAD' || myDownloads"
        prop="resourceName"
        label="申请资源"
        min-width="140"
      />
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
              row.creatorId === session.user?.id &&
              session.has('resource:apply')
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
    <Paging :page="page" :size="size" :total="total" @change="changePage" />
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
        <p class="muted" v-if="form.archiveId">
          当前权属单位 · {{ archives.find((a) => a.id === form.archiveId)?.ownerUnit }}
        </p>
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
      <label v-if="formKind === 'HAZARD'">
        隐患点位
        <el-input v-model="form.part" maxlength="160" placeholder="例如皇城相府 · 内城城墙东北段" />
      </label>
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
        {{
          formKind === 'DOWNLOAD'
            ? '使用用途'
            : formKind === 'PROPERTY'
              ? '变更事由'
              : formKind === 'HAZARD'
                ? '隐患描述'
                : '资源说明'
        }}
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
            ['文物级别', detail.archiveLevel],
            ['隐患点位', detail.part],
            ['所属目录', detail.directoryName],
            ['资源文件', detail.fileName],
            ['文件大小', detail.fileSize ? Math.ceil(detail.fileSize / 1024) + ' KiB' : ''],
            ['申请资源', detail.resourceName],
            ['类型', detail.category],
            ['隐患等级', detail.severity],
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
          <p v-if="h.resultText">整改结果 · {{ h.resultText }}</p>
          <el-button
            v-if="h.fileId && (canReview || detail.creatorId === session.user?.id)"
            link
            type="primary"
            @click="evidence(h.id)"
          >
            查看补充材料
          </el-button>
          <small>{{ dateText(h.createdAt) }}</small>
        </li>
      </ul>
      <p v-else class="muted">暂无流转记录</p>
      <template v-if="detail.kind === 'RESOURCE'">
        <h3>下载记录</h3>
        <el-table :data="detail.downloads || []" empty-text="暂无可见下载记录">
          <el-table-column prop="actorName" label="下载人" />
          <el-table-column label="下载时间">
            <template #default="{ row }">{{ dateText(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
      </template>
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
        <label v-if="action === 'RECTIFY'">
          整改结果
          <el-input v-model="resultText" type="textarea" required maxlength="2000" />
        </label>
        <label v-if="['RECTIFY', 'RESUBMIT'].includes(action)">
          补充材料（选填，最多 4 MiB）
          <input type="file" @change="pick" />
        </label>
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
