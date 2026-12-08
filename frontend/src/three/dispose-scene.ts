import * as THREE from 'three'
/** Three.js 的几何与材质驻留显存，路由切换时显式回收共享资源。 */
export function disposeScene(scene: THREE.Object3D) {
  const geometries = new Set<THREE.BufferGeometry>()
  const materials = new Set<THREE.Material>()
  scene.traverse((object) => {
    const mesh = object as THREE.Mesh
    if (mesh.geometry) geometries.add(mesh.geometry)
    if (mesh.material) for (const material of [mesh.material].flat()) materials.add(material)
  })
  for (const item of geometries) item.dispose()
  for (const item of materials) item.dispose()
}
