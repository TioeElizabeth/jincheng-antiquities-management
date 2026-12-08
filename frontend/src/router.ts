import { createRouter, createWebHistory } from 'vue-router'
import { pages } from './menu'
import { useSession } from './session'
import { ApiError, tokenKey } from './api'
import Login from './views/Login.vue'
import Shell from './views/Shell.vue'
import State from './views/State.vue'

const views = import.meta.glob('./views/*.vue')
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
        ...pages.map((p) => ({
          path: p.id,
          component: views['./views/' + p.view + '.vue'],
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
