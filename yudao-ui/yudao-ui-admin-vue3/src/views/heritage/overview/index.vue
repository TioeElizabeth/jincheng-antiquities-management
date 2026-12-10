<script setup lang="ts">
import { computed, defineAsyncComponent, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Clock, FullScreen, Refresh } from '@element-plus/icons-vue'
import { useSession } from '@/store/modules/user'
import { districtName, jinchengDistricts } from '@/api/heritage/districts'
import { api, dateText, errorText } from '@/config/axios/request'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'

type Metric = { name: string; value: number }
interface OverviewStats {
  archiveCount: number
  resourceCount: number
  hazardCount: number
  guardianCount: number
  byDistrict: Metric[]
  byLevel: Metric[]
  bySeverity: Metric[]
  byResourceType: Metric[]
  hazardPointIds?: { id: number }[]
  recentHazards?: {
    id: number
    title: string
    status: string
    severity: string
    updatedAt: string
  }[]
}
const Map3D = defineAsyncComponent(() => import('@/components/Map3D.vue'))
const CourtyardModel = defineAsyncComponent(() => import('@/components/CourtyardModel.vue'))
const session = useSession()
const screen = ref<HTMLElement>()
const scene = ref('map')
const activeDistrict = ref('')
const stats = ref<OverviewStats>()
const updated = ref<Date>()
const loading = ref(false)
const error = ref('')
const fullscreen = ref(false)
const refreshKey = ref(0)
const formatter = new Intl.DateTimeFormat('zh-CN', {
  dateStyle: 'short',
  timeStyle: 'short',
  timeZone: 'Asia/Shanghai',
})
async function load() {
  loading.value = true
  error.value = ''
  try {
    stats.value = await api<OverviewStats>('/dashboard')
    updated.value = new Date()
    refreshKey.value++
  } catch (e) {
    error.value = errorText(e)
  } finally {
    loading.value = false
  }
}
const cards = computed(() => [
  { label: '文物建筑', value: stats.value?.archiveCount, unit: '处' },
  { label: '已上架数字资源', value: stats.value?.resourceCount, unit: '件' },
  { label: '未闭环隐患', value: stats.value?.hazardCount, unit: '条' },
  { label: '登记文保员', value: stats.value?.guardianCount, unit: '人' },
])
const districtRows = computed(() => {
  const totals = new Map<string, number>(jinchengDistricts.map((name) => [name, 0]))
  for (const row of stats.value?.byDistrict ?? []) {
    const name = districtName(row.name)
    totals.set(name, (totals.get(name) ?? 0) + row.value)
  }
  return [...totals].map(([name, value]) => ({ name, value })).sort((a, b) => b.value - a.value)
})
const maximum = computed(() => Math.max(1, ...districtRows.value.map((row) => row.value)))
function pickDistrict(name: string) {
  if (!session.has('archive:read')) return
  scene.value = 'map'
  activeDistrict.value = activeDistrict.value === name ? '' : name
}
const mutedColors = ['#dd7968', '#e7ad65', '#69bd99', '#87a6c5']
const riskParts = computed(() => {
  const rows = stats.value?.bySeverity ?? []
  const total = rows.reduce((sum, row) => sum + row.value, 0)
  let position = 0
  return rows.map((row, i) => {
    const begin = position
    position += total ? (row.value / total) * 100 : 0
    const tone =
      ({ 一级: '#dd7968', 二级: '#e7ad65', 三级: '#69bd99' } as Record<string, string>)[row.name] ??
      mutedColors[i % mutedColors.length]
    return { ...row, tone, range: tone + ' ' + begin + '% ' + position + '%' }
  })
})
const donut = computed(() =>
  riskParts.value.length
    ? 'conic-gradient(' + riskParts.value.map((row) => row.range).join(',') + ')'
    : '#465043',
)
const hazardIds = computed(() => stats.value?.hazardPointIds?.map((row) => row.id))
function syncFullscreen() {
  fullscreen.value = document.fullscreenElement === screen.value
}
async function toggleFullscreen() {
  try {
    if (fullscreen.value) await document.exitFullscreen()
    else if (screen.value?.requestFullscreen) await screen.value.requestFullscreen()
    else ElMessage.info('当前浏览器不支持全屏')
  } catch {
    ElMessage.info('当前浏览器暂时无法进入全屏')
  }
}
onMounted(() => {
  void load()
  document.addEventListener('fullscreenchange', syncFullscreen)
})
onBeforeUnmount(() => document.removeEventListener('fullscreenchange', syncFullscreen))
</script>

