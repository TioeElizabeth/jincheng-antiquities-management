<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getPropertyMapRecords, type Archive } from '@/api/heritage/archive'
import { districtName, jinchengDistricts } from '@/api/heritage/districts'
import { errorText } from '@/config/axios/request'
import { mountDistrictMap, type DistrictMap, type MapSite } from '@/utils/three/district-map'

const props = defineProps<{ hazardIds?: number[]; refreshKey?: number }>()
const district = defineModel<string>('district', { default: '' })
const route = useRoute()
const host = ref<HTMLElement>()
const records = ref<Archive[]>([])
const selectedId = ref<number>()
const selected = computed(() => records.value.find((record) => record.id === selectedId.value))
const loading = ref(true)
const error = ref('')
const matching = computed(() =>
  records.value.filter(
    (record) => !district.value || districtName(record.district) === district.value,
  ),
)
const districtCounts = computed(() => {
  const counts = new Map<string, number>()
  for (const record of records.value) {
    const name = districtName(record.district)
    counts.set(name, (counts.get(name) ?? 0) + 1)
  }
  return counts
})
const located = computed(() => records.value.filter(hasCoordinates))
let cleanup: (() => void) | undefined
let generation = 0

function hasCoordinates(
  record: Archive,
): record is Archive & { longitude: number; latitude: number } {
  return (
    typeof record.longitude === 'number' &&
    Number.isFinite(record.longitude) &&
    typeof record.latitude === 'number' &&
    Number.isFinite(record.latitude)
  )
}
function pickRecord(id?: number) {
  selectedId.value = id
  if (selected.value) district.value = districtName(selected.value.district)
}
function applyDeepLink() {
  const id = Number(route.query.propertyId)
  if (Number.isSafeInteger(id) && id > 0 && records.value.some((record) => record.id === id))
    pickRecord(id)
}
watch(() => route.query.propertyId, applyDeepLink)
watch(district, (name) => {
  if (name && selected.value && districtName(selected.value.district) !== name)
    selectedId.value = undefined
})
function changeDistrict(name: string) {
  district.value = name
  selectedId.value = undefined
}
function districtCount(name: string) {
  return districtCounts.value.get(name) ?? 0
}
async function load() {
  const request = ++generation
  cleanup?.()
  loading.value = true
  error.value = ''
  try {
    const points = await getPropertyMapRecords()
    if (request !== generation) return
    records.value = points
    applyDeepLink()
    const markers: MapSite[] = located.value.map((record) => ({
      id: record.id,
      name: record.name,
      level: record.level,
      district: record.district,
      lng: record.longitude,
      lat: record.latitude,
      owner: record.ownerUnit,
      status: record.ownershipStatus,
      hasHazard: props.hazardIds?.includes(record.id),
    }))
    const response = await fetch('/geo/jincheng.geojson')
    if (!response.ok) throw new Error('区县边界文件加载失败')
    const geo: DistrictMap = await response.json()
    if (request === generation && host.value) {
      cleanup = mountDistrictMap(host.value, geo, markers, (point) => pickRecord(point.id), {
        count: districtCount,
        select: changeDistrict,
      })
    }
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
        <p>点击区县名牌查看产权台账 · 拖动旋转 · 滚轮缩放</p>
      </div>
      <span class="location-count">已定位 {{ located.length }} / {{ records.length }} 条</span>
    </div>
    <div ref="host" class="map3d-stage" v-loading="loading">
      <div v-if="error" class="map3d-error" role="status">
        <span>三维视图暂不可用 · {{ error }}</span>
        <el-button size="small" @click="load">重试</el-button>
      </div>
    </div>
    <div class="map-footer">
      <div class="district-options" aria-label="按区县查看产权记录">
        <button type="button" :aria-pressed="district === ''" @click="changeDistrict('')">
          全部
        </button>
        <button
          v-for="name in jinchengDistricts"
          :key="name"
          type="button"
          :aria-pressed="district === name"
          @click="changeDistrict(name)"
        >
          {{ name }} {{ districtCount(name) }}
        </button>
      </div>
      <div class="map-lookups">
        <label>
          产权记录
          <select
            aria-label="选择地图档案"
            :value="selectedId ?? ''"
            @change="pickRecord(Number(($event.target as HTMLSelectElement).value) || undefined)"
          >
            <option value="">{{ district || '全市' }} · {{ matching.length }} 条</option>
            <option v-for="record in matching" :key="record.id" :value="record.id">
              {{ record.name }}
            </option>
          </select>
        </label>
        <router-link v-if="district" :to="{ path: '/property', query: { district } }">
          查看{{ district }}台账
        </router-link>
      </div>
      <aside v-if="selected" class="map3d-info">
        <button
          class="map3d-close"
          type="button"
          aria-label="关闭产权摘要"
          @click="selectedId = undefined"
        >
          ×
        </button>
        <span class="tag">{{ selected.level }}</span>
        <span v-if="!hasCoordinates(selected)" class="tag pending">待补坐标</span>
        <span v-if="hazardIds?.includes(selected.id)" class="tag danger">有未闭环隐患</span>
        <h3>{{ selected.name }}</h3>
        <dl>
          <dt>文物编号</dt>
          <dd>{{ selected.code }}</dd>
          <dt>所属区县</dt>
          <dd>{{ selected.district }}</dd>
          <dt>所在位置</dt>
          <dd>{{ selected.location }}</dd>
          <dt>产权单位</dt>
          <dd>{{ selected.ownerUnit || '—' }}</dd>
          <dt>权属状态</dt>
          <dd>{{ selected.ownershipStatus }}</dd>
        </dl>
        <router-link :to="{ path: '/property', query: { recordId: selected.id } }">
          查看产权详情 →
        </router-link>
      </aside>
      <div class="map-notes">
        <span v-if="records.length !== located.length">
          待补坐标的记录按所属区县汇总。在产权台账补录经纬度后可显示独立点位。
        </span>
        <a href="/geo/ATTRIBUTION.txt" target="_blank" rel="noopener">
          边界 © OpenStreetMap · geoBoundaries（2017）
        </a>
      </div>
    </div>
  </section>
</template>
<style scoped>
.map3d-card {
  overflow: hidden;
  border-radius: 12px;
  border: 1px solid #c4d6bc1f;
  background: radial-gradient(ellipse at 70% 0%, #274a3f 0%, #102b25 48%, #0a1d19 100%);
  color: #f2e9da;
}
.map3d-head {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  padding: 18px 18px 4px;
}
.map3d-head h2 {
  margin: 0 0 4px;
  font-size: 1.03rem;
}
.map3d-head p,
.location-count {
  margin: 0;
  color: #c5cfbd;
  font-size: 0.75rem;
}
.location-count {
  white-space: nowrap;
}
.map3d-stage {
  position: relative;
  height: clamp(300px, 30vw, 430px);
  cursor: grab;
}
.map3d-stage:active {
  cursor: grabbing;
}
.map3d-error {
  position: absolute;
  inset: 0;
  display: grid;
  place-content: center;
  gap: 12px;
  text-align: center;
  z-index: 2;
}
.map-footer {
  display: grid;
  gap: 12px;
  padding: 12px 16px 16px;
  background: #102720;
  color: #dde9d7;
  font-size: 0.8rem;
}
.district-options,
.map-lookups,
.map-notes {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 9px;
}
.district-options button {
  background: #193b30;
  color: #d9e7d8;
  border: 1px solid #5d7b6a;
  border-radius: 5px;
  padding: 4px 8px;
  cursor: pointer;
}
.district-options button[aria-pressed='true'] {
  background: #dfc395;
  color: #1b332a;
  border-color: #dfc395;
}
.map-lookups select {
  max-width: min(17em, 63vw);
  margin-left: 5px;
  border-radius: 4px;
  padding: 4px;
  background: #16342b;
  color: #e9f0e5;
  border: 1px solid #5d7b6a;
}
.map-lookups a,
.map3d-info a,
.map-notes a {
  color: #f2d49c;
  text-decoration: underline;
  text-underline-offset: 2px;
}
.map-notes {
  font-size: 0.74rem;
  color: #bccbb8;
}
.map3d-info {
  position: relative;
  border: 1px solid #62816e;
  border-radius: 8px;
  padding: 12px 14px;
  background: #18372d;
}
.map3d-info h3 {
  margin: 8px 0;
  font-size: 0.92rem;
  color: #f3ead9;
}
.map3d-info dl {
  display: grid;
  grid-template-columns: max-content minmax(0, 1fr);
  gap: 4px 10px;
  margin: 0 0 8px;
}
.map3d-info dt {
  color: #bccbb8;
}
.map3d-info dd {
  margin: 0;
  overflow-wrap: anywhere;
}
.map3d-info .tag {
  margin-right: 5px;
}
.map3d-close {
  position: absolute;
  top: 4px;
  right: 8px;
  border: 0;
  background: none;
  color: #eee;
  font-size: 18px;
  cursor: pointer;
}
:deep(.map3d-label),
:deep(.map3d-district-label) {
  border: 1px solid #d6bd8f82;
  border-radius: 5px;
  background: #122921ef;
  color: #ffe4b1;
  white-space: nowrap;
  padding: 4px 7px;
  font: inherit;
  font-size: clamp(11px, 1vw, 13px);
  text-shadow: 0 1px 2px #0a1a16;
}
:deep(.map3d-district-label) {
  pointer-events: auto;
  cursor: pointer;
}
:deep(.map3d-district-label:hover) {
  background: #305143;
}
:deep(.map3d-district-label:focus-visible),
.district-options button:focus-visible {
  outline: 2px solid #ffd78a;
  outline-offset: 2px;
}
@media (max-width: 550px) {
  .map3d-head,
  .map-footer {
    padding-inline: 10px;
  }
  :deep(.map3d-district-label) {
    font-size: 10px;
    padding: 3px 4px;
  }
}
</style>
