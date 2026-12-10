import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'
import { CSS2DObject, CSS2DRenderer } from 'three/examples/jsm/renderers/CSS2DRenderer.js'

export interface MapSite {
  id: number
  name: string
  level: string
  district: string
  lng: number
  lat: number
  owner: string
  status: string
  hasHazard?: boolean
}

import { disposeScene } from '@/utils/three/dispose-scene'
export interface DistrictMap {
  features: {
    properties: { name: string }
    geometry:
      | { type: 'Polygon'; coordinates: number[][][] }
      | { type: 'MultiPolygon'; coordinates: number[][][][] }
  }[]
}
const LEVEL_COLORS: Record<string, number> = {
  国保: 0xd8a34a,
  省保: 0xb56b45,
  市县保: 0x6f8f78,
  国家级: 0xd8a34a,
  省级: 0xb56b45,
  市级: 0x6f8f78,
  县级: 0x6f8f78,
}
const DISTRICT_COLORS = [0x6f8f78, 0x9a6a48, 0xb08052, 0x5f7f86, 0x8b7a5e, 0xa06a4e]

/** 区县底图采用等距近似投影。点位和标签来自当前账号可读的档案。 */
export function mountDistrictMap(
  el: HTMLElement,
  geo: DistrictMap,
  sites: MapSite[],
  select: (site: MapSite) => void,
) {
  const features = geo.features
  const coords: number[][] = []
  for (const feature of features) {
    const polygons =
      feature.geometry.type === 'Polygon'
        ? [feature.geometry.coordinates]
        : feature.geometry.coordinates
    for (const polygon of polygons) for (const point of polygon[0]) coords.push(point)
  }
  if (!coords.length) throw new Error('地图数据为空')
  const lngs = coords.map((c) => c[0])
  const lats = coords.map((c) => c[1])
  const cx = (Math.min(...lngs) + Math.max(...lngs)) / 2
  const cy = (Math.min(...lats) + Math.max(...lats)) / 2
  const scale =
    26 /
    Math.max((Math.max(...lngs) - Math.min(...lngs)) * 0.82, Math.max(...lats) - Math.min(...lats))
  const kx = scale * 0.82
  const projectX = (lng: number) => (lng - cx) * kx
  const projectZ = (lat: number) => -(lat - cy) * scale

  const scene = new THREE.Scene()
  scene.fog = new THREE.FogExp2(0x102a24, 0.018)
  const camera = new THREE.PerspectiveCamera(38, 1, 0.1, 200)
  camera.position.set(0, 14, 17.5)
  camera.lookAt(0, 0, 0)

  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.domElement.style.display = 'block'
  renderer.domElement.style.width = '100%'
  renderer.domElement.style.height = '100%'
  el.appendChild(renderer.domElement)
  const labelRenderer = new CSS2DRenderer()
  labelRenderer.domElement.style.position = 'absolute'
  labelRenderer.domElement.style.inset = '0'
  labelRenderer.domElement.style.pointerEvents = 'none'
  el.appendChild(labelRenderer.domElement)

  const controls = new OrbitControls(camera, renderer.domElement)
  controls.enableDamping = false
  controls.dampingFactor = 0.06
  controls.minDistance = 8
  controls.maxDistance = 34
  controls.maxPolarAngle = Math.PI / 2.15
  controls.minPolarAngle = Math.PI / 6
  controls.autoRotate = false

  controls.target.set(0, 0.4, 0)

  scene.add(new THREE.AmbientLight(0xfff6e8, 1.15))
  const key = new THREE.DirectionalLight(0xffe2b8, 2.2)
  key.position.set(8, 16, 10)
  scene.add(key)
  const rim = new THREE.DirectionalLight(0x7fb8a6, 1.1)
  rim.position.set(-10, 8, -12)
  scene.add(rim)

  // 底座
  const base = new THREE.Mesh(
    new THREE.BoxGeometry(30, 0.5, 23),
    new THREE.MeshStandardMaterial({ color: 0x0d2621, roughness: 0.9, metalness: 0.05 }),
  )
  base.position.y = -0.34
  scene.add(base)

  const map = new THREE.Group()
  scene.add(map)
  features.forEach((feature, index) => {
    const polygons =
      feature.geometry.type === 'Polygon'
        ? [feature.geometry.coordinates]
        : feature.geometry.coordinates
    polygons.forEach((polygon: number[][][], pIndex: number) => {
      const shape = new THREE.Shape(
        polygon[0].map(
          ([lng, lat]: number[]) => new THREE.Vector2(projectX(lng), (lat - cy) * scale),
        ),
      )
      for (const ring of polygon.slice(1))
        shape.holes.push(
          new THREE.Path(
            ring.map(([lng, lat]) => new THREE.Vector2(projectX(lng), (lat - cy) * scale)),
          ),
        )
      const geometry = new THREE.ExtrudeGeometry(shape, { depth: 0.22, bevelEnabled: false })
      geometry.rotateX(-Math.PI / 2)
      const mesh = new THREE.Mesh(
        geometry,
        new THREE.MeshStandardMaterial({
          color: DISTRICT_COLORS[(index + pIndex) % DISTRICT_COLORS.length],
          roughness: 0.72,
          metalness: 0.12,
          transparent: true,
          opacity: 0.96,
        }),
      )
      map.add(mesh)
      const edges = new THREE.LineSegments(
        new THREE.EdgesGeometry(geometry, 22),
        new THREE.LineBasicMaterial({ color: 0xf0d7b8, transparent: true, opacity: 0.34 }),
      )
      map.add(edges)
    })
  })

  const heads: THREE.Mesh[] = []
  sites.forEach((site) => {
    const color = site.hasHazard ? 0xef7969 : LEVEL_COLORS[site.level] || 0xd8a34a
    const marker = new THREE.Group()
    marker.position.set(projectX(site.lng), 0.24, projectZ(site.lat))
    const stem = new THREE.Mesh(
      new THREE.CylinderGeometry(0.035, 0.06, 0.55, 12),
      new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: 0.25 }),
    )
    stem.position.y = 0.28
    const head = new THREE.Mesh(
      new THREE.SphereGeometry(0.12, 18, 18),
      new THREE.MeshStandardMaterial({
        color,
        emissive: color,
        emissiveIntensity: 0.55,
        roughness: 0.35,
      }),
    )
    head.position.y = 0.66
    head.userData.site = site
    const ring = new THREE.Mesh(
      new THREE.RingGeometry(0.15, 0.22, 32),
      new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.5,
        side: THREE.DoubleSide,
      }),
    )
    ring.rotation.x = -Math.PI / 2
    ring.position.y = 0.02
    marker.add(stem, head, ring)
    const label = document.createElement('div')
    label.className = 'map3d-label'
    label.textContent = site.name + ' · ' + site.level
    const tag = new CSS2DObject(label)
    tag.position.set(0, 0.95, 0)
    tag.visible = false
    head.userData.label = tag
    marker.add(tag)
    heads.push(head)
    map.add(marker)
  })

  const raycaster = new THREE.Raycaster()
  const pointer = new THREE.Vector2()
  let downAt = { x: 0, y: 0 }
  const pick = (event: PointerEvent) => {
    const rect = renderer!.domElement.getBoundingClientRect()
    pointer.set(
      ((event.clientX - rect.left) / rect.width) * 2 - 1,
      -((event.clientY - rect.top) / rect.height) * 2 + 1,
    )
    raycaster.setFromCamera(pointer, camera)
    return raycaster.intersectObjects(heads, false)[0]?.object as THREE.Mesh | undefined
  }
  const showLabels = (hovered?: THREE.Object3D) => {
    for (const head of heads) {
      const tag = head.userData.label as CSS2DObject
      tag.visible = head === hovered
    }
  }
  const onDown = (event: PointerEvent) => {
    downAt = { x: event.clientX, y: event.clientY }
  }
  const onMove = (event: PointerEvent) => {
    showLabels(pick(event))
    labelRenderer.render(scene, camera)
  }
  const onLeave = () => {
    showLabels()
    labelRenderer.render(scene, camera)
  }
  const onUp = (event: PointerEvent) => {
    if (Math.hypot(event.clientX - downAt.x, event.clientY - downAt.y) > 5) return
    const hit = pick(event)
    if (hit) {
      select(hit.userData.site as MapSite)
      showLabels(hit)
    }
  }
  renderer.domElement.addEventListener('pointerdown', onDown)
  renderer.domElement.addEventListener('pointermove', onMove)
  renderer.domElement.addEventListener('pointerleave', onLeave)
  renderer.domElement.addEventListener('pointerup', onUp)

  const render = () => {
    renderer.render(scene, camera)
    labelRenderer.render(scene, camera)
  }
  controls.addEventListener('change', render)
  const resize = () => {
    const width = el.clientWidth || 640
    const height = el.clientHeight || 430
    renderer!.setSize(width, height, false)
    labelRenderer!.setSize(width, height)
    camera.aspect = width / height
    // 大屏侧栏收窄中栏时拉远初始视野，确保六个区县保持可见。
    camera.zoom = Math.min(1, camera.aspect / 2.1)
    camera.updateProjectionMatrix()
    render()
  }
  resize()
  const observer = new ResizeObserver(resize)
  observer.observe(el)

  return () => {
    observer.disconnect()
    controls.dispose()
    disposeScene(scene)
    renderer.dispose()
    renderer.domElement.remove()
    labelRenderer.domElement.remove()
  }
}
