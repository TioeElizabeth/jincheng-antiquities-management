import { createRouter, createWebHistory } from 'vue-router'
import { pages } from '@/router/modules/menu'
import { useSession } from '@/store/modules/user'
import { ApiError, tokenKey } from '@/config/axios/request'
import Login from '@/views/Login/index.vue'
import Shell from '@/layout/Layout.vue'
import State from '@/views/Error/index.vue'

const views = {
  Home: () => import('@/views/Home/index.vue'),
  Messages: () => import('@/views/system/notice/index.vue'),
  Archives: () => import('@/views/heritage/archive/index.vue'),
  Categories: () => import('@/views/heritage/catalog/index.vue'),
  Cases: () => import('@/views/heritage/workflow/index.vue'),
  Organization: () => import('@/views/heritage/organization/index.vue'),
  Users: () => import('@/views/system/user/index.vue'),
  Roles: () => import('@/views/system/role/index.vue'),
  Audits: () => import('@/views/system/logger/index.vue'),
  Overview: () => import('@/views/heritage/overview/index.vue'),
}
export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: Login },
    { path: '/unavailable', component: State },
    {
      path: '/',
      component: Shell,
      children: [
        { path: '', redirect: '/home' },
        { path: 'archives', redirect: '/property' },
        { path: 'categories', redirect: '/property' },
        ...pages.map((p) => ({
          path: p.id,
          component: views[p.view],
          meta: { page: p },
        })),
        { path: 'forbidden', component: State },
        { path: ':pathMatch(.*)*', component: State },
      ],
    },
  ],
})
router.beforeEach(async (to) => {
  const session = useSession()
  if (to.path === '/login' || to.path === '/unavailable') return true
  if (!sessionStorage.getItem(tokenKey)) return { path: '/login', query: { next: to.fullPath } }
  try {
    await session.refresh()
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) {
      session.clear()
      return '/login'
    }
    return { path: '/unavailable', query: { next: to.fullPath } }
  }
  const page = pages.find((p) => '/' + p.id === to.path)
  if (page && !session.has(page.permission)) return '/forbidden'
})
