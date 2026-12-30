<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { auth, ROLE_LABEL } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const open = ref(false)
const loggingOut = ref(false)
const role = computed(() => auth.user?.role)
const base = computed(() => auth.homePath())
watch(() => route.fullPath, () => { open.value = false })
const menus = computed(() => {
  if (role.value === 'ADMIN') return [
    { to: '/admin/dashboard', label: '工作台', icon: 'home' },
    { to: '/admin/students', label: '学生学籍', icon: 'users' },
    { to: '/admin/teachers', label: '教师档案', icon: 'user' },
    { to: '/admin/academics', label: '教学资源', icon: 'layers' },
    { to: '/admin/offerings', label: '教学班与成绩', icon: 'clipboard' },
    { to: '/admin/grades', label: '全校成绩', icon: 'book' },
    { to: '/admin/audit', label: '成绩审计', icon: 'shield' }
  ]
  if (role.value === 'TEACHER') return [
    { to: '/teacher/dashboard', label: '我的工作台', icon: 'home' },
    { to: '/teacher/grades', label: '成绩录入', icon: 'clipboard' },
    { to: '/teacher/remedial', label: '补考重修', icon: 'refresh' }
  ]
  return [
    { to: '/student/dashboard', label: '学习概览', icon: 'home' },
    { to: '/student/grades', label: '我的成绩单', icon: 'clipboard' }
  ]
})
const roleTag = computed(() => ({ ADMIN: '管理端', TEACHER: '教师端', STUDENT: '学生端' }[role.value] || ''))
const pageEyebrow = computed(() => ({ '/admin/dashboard': 'ADMIN CONSOLE', '/admin/students': 'STUDENT RECORDS', '/admin/teachers': 'FACULTY OFFICE', '/admin/academics': 'ACADEMIC RESOURCES', '/admin/offerings': 'COURSE OFFERINGS', '/admin/grades': 'GRADE QUERY', '/admin/audit': 'GRADE AUDIT', '/teacher/dashboard': 'FACULTY DESK', '/teacher/grades': 'GRADE WORKSPACE', '/teacher/remedial': 'REMEDIAL LEARNING', '/student/dashboard': 'STUDENT PORTAL', '/student/grades': 'TRANSCRIPT', '/profile': 'MY ACCOUNT' }[route.path] || '成绩管理'))

async function logout() {
  loggingOut.value = true
  try { await auth.logout(); router.replace('/login') } finally { loggingOut.value = false }
}
</script>

<template>
  <div class="shell">
    <div class="scrim" :class="{ show: open }" @click="open = false"></div>
    <aside class="sidebar" :class="{ open }">
      <router-link :to="base" class="brand">
        <span class="brand-mark"><AppIcon name="award" :size="23" :stroke-width="2" /></span>
        <span><strong>大学生成绩管理系统</strong><small>GRADE MANAGEMENT</small></span>
      </router-link>
      <div class="role-pill"><span class="role-dot"></span> {{ roleTag }}<span class="role-divider"></span>{{ ROLE_LABEL[role] }}</div>
      <nav class="nav" aria-label="主导航">
        <p class="nav-label">工作空间</p>
        <router-link v-for="item in menus" :key="item.to" :to="item.to" class="nav-item" :class="{ active: route.path === item.to || route.path.startsWith(item.to + '/') }">
          <AppIcon :name="item.icon" :size="19" /><span>{{ item.label }}</span><span v-if="route.path === item.to || route.path.startsWith(item.to + '/')" class="nav-pip"></span>
        </router-link>
      </nav>
      <div class="side-user">
        <div class="avatar avatar-sm avatar-teal">{{ auth.user?.realName?.slice(-2) || '成绩' }}</div>
        <div class="side-user-info"><strong>{{ auth.user?.realName }}</strong><small>{{ ROLE_LABEL[role] }} · {{ auth.user?.username }}</small></div>
        <button class="side-logout" :disabled="loggingOut" title="退出登录" @click="logout"><AppIcon name="logout" :size="18" /></button>
      </div>
    </aside>
    <div class="main">
      <header class="topbar">
        <button class="mobile-menu icon-btn" aria-label="打开导航" @click="open = true"><AppIcon name="menu" :size="22" /></button>
        <div class="topbar-title"><span class="top-eyebrow">{{ pageEyebrow }}</span><span class="top-crumb">大学生成绩管理系统 <i>/</i> {{ menus.find(m => route.path.startsWith(m.to))?.label || '个人中心' }}</span></div>
        <div class="topbar-right">
          <span class="term-chip"><AppIcon name="calendar" :size="15" />{{ auth.user?.currentSemesterName || '2026–2027 学年' }}</span>
          <router-link to="/profile" class="top-profile" title="个人中心">
            <div class="avatar avatar-sm avatar-amber">{{ auth.user?.realName?.slice(-2) }}</div>
            <span class="top-user-text"><strong>{{ auth.user?.realName }}</strong><small>{{ ROLE_LABEL[role] }}</small></span>
            <AppIcon name="chevronRight" :size="15" />
          </router-link>
        </div>
      </header>
      <main class="content"><router-view :key="route.fullPath" /></main>
      <footer class="footer"><span>© 2026 大学生成绩管理系统</span></footer>
    </div>
  </div>
