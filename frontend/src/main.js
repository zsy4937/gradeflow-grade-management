import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './styles/main.css'
import './styles/auth.css'
import { auth } from './stores/auth'

auth.bootstrap()
if (auth.isLoggedIn) auth.refreshMe().catch(() => {})

createApp(App).use(router).mount('#app')
