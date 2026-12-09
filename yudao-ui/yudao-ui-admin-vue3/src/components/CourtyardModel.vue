<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import { disposeScene } from '@/utils/three/dispose-scene'
const host = ref<HTMLElement>()
const ready = ref(false),
  error = ref('')
const source = '/models/courtyard.glb'
let active = true,
  cleanup: (() => void) | undefined,
  reset: (() => void) | undefined
onMounted(async () => {
  try {
    const { scene: model } = await new GLTFLoader().loadAsync(source)
    const el = host.value
    if (!active || !el) {
      disposeScene(model)
      return
    }
    const scene = new THREE.Scene()
    scene.add(model)
    const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
    renderer.setPixelRatio(Math.min(devicePixelRatio, 2))
    renderer.setClearColor(0xe9ebe1, 1)
    el.appendChild(renderer.domElement)
    const camera = new THREE.PerspectiveCamera(37, 1, 0.1, 180)
    const controls = new OrbitControls(camera, renderer.domElement)
    controls.minDistance = 15
    controls.maxDistance = 75
    controls.maxPolarAngle = Math.PI / 2.05
    camera.position.set(24, 23, 31)
    controls.target.set(0, 1.2, 0)
    controls.update()
    controls.saveState()
    const light = new THREE.DirectionalLight(0xffe3b8, 2.7)
    light.position.set(-9, 18, 12)
    scene.add(light, new THREE.HemisphereLight(0xfffaf0, 0x657069, 2.1))
    const render = () => renderer.render(scene, camera)
    controls.addEventListener('change', render)
    const resize = () => {
      camera.aspect = el.clientWidth / (el.clientHeight || 1)
      camera.updateProjectionMatrix()
      renderer.setSize(el.clientWidth, el.clientHeight, false)
      render()
    }
    const observer = new ResizeObserver(resize)
    observer.observe(el)
    resize()
    reset = () => controls.reset()
    cleanup = () => {
      observer.disconnect()
      controls.dispose()
      disposeScene(scene)
      renderer.dispose()
      renderer.domElement.remove()
    }
    ready.value = true
  } catch (e) {
    if (active) error.value = e instanceof Error ? e.message : '三维视图加载失败'
  }
})
onBeforeUnmount(() => {
  active = false
  cleanup?.()
})
</script>
<template>
  <section class="panel model-panel">
    <div class="panel-head">
      <div>
        <h2>松风院 · 院落模型</h2>
        <p>原创教学模型，含正房、东西厢房、门房与院墙。拖动可旋转，滚轮可缩放。</p>
      </div>
    </div>
    <div ref="host" class="model-stage" :data-ready="ready" aria-label="松风院三维展示">
      <p v-if="error" role="status">三维视图暂不可用，可下载模型查看。</p>
      <p v-else-if="!ready">正在加载模型…</p>
    </div>
    <div class="model-actions">
      <el-button :disabled="!ready" @click="reset?.()">复位视角</el-button>
      <a :href="source" download="courtyard.glb">下载演示模型（GLB）</a>
    </div>
  </section>
</template>
<style scoped>
.model-panel {
  overflow: hidden;
}
.model-panel .panel-head {
  padding: 16px 20px;
}
.model-panel h2 {
  margin: 0;
}
.model-panel p {
  color: #54675e;
  margin: 6px 0;
}
.model-stage {
  height: clamp(280px, 40vw, 460px);
  position: relative;
  background: #e9ebe1;
  display: grid;
  place-items: center;
}
.model-stage :deep(canvas) {
  width: 100%;
  height: 100%;
  display: block;
}
.model-actions {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 14px 20px;
}
.model-actions a {
  color: #245c49;
}
</style>
