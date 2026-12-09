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
        <div>
          <b>{{ r.title }}</b>
          <small>{{ dateText(r.createdAt) }}</small>
        </div>
        <router-link v-if="target(r)" :to="target(r)!" class="text-link">查看事项</router-link>
        <el-button v-if="!r.isRead" link type="primary" @click="read(r.id)">标为已读</el-button>
        <span v-else class="muted">已读</span>
      </li>
    </ul>
    <el-empty v-else description="暂无消息" />
    <Paging :page="page" :size="size" :total="total" @change="changePage" />
  </section>
</template>
