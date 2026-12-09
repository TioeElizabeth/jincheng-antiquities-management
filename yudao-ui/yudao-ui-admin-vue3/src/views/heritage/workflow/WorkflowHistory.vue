<script setup lang="ts">
import { ArrowDown } from '@element-plus/icons-vue'
import type { CaseHistoryEntry } from '@/api/heritage/workflow'
import { dateText } from '@/config/axios/request'

defineProps<{ entries: CaseHistoryEntry[]; canReadAttachment: boolean }>()
defineEmits<{ attachment: [id: number] }>()
</script>

<template>
  <ol v-if="entries.length" class="history">
    <li v-for="entry in entries" :key="entry.id" class="history-entry">
      <el-avatar :size="40" :src="entry.actorAvatar || undefined" aria-hidden="true">
        {{ entry.actorName.slice(0, 1) }}
      </el-avatar>
      <article>
        <div class="history-head">
          <strong>{{ entry.actorName }}</strong>
          <span class="tag">{{ entry.action }}</span>
        </div>
        <p v-if="entry.actorPhone" class="history-phone">
          电话
          <a :href="'tel:' + entry.actorPhone.replace(/[^\d+]/g, '')">{{ entry.actorPhone }}</a>
        </p>
        <p v-else class="history-phone">
          {{ entry.actorPhone == null ? '电话未公开' : '未填写电话' }}
        </p>
        <p v-if="entry.note" class="history-note">{{ entry.note }}</p>
        <p v-if="entry.resultText">整改结果 · {{ entry.resultText }}</p>
        <el-button
          v-if="entry.fileId && canReadAttachment"
          link
          type="primary"
          @click="$emit('attachment', entry.id)"
        >
          查看补充材料
        </el-button>
        <time class="history-time" :datetime="entry.createdAt">
          {{ dateText(entry.createdAt) }}
        </time>
      </article>
      <el-icon class="history-arrow" aria-hidden="true"><ArrowDown /></el-icon>
    </li>
  </ol>
  <p v-else class="muted">暂无流转记录</p>
</template>

<style scoped>
.history {
  list-style: none;
  margin: 0 0 18px;
  padding: 0;
}
.history-entry {
  position: relative;
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr);
  align-items: start;
  gap: 12px;
  padding-bottom: 24px;
}
.history-entry:last-child {
  padding-bottom: 0;
}
.history-entry article {
  padding: 12px 14px;
  border: 1px solid #d8e1d6;
  border-radius: 10px;
  background: #f7f9f4;
  overflow-wrap: anywhere;
}
.history-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 10px;
}
.history-entry p {
  margin: 6px 0;
}
.history-entry .el-avatar {
  background: #e6ece1;
  color: #22473d;
}
.history-phone,
.history-time {
  color: #4e655c;
  font-size: 0.82rem;
}
.history-phone a {
  color: #245a49;
  text-decoration: underline;
}
.history-note {
  white-space: pre-wrap;
}
.history-time {
  display: block;
  margin-top: 8px;
}
.history-arrow {
  position: absolute;
  top: 46px;
  bottom: 1px;
  left: 12px;
  display: flex;
  align-items: end;
  height: auto;
  color: #42695b;
}
.history-arrow::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 10px;
  left: calc(50% - 0.5px);
  border-left: 1px solid #8bab99;
}
.history-entry:last-child .history-arrow {
  display: none;
}
</style>
