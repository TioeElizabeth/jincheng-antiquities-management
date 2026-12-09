<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { download, errorText } from '@/config/axios/request'

const props = defineProps<{ path: string; name: string }>()
const busy = ref(false)
async function exportTable() {
  busy.value = true
  try {
    await download(props.path, props.name + '.csv')
  } catch (e) {
    ElMessage.error(errorText(e))
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <el-button :icon="Download" :loading="busy" @click="exportTable">导出{{ name }}</el-button>
</template>
