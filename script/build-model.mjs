import { mkdirSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname } from 'node:path'

// 自建教学院落，米为单位，Y 轴向上。建筑共享几何与材质，不依赖外部纹理或字体。
const document = {
  asset: { version: '2.0', generator: '晋城古名居管理系统 · 参数化院落' },
  scene: 0,
  scenes: [{ name: '松风院 · 虚构示意', nodes: [] }],
  nodes: [],
  meshes: [],
  accessors: [],
  bufferViews: [],
  materials: [],
  buffers: [],
}
const chunks = []
let byteLength = 0
function accessor(values, position) {
  const data = Buffer.alloc(4 * values.length)
  values.forEach((value, i) => data.writeFloatLE(value, i * 4))
  const view =
    document.bufferViews.push({
      buffer: 0,
      byteOffset: byteLength,
      byteLength: data.length,
      target: 34962,
    }) - 1
  chunks.push(data)
  byteLength += data.length
  const spec = { bufferView: view, componentType: 5126, count: values.length / 3, type: 'VEC3' }
  if (position) {
    const axes = [0, 1, 2].map((axis) => values.filter((_, i) => i % 3 === axis))
    spec.min = axes.map((axis) => Math.min(...axis))
    spec.max = axes.map((axis) => Math.max(...axis))
  }
  return document.accessors.push(spec) - 1
}
function geometry(faces) {
  const positions = [],
    normals = []
  for (const face of faces) {
    for (let i = 1; i < face.length - 1; i++) {
      const [a, b, c] = [face[0], face[i], face[i + 1]]
      const u = b.map((n, j) => n - a[j]),
        v = c.map((n, j) => n - a[j])
      const n = [u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]]
      const length = Math.hypot(...n)
      positions.push(...a, ...b, ...c)
      for (let k = 0; k < 3; k++) normals.push(...n.map((x) => x / length))
    }
  }
  return { POSITION: accessor(positions, true), NORMAL: accessor(normals, false) }
}
const x = 0.5
const cube = geometry([
  [
    [-x, -x, x],
    [x, -x, x],
    [x, x, x],
    [-x, x, x],
  ],
  [
    [x, -x, -x],
    [-x, -x, -x],
    [-x, x, -x],
    [x, x, -x],
  ],
  [
    [x, -x, x],
    [x, -x, -x],
    [x, x, -x],
    [x, x, x],
  ],
  [
    [-x, -x, -x],
    [-x, -x, x],
    [-x, x, x],
    [-x, x, -x],
  ],
  [
    [-x, x, x],
    [x, x, x],
    [x, x, -x],
    [-x, x, -x],
  ],
  [
    [-x, -x, -x],
    [x, -x, -x],
    [x, -x, x],
    [-x, -x, x],
  ],
])
// 五道坡折模拟筒瓦屋面下凹的截面。檐口和正脊压盖各自独立。
const profile = [
  [-0.5, 0.04],
  [-0.39, 0.12],
  [-0.23, 0.39],
  [0, 1],
  [0.23, 0.39],
  [0.39, 0.12],
  [0.5, 0.04],
]
const roofFaces = []
for (let i = 1; i < profile.length; i++) {
  const [z1, h1] = profile[i - 1],
    [z2, h2] = profile[i]
  roofFaces.push([
    [-x, h1, z1],
    [-x, h2, z2],
    [x, h2, z2],
    [x, h1, z1],
  ])
  roofFaces.push(
    [
      [-x, 0, z1],
      [-x, 0, z2],
      [-x, h2, z2],
      [-x, h1, z1],
    ].reverse(),
  )
  roofFaces.push([
    [x, 0, z1],
    [x, 0, z2],
    [x, h2, z2],
    [x, h1, z1],
  ])
}
const roof = geometry(roofFaces)
const palette = {
  stone: ['石基', [0.44, 0.45, 0.4]],
  plaster: ['灰墙', [0.66, 0.59, 0.48]],
  wood: ['木构', [0.29, 0.13, 0.075]],
  red: ['朱漆', [0.5, 0.16, 0.09]],
  tile: ['青瓦', [0.12, 0.17, 0.18]],
  ridge: ['脊饰', [0.27, 0.31, 0.3]],
  ground: ['院坪', [0.53, 0.48, 0.37]],
  window: ['窗心', [0.29, 0.36, 0.32]],
}
const meshIds = new Map()
function piece(name, shape, material, position, scale, parent, yaw = 0) {
  const key = (shape === roof ? 'roof' : 'box') + material
  if (!meshIds.has(key)) {
    const [label, rgb] = palette[material]
    let index = document.materials.findIndex((m) => m.name === label)
    if (index < 0)
      index =
        document.materials.push({
          name: label,
          pbrMetallicRoughness: {
            baseColorFactor: [...rgb, 1],
            metallicFactor: 0,
            roughnessFactor: 0.83,
          },
        }) - 1
    meshIds.set(
      key,
      document.meshes.push({ name: key, primitives: [{ attributes: shape, material: index }] }) - 1,
    )
  }
  const node = { name, mesh: meshIds.get(key), translation: position, scale }
  if (yaw) node.rotation = [0, Math.sin(yaw / 2), 0, Math.cos(yaw / 2)]
  parent.push(document.nodes.push(node) - 1)
}
const root = document.scenes[0].nodes
piece('院落台地', cube, 'stone', [0, -0.33, 0], [23, 0.6, 25], root)
piece('铺地', cube, 'ground', [0, 0, 0], [22.6, 0.12, 24.6], root)
function hall(name, cx, cz, width, depth, height, rotation = 0) {
  const children = []
  root.push(
    document.nodes.push({
      name,
      children,
      translation: [cx, 0, cz],
      rotation: [0, Math.sin(rotation / 2), 0, Math.cos(rotation / 2)],
    }) - 1,
  )
  const part = (label, mat, a, b) => piece(label, cube, mat, a, b, children)
  part('条石台明', 'stone', [0, 0.25, 0], [width + 1, 0.5, depth + 1.1])
  part('墙体', 'plaster', [0, height / 2 + 0.42, -0.3], [width, height, depth - 0.6])
  part('檐下横枋', 'wood', [0, height + 0.45, 0], [width + 0.7, 0.3, depth + 0.35])
  const z = depth / 2 + 0.14
  for (const t of [-0.46, -0.16, 0.16, 0.46]) {
    part('檐柱', 'red', [t * width, height / 2 + 0.5, z], [0.22, height, 0.22])
    part('柱础', 'stone', [t * width, 0.58, z], [0.39, 0.22, 0.39])
    part('斗拱', 'wood', [t * width, height + 0.28, z], [0.58, 0.3, 0.52])
  }
  part('板门', 'red', [0, 1.45, depth / 2 - 0.57], [width * 0.18, 2.0, 0.14])
  for (const sign of [-1, 1]) {
    const c = sign * width * 0.3
    part('槛窗', 'window', [c, 1.95, depth / 2 - 0.56], [width * 0.22, 1.38, 0.15])
    for (const t of [-0.1, -0.05, 0, 0.05, 0.1])
      part('窗棂', 'wood', [c + t * width, 1.95, depth / 2 - 0.46], [0.055, 1.4, 0.055])
    for (const h of [1.31, 1.95, 2.59])
      part('窗档', 'wood', [c, h, depth / 2 - 0.46], [width * 0.23, 0.065, 0.065])
  }
  piece(
    '双坡青瓦顶',
    roof,
    'tile',
    [0, height + 0.53, 0],
    [width + 1.5, depth * 0.39, depth + 1.7],
    children,
  )
  part('正脊', 'ridge', [0, height + 0.57 + depth * 0.39, 0], [width + 1.62, 0.2, 0.24])
  for (const sign of [-1, 1])
    part(
      '脊端',
      'ridge',
      [(sign * (width + 1.5)) / 2, height + 0.75 + depth * 0.39, 0],
      [0.23, 0.5, 0.3],
    )
  for (let i = 0; i < 3; i++)
    part(
      '踏步',
      'stone',
      [0, 0.08 * (3 - i), z + 0.42 + i * 0.28],
      [width * 0.36, 0.16 * (3 - i), 0.3],
    )
}
hall('北侧正房', 0, -7.4, 13.6, 4.9, 3.5)
hall('西厢房', -7.4, 0, 8.7, 3.5, 2.75, Math.PI / 2)
hall('东厢房', 7.4, 0, 8.7, 3.5, 2.75, -Math.PI / 2)
hall('南侧门房', 0, 9.3, 5.0, 2.6, 2.8, Math.PI)
for (const side of [-1, 1]) {
  piece('院墙', cube, 'plaster', [side * 10.8, 1.08, 0], [0.36, 2.1, 23], root)
  piece('墙帽', cube, 'tile', [side * 10.8, 2.17, 0], [0.52, 0.18, 23.3], root)
  piece('前墙', cube, 'plaster', [side * 6.65, 1.02, 10.2], [7.9, 1.95, 0.38], root)
}
for (let i = -3; i <= 3; i++)
  for (let j = -2; j <= 2; j++)
    piece('院中青石', cube, 'stone', [j * 0.82, 0.09, i * 1.2], [0.76, 0.08, 1.14], root)
document.buffers = [{ byteLength }]
const json = Buffer.from(JSON.stringify(document)),
  padded = Buffer.alloc((json.length + 3) & ~3, 0x20)
json.copy(padded)
const header = Buffer.alloc(20),
  binHeader = Buffer.alloc(8)
header.write('glTF')
header.writeUInt32LE(2, 4)
header.writeUInt32LE(28 + padded.length + byteLength, 8)
header.writeUInt32LE(padded.length, 12)
header.write('JSON', 16)
binHeader.writeUInt32LE(byteLength)
binHeader.write('BIN\0', 4)
const output = fileURLToPath(
  new URL('../yudao-ui/yudao-ui-admin-vue3/public/models/courtyard.glb', import.meta.url),
)
mkdirSync(dirname(output), { recursive: true })
writeFileSync(output, Buffer.concat([header, padded, binHeader, ...chunks]))
console.log('院落模型已生成，共 ' + document.nodes.length + ' 个构件节点')
