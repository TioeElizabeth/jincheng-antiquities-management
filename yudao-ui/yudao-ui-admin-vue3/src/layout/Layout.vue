<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  ArrowRight,
  Bell,
  Menu,
  Lock,
  SwitchButton,
  Close,
  Grid,
  Collection,
  MessageBox,
  User,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { groups, pages } from '@/router/modules/menu'
import { useSession } from '@/store/modules/user'
import { api, errorText } from '@/config/axios/request'
import Mark from '@/components/Mark.vue'
import ProfileDialog from '@/components/ProfileDialog.vue'
const route = useRoute(),
  router = useRouter(),
  session = useSession()
const nav = computed(() =>
  groups
    .map((g) => ({ ...g, pages: g.pages.filter((p) => session.has(p.permission)) }))
    .filter((g) => g.pages.length),
)
const active = computed(() => pages.find((p) => '/' + p.id === route.path))
const group = computed(() => groups.find((g) => g.pages.some((p) => p.id === active.value?.id)))
const opened = ref<string[]>(['工作台', '文物产权管理']),
  mobile = ref(false),
  pwd = ref(false),
  profileOpen = ref(false),
  oldPassword = ref(''),
  newPassword = ref(''),
  busy = ref(false),
  error = ref('')
watch(
  () => route.path,
  () => {
    mobile.value = false
    if (group.value && !opened.value.includes(group.value.name)) opened.value.push(group.value.name)
  },
  { immediate: true },
)
function toggle(name: string) {
  opened.value = opened.value.includes(name)
    ? opened.value.filter((g) => g !== name)
    : [...opened.value, name]
}
async function logout() {
  try {
    await api('/auth/logout', 'POST')
    // 先离开工作台再清空会话，避免在含三维组件的页面就地清空用户触发重渲染异常。
    await router.replace('/login')
    session.clear()
  } catch (e) {
    ElMessage.error(errorText(e))
  }
}
async function changePassword() {
  busy.value = true
  error.value = ''
  try {
    await api('/auth/password', 'PUT', {
      oldPassword: oldPassword.value,
      newPassword: newPassword.value,
    })
    await router.replace('/login')
    session.clear()
    ElMessage.success('密码已更新，请重新登录')
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}
function command(c: string) {
  if (c === 'logout') {
    void logout()
    return
  }
  if (c === 'profile') {
    profileOpen.value = true
    return
  }
  oldPassword.value = ''
  newPassword.value = ''
  error.value = ''
  pwd.value = true
}
</script>
<template>
  <div class="workspace" @keydown.esc="mobile = false">
    <a href="#main-content" class="skip">跳到主内容</a>
    <button v-if="mobile" class="scrim" aria-label="关闭菜单" @click="mobile = false"></button>
    <aside class="sidebar" :class="{ open: mobile }">
      <div class="brand">
        <Mark />
        <span>
          晋城古名居
          <small>管理系统</small>
        </span>
        <button class="mobile-only plain" aria-label="关闭菜单" @click="mobile = false">
          <el-icon><Close /></el-icon>
        </button>
      </div>
      <nav aria-label="主导航">
        <div class="nav-label">工作台导航</div>
        <section v-for="g in nav" :key="g.name">
          <button
            class="group-btn"
            :aria-expanded="opened.includes(g.name)"
            @click="toggle(g.name)"
          >
            <el-icon><component :is="g.icon" /></el-icon>
            {{ g.name }}
            <el-icon class="caret" :class="{ expanded: opened.includes(g.name) }">
              <ArrowRight />
            </el-icon>
          </button>
          <div v-if="opened.includes(g.name)" class="subnav">
            <router-link v-for="p in g.pages" :key="p.id" :to="'/' + p.id">
              <span class="nav-dot"></span>
              {{ p.name }}
            </router-link>
          </div>
        </section>
      </nav>
      <div class="side-foot">
        <el-icon><Collection /></el-icon>
        晋城市 · 古名居数字化保护
      </div>
    </aside>
    <div class="main-area">
      <header class="topbar">
        <button class="mobile-only plain" aria-label="打开菜单" @click="mobile = true">
          <el-icon><Menu /></el-icon>
        </button>
        <span class="crumb">
          <el-icon><Grid /></el-icon>
          {{ group?.name || '工作台' }}
          <el-icon><ArrowRight /></el-icon>
          <b>{{ active?.name || '页面状态' }}</b>
        </span>
        <div class="account">
          <router-link
            v-if="session.has('dashboard:read')"
            to="/messages"
            class="icon-link"
            aria-label="查看消息"
          >
            <el-icon><Bell /></el-icon>
          </router-link>
          <span class="divider"></span>
          <el-dropdown @command="command">
            <button class="profile plain">
              <el-avatar :size="34" :src="session.user?.avatar || undefined" class="avatar">
                {{ session.user?.displayName?.slice(0, 1) }}
              </el-avatar>
              <span class="user-name">
                {{ session.user?.displayName }}
                <small>{{ session.user?.roleName }}</small>
              </span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile" :icon="User">个人资料</el-dropdown-item>
                <el-dropdown-item command="password" :icon="Lock">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main id="main-content" class="main-content" tabindex="-1">
        <router-view :key="route.path" />
      </main>
    </div>
    <el-dialog v-model="pwd" title="修改密码" width="440px" destroy-on-close>
      <form class="stack" @submit.prevent="changePassword">
        <label>
          当前密码
          <el-input
            v-model="oldPassword"
            type="password"
            autocomplete="current-password"
            required
            show-password
          />
        </label>
        <label>
          新密码（至少 12 位）
          <el-input
            v-model="newPassword"
            type="password"
            autocomplete="new-password"
            required
            minlength="12"
            show-password
          />
        </label>
        <el-alert v-if="error" type="error" :title="error" :closable="false" />
        <div class="actions">
          <el-button @click="pwd = false">取消</el-button>
          <el-button native-type="submit" type="primary" :loading="busy">保存密码</el-button>
        </div>
      </form>
    </el-dialog>
    <ProfileDialog v-model="profileOpen" />
  </div>
</template>
