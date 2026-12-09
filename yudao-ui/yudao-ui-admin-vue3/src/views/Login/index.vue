<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Lock, User, Right } from '@element-plus/icons-vue'
import { useSession } from '@/store/modules/user'
import { errorText } from '@/config/axios/request'
import Architecture from '@/components/Architecture.vue'
import Mark from '@/components/Mark.vue'
import { pages } from '@/router/modules/menu'
const username = ref(''),
  password = ref(''),
  busy = ref(false),
  error = ref('')
const route = useRoute(),
  router = useRouter(),
  session = useSession()
async function submit() {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    await session.login(username.value.trim(), password.value)
    const next = String(route.query.next || '')
    await router.replace(
      pages.some((p) => '/' + p.id === next && session.has(p.permission))
        ? next
        : '/' + (pages.find((p) => session.has(p.permission))?.id || 'forbidden'),
    )
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <main class="login-layout">
    <section class="login-art">
      <div class="login-brand">
        <Mark />
        晋城古名居管理系统
      </div>
      <div class="login-legend">
        <span class="seal-caption">晋 城</span>
        <h1>
          古名居
          <br />
          管理工作台
        </h1>
        <p>产权 · 数字资源 · 隐患巡查 · 组织协同</p>
      </div>
      <Architecture />
    </section>
    <section class="login-panel">
      <form @submit.prevent="submit" class="login-form">
        <small class="overline">工作台登录</small>
        <h2>欢迎登录</h2>
        <p class="muted">使用管理员分配的账号进入工作台。</p>
        <label for="login-user">用户名</label>
        <el-input
          id="login-user"
          v-model="username"
          autocomplete="username"
          required
          :prefix-icon="User"
          placeholder="请输入用户名"
        />
        <label for="login-pass">密码</label>
        <el-input
          id="login-pass"
          v-model="password"
          type="password"
          show-password
          autocomplete="current-password"
          required
          :prefix-icon="Lock"
          placeholder="请输入密码"
        />
        <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
        <el-button native-type="submit" type="primary" :loading="busy">
          登录工作台
          <el-icon><Right /></el-icon>
        </el-button>
      </form>
    </section>
  </main>
</template>
