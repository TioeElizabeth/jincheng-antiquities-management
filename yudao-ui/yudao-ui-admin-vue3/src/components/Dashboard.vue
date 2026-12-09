<script setup lang="ts">
import { ref, computed, onMounted, defineAsyncComponent } from 'vue'
import {
  Collection,
  FolderOpened,
  Warning,
  Timer,
  Refresh,
  ArrowRight,
  Calendar,
  Location,
  PieChart,
  Clock,
} from '@element-plus/icons-vue'
import { api, dateText, errorText } from '@/config/axios/request'
import { useSession } from '@/store/modules/user'
import { pages } from '@/router/modules/menu'
import Architecture from '@/components/Architecture.vue'
const Map3D = defineAsyncComponent(() => import('@/components/Map3D.vue'))
const CourtyardModel = defineAsyncComponent(() => import('@/components/CourtyardModel.vue'))
const scene = ref('map')
import ErrorBox from '@/components/ErrorBox.vue'
defineProps<{ overview?: boolean }>()
type Metric = { name: string; value: number }
interface Stats {
  archiveCount: number
  resourceCount: number
  hazardCount: number
  pendingCount: number
  byDistrict: Metric[]
  byLevel: Metric[]
  bySeverity: Metric[]
  byResourceType: Metric[]
  recent: { id: number; title: string; createdAt: string }[]
}
const session = useSession(),
  stats = ref<Stats>(),
  loading = ref(false),
  error = ref('')
