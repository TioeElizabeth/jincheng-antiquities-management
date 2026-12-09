<script setup lang="ts">
defineProps<{ message: string }>()
defineEmits<{ retry: [] }>()
</script>
<template>
  <div class="error-box" role="alert">
    {{ message }}
    <el-button link type="primary" @click="$emit('retry')">重试</el-button>
  </div>
</template>