<template>
  <PageTitle title="文物资源总览" />
  <section ref="screen" class="overview-screen" aria-label="文物资源大屏" v-loading="loading">
    <header class="screen-header">
      <span class="screen-time">
        <el-icon><Clock /></el-icon>
        {{ updated ? formatter.format(updated) : '等待刷新' }}
      </span>
      <h2>晋城古名居文物资源总览</h2>
      <div class="screen-actions">
        <button type="button" @click="load">
          <el-icon><Refresh /></el-icon>
          刷新
        </button>
        <button type="button" @click="toggleFullscreen">
          <el-icon><FullScreen /></el-icon>
          {{ fullscreen ? '退出全屏' : '全屏' }}
        </button>
      </div>
    </header>
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <template v-if="stats">
      <dl class="screen-stats" aria-label="资源概况">
        <div v-for="card in cards" :key="card.label">
          <dt>{{ card.label }}</dt>
          <dd>
            {{ card.value?.toLocaleString() ?? '—' }}
            <small>{{ card.unit }}</small>
          </dd>
        </div>
      </dl>

      <div class="screen-grid">
        <article class="screen-panel districts">
          <h3>各县（市、区）文物建筑分布</h3>
          <ul v-if="stats.byDistrict.length" class="district-bars">
            <li v-for="item in districtRows" :key="item.name">
              <button
                v-if="session.has('archive:read')"
                type="button"
                :aria-pressed="activeDistrict === item.name"
                @click="pickDistrict(item.name)"
              >
                {{ item.name }}
              </button>
              <span v-else>{{ item.name }}</span>
              <i><b :style="{ width: (100 * item.value) / maximum + '%' }"></b></i>
              <strong>{{ item.value }}</strong>
            </li>
          </ul>
          <p v-else class="screen-empty">暂无区域数据</p>
        </article>

        <section class="screen-panel map-panel">
          <el-tabs v-model="scene" aria-label="三维展示">
            <el-tab-pane label="区县分布" name="map">
              <Map3D
                v-if="scene === 'map' && session.has('archive:read')"
                v-model:district="activeDistrict"
                :hazard-ids="hazardIds"
                :refresh-key="refreshKey"
              />
              <p v-else-if="!session.has('archive:read')" class="screen-empty">
                当前账号无点位查看权限
              </p>
            </el-tab-pane>
            <el-tab-pane label="院落模型" name="courtyard">
              <CourtyardModel v-if="scene === 'courtyard'" />
            </el-tab-pane>
          </el-tabs>
          <div v-if="scene === 'map' && session.has('archive:read')" class="map-key">
            <span>
              <i style="background: #d8a34a"></i>
              国保点位
            </span>
            <span>
              <i style="background: #b56b45"></i>
              省保点位
            </span>
            <span>
              <i style="background: #6f8f78"></i>
              市县保点位
            </span>
            <span v-if="hazardIds?.length">
              <i style="background: #ef7969"></i>
              未闭环隐患点位
            </span>
          </div>
        </section>

        <article class="screen-panel risks">
          <h3>隐患等级构成</h3>
          <div class="risk-donut" :style="{ background: donut }">
            <div>
              <strong>{{ stats.hazardCount }}</strong>
              <small>未闭环隐患</small>
            </div>
          </div>
          <ul v-if="riskParts.length" class="screen-list">
            <li v-for="item in riskParts" :key="item.name">
              <span>
                <i class="screen-dot" :style="{ background: item.tone }"></i>
                {{ item.name }}
              </span>
              <strong>{{ item.value }} 条</strong>
            </li>
          </ul>
          <p v-else class="screen-empty">暂无未闭环隐患</p>
        </article>
      </div>

      <div class="screen-bottom">
        <article v-if="session.has('workflow:read')" class="screen-panel recent-hazards">
          <h3>最新隐患动态</h3>
          <ul v-if="stats.recentHazards?.length" class="screen-list">
            <li v-for="item in stats.recentHazards" :key="item.id">
              <router-link :to="{ path: '/hazards', query: { caseId: item.id } }">
                {{ item.title }}
              </router-link>
              <span class="screen-hazard-meta">
                <span>{{ item.severity }} · {{ item.status }}</span>
                <time>{{ dateText(item.updatedAt) }}</time>
              </span>
            </li>
          </ul>
          <p v-else class="screen-empty">暂无可查看的隐患动态</p>
        </article>
        <article
          v-for="group in [
            { title: '保护级别', rows: stats.byLevel },
            { title: '数字资源类型', rows: stats.byResourceType },
          ]"
          :key="group.title"
          class="screen-panel"
        >
          <h3>{{ group.title }}</h3>
          <ul v-if="group.rows.length" class="screen-list">
            <li v-for="row in group.rows" :key="row.name">
              <span>{{ row.name }}</span>
              <strong>{{ row.value }}</strong>
            </li>
          </ul>
          <p v-else class="screen-empty">暂无统计记录</p>
        </article>
      </div>
    </template>
  </section>
