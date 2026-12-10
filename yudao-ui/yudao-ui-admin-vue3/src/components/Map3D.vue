<script setup lang="ts">
import { getPropertyPoints } from '@/api/heritage/archive'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { errorText } from '@/config/axios/request'
import { mountDistrictMap, type DistrictMap, type MapSite } from '@/utils/three/district-map'

const props = defineProps<{ hazardIds?: number[]; refreshKey?: number }>()
const host = ref<HTMLElement>()
const sites = ref<MapSite[]>([])
const selected = ref<MapSite>()
const loading = ref(true)
const error = ref('')
const counts = computed(() =>
  sites.value.reduce<Record<string, number>>((result, site) => {
    result[site.level] = (result[site.level] || 0) + 1
    return result
  }, {}),
)
let cleanup: (() => void) | undefined
let generation = 0

async function load() {
  const request = ++generation
  cleanup?.()
  selected.value = undefined
  loading.value = true
  error.value = ''
  try {
    const points = await getPropertyPoints()
    if (request !== generation) return
    sites.value = points.map((p) => ({
      id: p.id,
      name: p.name,
      level: p.level,
      district: p.district,
      lng: p.longitude!,
      lat: p.latitude!,
      owner: p.ownerUnit,
      status: p.ownershipStatus,
      hasHazard: props.hazardIds?.includes(p.id),
    }))
    const response = await fetch('/geo/jincheng.geojson')
    if (!response.ok) throw new Error('区县边界文件加载失败')
    const geo: DistrictMap = await response.json()
    if (request === generation && host.value)
      cleanup = mountDistrictMap(host.value, geo, sites.value, (site) => {
        selected.value = site
      })
  } catch (e) {
    if (request === generation) error.value = errorText(e)
  } finally {
    if (request === generation) loading.value = false
  }
}
onMounted(load)
watch(() => props.refreshKey, load)
onBeforeUnmount(() => {
  generation++
  cleanup?.()
})
</script>
<template>
  <section class="map3d-card">
    <div class="map3d-head">
      <div>
        <h2>晋城古名居三维分布</h2>
        <p>拖动旋转 · 滚轮缩放 · 点选点位查看产权信息</p>
      </div>
      <div class="map3d-legend">
        <span v-for="(count, level) in counts" :key="level">{{ level }} {{ count }}</span>
      </div>
    </div>
    <div ref="host" class="map3d-stage" v-loading="loading">
      <div v-if="error" class="map3d-error" role="status">
        <span>三维视图暂不可用 · {{ error }}</span>
        <el-button size="small" @click="load">重试</el-button>
      </div>
      <transition name="fade">
        <aside v-if="selected" class="map3d-info">
          <button class="map3d-close" aria-label="关闭" @click="selected = undefined">×</button>
          <span class="tag">{{ selected.level }}</span>
          <span v-if="selected.hasHazard" class="tag danger">有未闭环隐患</span>
          <h3>{{ selected.name }}</h3>
          <dl>
            <dt>区县</dt>
            <dd>{{ selected.district }}</dd>
            <dt>产权单位</dt>
            <dd>{{ selected.owner }}</dd>
            <dt>权属状态</dt>
            <dd>{{ selected.status }}</dd>
          </dl>
        </aside>
      </transition>
    </div>
    <div class="map-footer">
      <label>
        选择档案
        <select
          aria-label="选择地图档案"
          @change="
            selected = sites.find(
              (s) => s.id === Number(($event.target as HTMLSelectElement).value),
            )
          "
        >
          <option value="">已定位 {{ sites.length }} 项</option>
          <option v-for="s in sites" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </label>
      <a href="/geo/ATTRIBUTION.txt" target="_blank" rel="noopener">
        边界 © OpenStreetMap · geoBoundaries（2017）
      </a>
    </div>
  </section>
</template>
<style scoped>
.map-footer {
  display: flex;
  gap: 12px;
  justify-content: space-between;
  flex-wrap: wrap;
  padding: 12px 22px;
  color: #e9e3d5;
  font-size: 12px;
}
.map-footer a {
  color: #e9e3d5;
}
.map-footer select {
  max-width: 14em;
}
.map3d-info,
.map3d-error {
  z-index: 2;
}
.map3d-error {
  align-content: center;
  gap: 12px;
  text-align: center;
}
@media (max-width: 650px) {
  .map3d-head {
    flex-wrap: wrap;
  }
  .map3d-stage {
    height: 320px;
  }
}
.map3d-card {
  position: relative;
  overflow: hidden;
  border-radius: 14px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background:
    radial-gradient(120% 90% at 80% 0%, rgba(70, 122, 104, 0.35), transparent 60%),
    linear-gradient(145deg, #102b25 0%, #0b1f1b 55%, #081714 100%);
  box-shadow: 0 18px 40px rgba(11, 31, 27, 0.28);
}
.map3d-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 22px 8px;
  color: #f2e9da;
}
.map3d-head h2 {
  margin: 0 0 4px;
  font-size: 18px;
  letter-spacing: 0.04em;
}
.map3d-head p {
  margin: 0;
  font-size: 12px;
  color: rgba(242, 233, 218, 0.62);
}
.map3d-legend {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: rgba(242, 233, 218, 0.78);
  white-space: nowrap;
}
.dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 5px;
  border-radius: 50%;
}
.dot.national {
  background: #d8a34a;
}
.dot.provincial {
  background: #b56b45;
}
.dot.local {
  background: #6f8f78;
}
.map3d-stage {
  position: relative;
  height: 430px;
  min-height: 320px;
  cursor: grab;
}
.map3d-stage:active {
  cursor: grabbing;
}
.map3d-error {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: #f0c9a8;
  font-size: 13px;
}
.map3d-info {
  position: absolute;
  right: 18px;
  top: 18px;
  width: 238px;
  padding: 16px 18px;
  border-radius: 12px;
  background: rgba(9, 26, 22, 0.86);
  border: 1px solid rgba(216, 163, 74, 0.35);
  color: #f4ecdf;
  backdrop-filter: blur(8px);
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.35);
}
.map3d-info h3 {
  margin: 8px 0 10px;
  font-size: 15px;
  line-height: 1.45;
}
.map3d-info dl {
  display: grid;
  grid-template-columns: 64px 1fr;
  gap: 6px 8px;
  margin: 0;
  font-size: 12px;
}
.map3d-info dt {
  color: rgba(242, 233, 218, 0.55);
}
.map3d-info dd {
  margin: 0;
  color: #f2e9da;
}
.map3d-close {
  position: absolute;
  right: 8px;
  top: 6px;
  border: 0;
  background: transparent;
  color: rgba(242, 233, 218, 0.6);
  font-size: 18px;
  cursor: pointer;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
:deep(.map3d-label) {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(8, 22, 18, 0.72);
  border: 1px solid rgba(240, 215, 184, 0.18);
  color: #f4ecdf;
  font-size: 10px;
  white-space: nowrap;
  pointer-events: none;
}
:deep(.map3d-label b) {
  font-weight: 500;
}
:deep(.map3d-label span) {
  color: #d8a34a;
  font-size: 9px;
}
</style>
