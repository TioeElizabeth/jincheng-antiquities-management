<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { dateText } from '@/config/axios/request'
import { usePaged } from '@/hooks/usePaged'
import PageTitle from '@/components/PageTitle.vue'
import ErrorBox from '@/components/ErrorBox.vue'
import Paging from '@/components/Paging.vue'
import { auditPath, type Audit } from '@/api/system/logger'
const { rows, total, page, size, keyword, error, loading, load, search, changePage } =
  usePaged<Audit>(auditPath)
</script>
<template>
  <PageTitle title="操作日志" description="查阅登录、业务变更与授权审计记录。"></PageTitle>
  <section class="panel">
    <form class="filters" @submit.prevent="search">
      <el-input
        v-model="keyword"
        :prefix-icon="Search"
        placeholder="检索审计记录"
        aria-label="检索"
        clearable
      />
      <el-button native-type="submit">查询</el-button>
    </form>
    <ErrorBox v-if="error" :message="error" @retry="load" />
    <el-table v-else v-loading="loading" :data="rows" empty-text="暂无匹配记录">
      <el-table-column prop="username" label="用户名" min-width="115" />

      <el-table-column prop="action" label="操作类型" min-width="145" />
      <el-table-column prop="target" label="对象 / 结果" min-width="210" show-overflow-tooltip />
      <el-table-column label="记录时间" min-width="160">
        <template #default="{ row }">{{ dateText(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <Paging :page="page" :size="size" :total="total" @change="changePage" />
  </section>
</template>
