<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { pages } from '@/router/modules/menu'
import { useSession } from '@/store/modules/user'
const route = useRoute(),
  session = useSession()
const next = computed(() => pages.find((p) => session.has(p.permission))?.id)
</script>
<template>
  <section class="panel centered">
    <el-result
      icon="warning"
      :title="
        route.path === '/forbidden'
          ? '暂无访问权限'
          : route.path === '/unavailable'
            ? '服务连接失败'
            : '页面未找到'
      "
    >
      <template #extra>
        <router-link
          :to="
            route.path === '/unavailable'
              ? String(route.query.next || '/home')
              : next
                ? '/' + next
                : '/login'
          "
        >
          <el-button type="primary">
            {{ route.path === '/unavailable' ? '重新连接' : '返回工作台' }}
          </el-button>
        </router-link>
      </template>
    </el-result>
  </section>
</template>
