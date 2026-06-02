import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import FloatingVue from 'floating-vue'
import 'floating-vue/dist/style.css'
import './styles/theme.css'
import './styles/reset.css'
import './styles/components.css'
import './styles/base.css'

createApp(App).use(router).use(FloatingVue).mount('#app')
