import App from './App'
import { createSSRApp } from 'vue'
import { request } from './utils/request.js'
import tabBarBadgeMixin from './mixins/tabbar-badge.js'

export function createApp() {
  const app = createSSRApp(App)
  app.mixin(tabBarBadgeMixin)
  app.config.globalProperties.$request = request
  
  return {
    app
  }
}