async function load() {
  loading.value = true
  error.value = ''
  try {
    stats.value = await api<Stats>('/dashboard')
  } catch (e) {
    error.value = errorText(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
const cards = [
  {
    name: '古名居档案',
    key: 'archiveCount',
    icon: Collection,
    tone: 'green',
    unit: '份',
    to: 'archives',
  },
  {
    name: '数字资源',
    key: 'resourceCount',
    icon: FolderOpened,
    tone: 'bronze',
    unit: '件',
    to: 'resources',
  },
  {
    name: '未闭环隐患',
    key: 'hazardCount',
    icon: Warning,
    tone: 'clay',
    unit: '条',
    to: 'hazards',
  },
  { name: '待办事项', key: 'pendingCount', icon: Timer, tone: 'blue', unit: '项', to: 'messages' },
] as const
const palette = ['#356d5b', '#a98b52', '#bf745a', '#7e96a1', '#a8ae82', '#93829c']
const donut = computed(() => {
  const ls = stats.value?.byLevel || [],
    sum = ls.reduce((n, m) => n + Number(m.value), 0)
  let start = 0
  if (!sum) return '#e7ebe6'
  return (
    'conic-gradient(' +
    ls
      .map((m, i) => {
        const end = start + (Number(m.value) / sum) * 100
        const v = palette[i % palette.length] + ' ' + start + '% ' + end + '%'
        start = end
        return v
      })
      .join(',') +
    ')'
  )
})
const maxDistrict = computed(() =>
  Math.max(1, ...(stats.value?.byDistrict || []).map((m) => m.value)),
)
function canVisit(id: string) {
  const page = pages.find((p) => p.id === id)
  return Boolean(page && session.has(page.permission))
}
const day = new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long',
  timeZone: 'Asia/Shanghai',
}).format(new Date())
</script>
<template>
  <div class="dash">
    <section class="hero">
      <Architecture />
      <div class="hero-content">
        <span class="hero-label">
          <i></i>
          {{ overview ? '数据可视化' : '晋城市 · 古名居保护' }}
        </span>
        <h1>{{ overview ? '文物资源总览' : '古名居保护工作台' }}</h1>
        <p>{{ overview ? '三维地图、区域分布与保护等级一屏总览' : '产权、数字资源与日常巡查' }}</p>
      </div>
      <div class="hero-date">
        <el-icon><Calendar /></el-icon>
        {{ day }}
      </div>
    </section>
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <div v-else v-loading="loading" class="dash-body">
      <div class="section-head">
        <h2>业务概况</h2>
        <button class="muted-btn" @click="load">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </button>
      </div>
      <div class="stats">
        <component
          :is="canVisit(c.to) ? 'router-link' : 'article'"
          v-for="c in cards"
          :key="c.key"
          :to="'/' + c.to"
          class="stat"
        >
          <div class="stat-top">
            <span class="stat-icon" :class="c.tone">
              <el-icon><component :is="c.icon" /></el-icon>
            </span>
            <el-icon v-if="canVisit(c.to)" class="stat-arrow"><ArrowRight /></el-icon>
          </div>
          <div class="stat-value">
            {{ stats ? Number(stats[c.key]).toLocaleString() : '—' }}
            <small>{{ c.unit }}</small>
          </div>
          <div class="stat-name">{{ c.name }}</div>
        </component>
      </div>
      <el-tabs v-if="overview" v-model="scene" aria-label="三维展示">
        <el-tab-pane label="区县分布" name="map">
          <Map3D v-if="scene === 'map' && session.has('archive:read')" class="map3d-block" />
          <el-empty v-else-if="!session.has('archive:read')" description="当前账号无档案点位权限" />
        </el-tab-pane>
        <el-tab-pane label="院落模型" name="courtyard">
          <CourtyardModel v-if="scene === 'courtyard'" />
        </el-tab-pane>
      </el-tabs>
      <div v-if="overview && stats" class="charts">
        <article
          v-for="group in [
            { name: '在治隐患等级', rows: stats.bySeverity },
            { name: '已上架资源类型', rows: stats.byResourceType },
          ]"
          :key="group.name"
          class="panel"
        >
          <div class="panel-heading">
            <h2>{{ group.name }}</h2>
          </div>
          <div v-if="group.rows.length" class="bars">
            <div v-for="m in group.rows" :key="m.name" class="bar-row">
              <span>{{ m.name }}</span>
              <i>
                <b
                  :style="{
                    width:
                      (100 * m.value) / Math.max(...group.rows.map((row) => row.value), 1) + '%',
                  }"
                />
              </i>
              <strong>{{ m.value }}</strong>
            </div>
          </div>
          <el-empty v-else description="暂无统计记录" :image-size="55" />
        </article>
      </div>
      <div class="charts">
        <article class="panel">
          <div class="panel-heading">
            <h2>
              <el-icon><Location /></el-icon>
              区域档案分布
            </h2>
            <small>按区县统计</small>
          </div>
          <div v-if="stats?.byDistrict?.length" class="bars">
            <div v-for="m in stats.byDistrict" :key="m.name" class="bar-row">
              <span>{{ m.name }}</span>
              <i><b :style="{ width: Math.max(1, (m.value / maxDistrict) * 100) + '%' }"></b></i>
              <strong>{{ m.value }}</strong>
            </div>
          </div>
          <el-empty v-else description="暂无区域档案" :image-size="55" />
        </article>
        <article class="panel">
          <div class="panel-heading">
            <h2>
              <el-icon><PieChart /></el-icon>
              保护等级分布
            </h2>
          </div>
          <div v-if="stats?.byLevel?.length" class="distribution">
            <div class="donut" :style="{ background: donut }">
              <div>
                <b>{{ stats.archiveCount }}</b>
                <small>档案总数</small>
              </div>
            </div>
            <div class="legend">
              <div v-for="(m, i) in stats.byLevel" :key="m.name">
                <i :style="{ background: palette[i % palette.length] }"></i>
                {{ m.name }}
                <b>{{ m.value }}</b>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无保护等级数据" :image-size="55" />
        </article>
      </div>
      <article class="panel">
        <div class="panel-heading">
          <h2>
            <el-icon><Clock /></el-icon>
            近期动态
          </h2>
          <router-link v-if="canVisit('messages')" to="/messages">
            消息中心
            <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
        <ul v-if="stats?.recent.length" class="feed">
          <li v-for="r in stats.recent" :key="r.id">
            <i></i>
            <span>{{ r.title }}</span>
            <time>{{ dateText(r.createdAt) }}</time>
          </li>
        </ul>
        <el-empty v-else description="暂无近期操作" :image-size="55" />
      </article>
    </div>
  </div>
</template>
<style scoped>
.map3d-block {
  margin: 0 0 18px;
}
</style>