</template>

<style scoped>
.shell { min-height: 100vh; display: flex; }
.sidebar { width: 260px; position: fixed; inset: 0 auto 0 0; z-index: 40; display: flex; flex-direction: column; padding: 29px 20px 20px; color: #fff; background: radial-gradient(circle at 15% 5%, rgba(75,110,245,.28), transparent 35%), linear-gradient(180deg,#152344 0%,#101a33 70%,#0c162c 100%); overflow-y: auto; }
.brand { display: flex; gap: 12px; align-items: center; padding: 0 8px; }
.brand-mark { width: 43px; height: 43px; border-radius: 13px; display: flex; align-items: center; justify-content: center; background: linear-gradient(145deg,#4bd4c0,#2d78df); color: #fff; box-shadow: 0 8px 22px rgba(21,154,192,.28); }
.brand strong { display: block; font-size: 15px; font-weight: 700; letter-spacing: .01em; line-height: 1.45; white-space: nowrap; }
.brand small { display: block; font-size: 8.5px; letter-spacing: .15em; text-transform: uppercase; color: #8ea5d1; margin-top: 1px; white-space: nowrap; }
.role-pill { margin: 27px 8px 21px; padding: 8px 11px; display: flex; align-items: center; gap: 7px; font-size: 12px; color: #b8c6e1; border-radius: 9px; background: rgba(255,255,255,.055); border: 1px solid rgba(255,255,255,.065); }
.role-dot { width: 6px; height: 6px; background: #4cd9bf; border-radius: 50%; box-shadow: 0 0 0 3px rgba(76,217,191,.12); }
.role-divider { width: 1px; height: 10px; background: rgba(255,255,255,.17); margin: 0 2px; }
.nav-label { padding: 0 12px; font-size: 10.5px; letter-spacing: .17em; color: #657aa4; margin-bottom: 9px; }
.nav { display: flex; flex-direction: column; gap: 5px; }
.nav-item { position: relative; height: 46px; padding: 0 13px; display: flex; align-items: center; gap: 12px; border-radius: 12px; color: #a6b5d1; font-size: 14px; font-weight: 500; transition: all .2s; }
.nav-item:hover { color: #e9effc; background: rgba(255,255,255,.055); }
.nav-item.active { color: #fff; font-weight: 600; background: linear-gradient(100deg,rgba(77,111,236,.4),rgba(61,103,226,.16)); box-shadow: inset 0 0 0 1px rgba(130,155,255,.14); }
.nav-item.active :deep(.app-icon) { color: #85a5ff; }
.nav-pip { margin-left: auto; width: 5px; height: 5px; border-radius: 50%; background: #79cfff; box-shadow: 0 0 8px #79cfff; }
.side-user { margin-top: auto; display: flex; align-items: center; gap: 10px; padding-top: 18px; border-top: 1px solid rgba(255,255,255,.075); }
.side-user-info { flex: 1; min-width: 0; }
.side-user-info strong { display: block; font-size: 13px; font-weight: 600; }
.side-user-info small { display: block; color: #8297bc; font-size: 10.5px; margin-top: 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.side-logout { border: 0; background: transparent; color: #8196bd; padding: 7px; border-radius: 8px; }
.side-logout:hover { background: rgba(255,255,255,.08); color: #fff; }
.main { margin-left: 260px; flex: 1; min-width: 0; display: flex; flex-direction: column; min-height: 100vh; }
.topbar { height: 78px; padding: 0 36px; display: flex; align-items: center; gap: 18px; background: rgba(255,255,255,.8); border-bottom: 1px solid rgba(227,232,242,.9); backdrop-filter: blur(16px); position: sticky; top: 0; z-index: 30; }
.topbar-title { display: flex; flex-direction: column; gap: 2px; }
.top-eyebrow { font-size: 9px; font-weight: 700; letter-spacing: .18em; color: #3156d9; }
.top-crumb { font-size: 13.5px; color: var(--ink-soft); font-weight: 600; }
.top-crumb i { color: #a3aec1; font-style: normal; margin: 0 5px; }
.topbar-right { margin-left: auto; display: flex; align-items: center; gap: 20px; }
.term-chip { display: inline-flex; align-items: center; gap: 6px; color: var(--muted); font-size: 12px; padding-right: 20px; border-right: 1px solid var(--line); }
.top-profile { display: flex; align-items: center; gap: 9px; color: #929db0; }
.top-user-text strong { display: block; font-size: 13px; color: var(--ink); line-height: 1.5; font-weight: 600; }
.top-user-text small { display: block; color: var(--muted); font-size: 10.5px; line-height: 1.4; }
.mobile-menu { display: none; }
.content { width: 100%; max-width: 1580px; margin: 0 auto; padding: 32px 36px 22px; flex: 1; }
.footer { display: flex; justify-content: space-between; gap: 10px; padding: 12px 36px 22px; color: #9aa5b9; font-size: 11px; letter-spacing: .015em; }
.scrim { display: none; }
@media (max-width: 1080px) { .sidebar { width: 236px; padding-left: 16px; padding-right: 16px; } .brand strong { font-size: 14px; } .main { margin-left: 236px; } .topbar,.content { padding-left: 24px; padding-right: 24px; } .term-chip { display: none; } .footer { padding-left: 24px; padding-right: 24px; } }
@media (max-width: 850px) {
  .sidebar { transform: translateX(-105%); transition: transform .28s var(--ease); width: 256px; } .sidebar.open { transform: none; box-shadow: 20px 0 50px rgba(8,17,39,.28); }
  .main { margin-left: 0; } .mobile-menu { display: inline-flex; } .scrim { display: block; position: fixed; z-index: 35; inset: 0; background: rgba(9,19,44,.45); opacity: 0; pointer-events: none; transition: opacity .25s; } .scrim.show { opacity: 1; pointer-events: auto; }
  .topbar { height: 66px; padding: 0 20px; } .content { padding: 24px 20px 18px; } .footer { padding: 10px 20px 18px; } .footer span:last-child { display: none; }
}
@media (max-width: 520px) { .top-eyebrow { display: none; } .topbar-right { gap: 10px; } .top-user-text,.top-profile > :deep(.app-icon) { display: none; } .topbar { gap: 8px; padding: 0 15px; } .content { padding: 21px 14px 16px; } }
</style>
