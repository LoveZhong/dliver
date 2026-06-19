import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { ElMessage } from 'element-plus'

const app = createApp(App)
app.use(ElementPlus, { locale: zhCn })
app.use(router)

// 全局错误处理 — 防止页面因组件异常变空白
app.config.errorHandler = (err, instance, info) => {
  console.error('[全局错误]', err, info)
  // 静默处理路由导航相关错误（避免干扰用户）
  if (info && info.includes('navigation')) {
    return
  }
  ElMessage.error('页面加载出错，请刷新重试')
}

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}
app.mount('#app')