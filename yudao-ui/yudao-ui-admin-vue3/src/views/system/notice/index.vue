<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { Bell, Check } from '@element-plus/icons-vue'
import { usePaged } from '@/hooks/usePaged'
import { api, dateText, errorText } from '@/config/axios/request'
import PageTitle from '@/components/PageTitle.vue'
import Paging from '@/components/Paging.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import { useSession } from '@/store/modules/user'
const session = useSession()
interface Message {
  id: number
  title: string
  createdAt: string
  isRead: boolean
  caseId?: number
  kind?: string
}
function target(item: Message) {
  if (!item.caseId) return
  const digital = item.kind === 'DOWNLOAD' || item.kind === 'RESOURCE'
  if (!session.has(digital ? 'resource:read' : 'workflow:read')) return
  const path = digital ? '/resources' : item.kind === 'HAZARD' ? '/hazards' : '/changes'
  return { path, query: { caseId: item.caseId } }
}
const { rows, total, page, size, error, loading, load, changePage } = usePaged<Message>('/messages')
async function read(id?: number) {
  try {
    await api('/messages/' + (id ? id + '/read' : 'read-all'), 'POST')
    await load()
    ElMessage.success('已标记为已读')
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
</script>
<template>
  <PageTitle title="消息接收" description="查看业务流转通知与工作提醒。">
    <el-button :icon="Check" @click="read()">全部标为已读</el-button>
  </PageTitle>
  <section class="panel" v-loading="loading">
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <ul v-else-if="rows.length" class="message-list">
      <li v-for="r in rows" :key="r.id">
        <div class="stat-icon green">
          <el-icon><Bell /></el-icon>
        </div>
        <div class="message-copy">
          <b>{{ r.title }}</b>
          <small>{{ dateText(r.createdAt) }}</small>
        </div>
        <div class="message-actions">
          <router-link v-if="target(r)" :to="target(r)!">
            <el-button size="small" type="primary" plain>查看事项</el-button>
          </router-link>
          <el-button v-if="!r.isRead" size="small" @click="read(r.id)">标为已读</el-button>
          <span v-else class="read-state">已读</span>
        </div>
      </li>
    </ul>
    <el-empty v-else description="暂无消息" />
    <Paging :page="page" :size="size" :total="total" @change="changePage" />
  </section>
</template>
<style scoped>
.message-list li {
  align-items: flex-start;
}
.message-copy {
  flex: 1;
  min-width: 0;
}
.message-copy b {
  display: block;
  line-height: 1.6;
  word-break: break-word;
}
.message-actions {
  flex: none;
  width: 186px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}
.message-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
.message-actions .read-state {
  width: 56px;
  text-align: right;
  color: var(--muted);
  font-size: 12px;
}
@media (max-width: 600px) {
  .message-list li {
    flex-wrap: wrap;
  }
  .message-actions {
    width: 100%;
    padding-left: 48px;
    justify-content: flex-start;
  }
}
</style>
