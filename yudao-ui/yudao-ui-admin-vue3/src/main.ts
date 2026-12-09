import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import '@/styles/index.css'
import { router } from '@/router/index'
import { useSession } from '@/store/modules/user'
import App from '@/App.vue'
const app = createApp(App)
app.use(createPinia()).use(router).use(ElementPlus, { locale: zhCn }).mount('#app')
window.addEventListener('session-expired', () => {
  useSession().clear()
  void router.replace('/login')
})
