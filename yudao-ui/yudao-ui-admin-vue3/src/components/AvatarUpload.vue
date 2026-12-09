<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Delete, Plus, UserFilled } from '@element-plus/icons-vue'

const props = defineProps<{ modelValue?: string; size?: number }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const input = ref<HTMLInputElement>()

function choose() {
  input.value?.click()
}

function remove() {
  emit('update:modelValue', '')
}

function picked(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  ;(event.target as HTMLInputElement).value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('图片不能超过 2 MiB')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    const image = new Image()
    image.onload = () => {
      const side = 160
      const canvas = document.createElement('canvas')
      canvas.width = side
      canvas.height = side
      const context = canvas.getContext('2d')
      if (!context) return
      const scale = Math.max(side / image.width, side / image.height)
      const width = image.width * scale
      const height = image.height * scale
      context.drawImage(image, (side - width) / 2, (side - height) / 2, width, height)
      emit('update:modelValue', canvas.toDataURL('image/jpeg', 0.86))
    }
    image.src = String(reader.result)
  }
  reader.readAsDataURL(file)
}
</script>
<template>
  <div class="avatar-editor">
    <el-avatar :size="props.size || 76" :src="props.modelValue || undefined">
      <el-icon><UserFilled /></el-icon>
    </el-avatar>
    <div class="avatar-actions">
      <el-button size="small" :icon="Plus" @click="choose">选择头像</el-button>
      <el-button v-if="props.modelValue" size="small" :icon="Delete" @click="remove">
        移除
      </el-button>
      <small>JPG / PNG，自动裁切为 160×160，最大 2 MiB</small>
    </div>
    <input ref="input" type="file" accept="image/*" hidden @change="picked" />
  </div>
</template>
<style scoped>
.avatar-editor {
  display: flex;
  align-items: center;
  gap: 16px;
}
.avatar-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.avatar-actions small {
  flex-basis: 100%;
  color: var(--muted);
  font-size: 12px;
}
.avatar-editor :deep(.el-avatar img) {
  object-fit: cover;
}
</style>
