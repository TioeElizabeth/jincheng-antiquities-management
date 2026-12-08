<script setup lang="ts">
defineProps<{ page: number; total: number; size: number }>()
defineEmits<{ change: [page: number] }>()
</script>
<template>
  <div class="pagination">
    <span>共 {{ total }} 条记录</span>
    <el-pagination
      background
      layout="prev, pager, next"
      :pager-count="5"
      :current-page="page"
      :page-size="size"
      :total="total"
      @current-change="$emit('change', $event)"
    />
  </div>
</template>