</template>

<style scoped>
.overview-screen {
  --screen-gold: #e9ba78;
  --screen-soft: #c0c9b4;
  --screen-line: #63725855;
  padding: 18px clamp(10px, 2vw, 24px) 24px;
  border: 1px solid #244c43;
  border-radius: 16px;
  color: #f4ebd9;
  background: radial-gradient(ellipse at 52% 10%, #28443a 0%, #152c29 50%, #112421 100%);
  color-scheme: dark;
}
.overview-screen:fullscreen {
  overflow: auto;
  border: 0;
  border-radius: 0;
}
.screen-header {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 12px;
  padding: 5px 0 17px;
}
.screen-header h2 {
  margin: 0;
  color: #f7e2b8;
  font-size: clamp(1.05rem, 2.3vw, 1.75rem);
  text-align: center;
}
.screen-time,
.screen-actions,
.screen-actions button {
  display: flex;
  align-items: center;
  gap: 6px;
}
.screen-time {
  color: var(--screen-soft);
  font-size: 0.8rem;
}
.screen-actions {
  justify-content: flex-end;
}
.screen-actions button {
  border: 1px solid #73837186;
  background: #254138;
  color: #f2ead8;
  border-radius: 6px;
  padding: 6px 9px;
  cursor: pointer;
  white-space: nowrap;
}
.screen-actions button:hover {
  background: #35594c;
}
.screen-actions button:focus-visible,
.screen-list a:focus-visible {
  outline: 2px solid var(--screen-gold);
  outline-offset: 3px;
}
.screen-stats {
  margin: 0 0 14px;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}
.screen-stats > div,
.screen-panel {
  border: 1px solid var(--screen-line);
  border-radius: 11px;
  background: #182f29cd;
  min-width: 0;
}
.screen-stats > div {
  padding: 12px 14px;
  text-align: center;
}
.screen-stats dt {
  color: var(--screen-soft);
  font-size: 0.85rem;
}
.screen-stats dd {
  margin: 4px 0 0;
  font-size: clamp(1.45rem, 3vw, 2.05rem);
  font-weight: 750;
  color: var(--screen-gold);
  font-variant-numeric: tabular-nums;
}
.screen-stats small {
  font-size: 0.7rem;
  font-weight: 400;
  color: var(--screen-soft);
}
.screen-stats > div:nth-child(3) dd {
  color: #ef907f;
}
.screen-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 2.55fr) minmax(0, 1fr);
  gap: 12px;
  align-items: start;
}
.screen-panel {
  padding: 14px;
}
.screen-panel h3 {
  margin: 0 0 14px;
  color: #edcea0;
  font-size: 0.95rem;
}
.map-panel {
  padding: 0 9px 8px;
  grid-column: 2;
  grid-row: 1;
}
.map-panel :deep(.el-tabs__header) {
  margin-bottom: 8px;
}
.map-panel :deep(.el-tabs__item) {
  color: #c4d2c4;
}
.map-panel :deep(.el-tabs__item.is-active) {
  color: var(--screen-gold);
}
.map-panel :deep(.el-tabs__nav-wrap::after),
.map-panel :deep(.el-tabs__active-bar) {
  background: var(--screen-line);
}
.map-panel :deep(.model-panel) {
  color: #20382d;
  color-scheme: light;
}
.district-bars,
.screen-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.district-bars li {
  display: grid;
  grid-template-columns: minmax(52px, auto) minmax(15px, 1fr) 24px;
  gap: 7px;
  align-items: center;
  margin: 12px 0;
  font-size: 0.78rem;
}
.district-bars button {
  border: 0;
  background: none;
  padding: 0;
  color: inherit;
  text-align: left;
  cursor: pointer;
  font: inherit;
}
.district-bars button[aria-pressed='true'] {
  color: var(--screen-gold);
  text-decoration: underline;
  text-underline-offset: 3px;
}
.district-bars button:focus-visible {
  outline: 2px solid var(--screen-gold);
  outline-offset: 2px;
}
.district-bars i {
  height: 7px;
  border-radius: 4px;
  background: #415448;
}
.district-bars b {
  display: block;
  height: 7px;
  border-radius: 4px;
  background: linear-gradient(90deg, #4d886e, #83b69a);
}
.district-bars strong {
  text-align: right;
  color: var(--screen-gold);
}
.risk-donut {
  max-width: 128px;
  aspect-ratio: 1;
  margin: 0 auto 12px;
  border-radius: 50%;
  display: grid;
  place-items: center;
}
.risk-donut > div {
  width: 75%;
  aspect-ratio: 1;
  display: grid;
  place-content: center;
  text-align: center;
  border-radius: 50%;
  background: #1a312b;
}
.risk-donut strong {
  font-size: 1.45rem;
}
.risk-donut small,
.screen-empty {
  font-size: 0.78rem;
  color: var(--screen-soft);
}
.screen-list li {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px solid var(--screen-line);
  font-size: 0.8rem;
}
.screen-list li:last-child {
  border-bottom: 0;
}
.screen-list a {
  color: #ecd7ac;
  overflow-wrap: anywhere;
}
.screen-dot,
.map-key i {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 5px;
}
.map-key {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  padding: 8px 3px 2px;
  color: var(--screen-soft);
  font-size: 0.72rem;
}
.screen-bottom {
  display: grid;
  grid-template-columns: minmax(0, 2.1fr) minmax(0, 1fr) minmax(0, 1fr);
  gap: 12px;
  margin-top: 12px;
}
.screen-hazard-meta {
  flex-shrink: 0;
  color: var(--screen-soft);
  text-align: right;
}
.screen-hazard-meta time {
  display: block;
  font-size: 0.71rem;
}
@media (max-width: 1200px) {
  .screen-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .map-panel {
    grid-column: 1/-1;
  }
  .screen-bottom {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .recent-hazards {
    grid-column: 1/-1;
  }
}
@media (max-width: 690px) {
  .screen-header {
    grid-template-columns: 1fr 1fr;
  }
  .screen-header h2 {
    grid-column: 1/-1;
    grid-row: 1;
  }
  .screen-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 470px) {
  .screen-grid,
  .screen-bottom {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
