import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

import App from './App.vue'
import router from './router'
import store from './store'

// 引入共享模块样式
import 'sso-shared/styles'

// 引入本地样式
import '@/styles/index.scss'

// 注册SVG图标
import 'virtual:svg-icons-register'

// 注册Element Plus图标
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 注册共享组件
import { Pagination, DictTag, AvatarUpload, SvgIcon } from 'sso-shared/components'

const app = createApp(App)

// 注册所有图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 注册共享组件
app.component('Pagination', Pagination)
app.component('DictTag', DictTag)
app.component('AvatarUpload', AvatarUpload)
app.component('SvgIcon', SvgIcon)

// 注册权限指令
import permission from '@/directive/permission'
app.directive('hasPermi', permission)

app.use(ElementPlus, { locale: zhCn })
app.use(router)
app.use(store)

app.mount('#app')