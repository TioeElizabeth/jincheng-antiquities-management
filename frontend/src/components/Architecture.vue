<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref } from 'vue'
// 原创线描，以坡顶、斗拱与院墙构成示意院落，无第三方图片依赖。
const canvas = ref<HTMLCanvasElement>()
let observer: ResizeObserver
function draw() {
  const el = canvas.value
  if (!el) return
  const w = el.clientWidth,
    h = el.clientHeight,
    ratio = window.devicePixelRatio || 1
  el.width = w * ratio
  el.height = h * ratio
  const g = el.getContext('2d')
  if (!g || !h || !w) return
  const s = Math.max(w / 680, h / 290)
  g.scale(ratio * s, ratio * s)
  g.translate(w / s - 680, h / s - 290)
  g.lineWidth = 0.8
  g.strokeStyle = '#adc4ae'
  function path(points: number[][], fill?: string) {
    if (!g) return
    g.beginPath()
    points.forEach(([x, y], i) => (i ? g.lineTo(x, y) : g.moveTo(x, y)))
    if (fill) {
      g.closePath()
      g.fillStyle = fill
      g.fill()
    }
    g.stroke()
  }
  g.globalAlpha = 0.32
  for (let j = 0; j < 4; j++) {
    const dots = Array.from({ length: 101 }, (_, i) => [
      i * 7,
      116 + j * 12 - 12 * Math.sin(i / 9 + j * 0.5) - 8 * Math.sin(i / 4 + 1) - 4 * Math.cos(i / 3),
    ])
    path(dots)
  }
  g.globalAlpha = 0.72
  function hall(x: number, y: number, k: number, towers: number) {
    if (!g) return
    g.save()
    g.translate(x, y)
    g.scale(k, k)
    for (let level = 0; level < towers; level++) {
      const a = level * 20,
        b = -level * 53
      path(
        [
          [a + 20, b - 4],
          [152 - a, b - 4],
          [152 - a, b - 45],
          [a + 20, b - 45],
        ],
        '#274d43',
      )
      for (let i = a + 23; i < 150 - a; i += 13) {
        path([
          [i, b - 5],
          [i, b - 40],
        ])
        path([
          [i + 3, b - 5],
          [i + 3, b - 40],
        ])
        if (i + 9 < 148 - a) {
          path([
            [i + 4, b - 30],
            [i + 10, b - 30],
            [i + 10, b - 15],
            [i + 4, b - 15],
            [i + 4, b - 30],
          ])
        }
      }
      const roof = (t: number) =>
        b - 41 - 27 * Math.pow(Math.sin(Math.PI * t), 0.68) - 9 * Math.pow(Math.abs(2 * t - 1), 10)
      const roofPts = Array.from({ length: 61 }, (_, i) => [
        a - 3 + ((180 - a * 2) * i) / 60,
        roof(i / 60),
      ])
      const base = (t: number) => b - 39 - 8 * Math.pow(Math.abs(2 * t - 1), 5)
      path(
        [
          ...roofPts,
          ...Array.from({ length: 61 }, (_, i) => [
            a - 3 + (180 - a * 2) * (1 - i / 60),
            base(1 - i / 60),
          ]),
        ],
        '#24463e',
      )
      for (let i = 1; i < 46; i++) {
        const t = i / 46,
          px = a - 3 + (180 - 2 * a) * t
        path([
          [px + (0.5 - t) * 18, roof(t)],
          [px, base(t)],
        ])
      }
      path([
        [a + 35, b - 70],
        [a + 43, b - 66],
        [128 - a, b - 66],
        [136 - a, b - 70],
      ])
      path([
        [a + 38, b - 37],
        [135 - a, b - 37],
      ])
      path([
        [a + 18, b - 2],
        [153 - a, b - 2],
      ])
    }
    g.restore()
  }
  hall(64, 239, 0.77, 1)
  hall(188, 229, 0.98, 2)
  hall(405, 217, 1.1, 2)
  hall(551, 251, 1.02, 1)
  path(
    [
      [0, 279],
      [148, 240],
      [287, 258],
      [433, 224],
      [680, 263],
      [680, 290],
      [0, 290],
    ],
    '#23493f',
  )
  for (let j = 0; j < 4; j++) {
    path([
      [0, 279 + j * 4],
      [148, 240 + j * 4],
      [287, 258 + j * 4],
      [433, 224 + j * 4],
      [680, 263 + j * 4],
    ])
  }
}
onMounted(() => {
  observer = new ResizeObserver(draw)
  if (canvas.value) observer.observe(canvas.value)
  draw()
})
onBeforeUnmount(() => observer?.disconnect())
</script>
<template><canvas ref="canvas" class="architecture" aria-hidden="true" /></template>
