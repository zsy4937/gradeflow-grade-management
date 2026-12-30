<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { api } from '../api/http'
import { auth } from '../stores/auth'
import { toast } from '../utils/toast'
const route = useRoute(), router = useRouter()
const form = reactive({ username: '', password: '' }), showPwd = ref(false), loading = ref(false), error = ref(route.query.expired ? '登录状态已过期，请重新登录' : '')
const stats = reactive({ majors: '—', classes: '—', courses: '—' })
onMounted(async () => {
  try {
    const data = await api('/public/registration-options')
    stats.majors = data.majors.length
    stats.classes = data.classes.length
    stats.courses = data.courseCount
  } catch { /* 展示层降级为占位符，不阻断登录 */ }
})
const demos = [
  { role: '管理员', user: 'admin', pwd: 'Admin@123456', desc: '学籍、教学资源与全校成绩治理', icon: 'shield', tone: 'avatar' },
  { role: '教师', user: 'T1001', pwd: 'Teacher@123456', desc: '教学班成绩录入、核算与发布', icon: 'user', tone: 'avatar-teal' },
  { role: '学生', user: '2023010101', pwd: 'Student@123456', desc: '查看已发布的成绩与学业分析', icon: 'school', tone: 'avatar-amber' }
]
function fill(d) { form.username = d.user; form.password = d.pwd; error.value = '' }
async function submit() {
  if (!form.username.trim() || !form.password) { error.value = '请输入用户名和密码'; return }
  loading.value = true; error.value = ''
  try {
    const user = await auth.login(form.username.trim(), form.password)
    toast.success(`欢迎回来，${user.realName}`)
    const redirect = route.query.redirect
    router.replace(typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : auth.homePath())
  } catch (e) { error.value = e.message || '登录失败，请稍后重试' } finally { loading.value = false }
}
</script>
<template>
  <div class="auth-shell">
    <div class="auth-card">
      <section class="auth-art">
        <div class="auth-orbit"></div>
        <div class="auth-logo"><span><AppIcon name="award" :size="24" /></span><div><strong>大学生成绩管理系统</strong><small>GRADE MANAGEMENT</small></div></div>
        <div class="auth-quote">
          <div class="kicker">ACADEMIC JOURNEY, CLEARLY</div>
          <h1>让每一次成长，<br />都<em>清晰可见</em>。</h1>
          <p>从一门课的成绩，到一段学业的轨迹。<br />我们连接教学中的每一份认真。</p>
        </div>
        <div class="auth-stats"><div><strong>{{ stats.majors }}</strong><span>覆盖专业</span></div><div><strong>{{ stats.classes }}</strong><span>教学班级</span></div><div><strong>{{ stats.courses }}</strong><span>开设课程</span></div></div>
      </section>
      <section class="auth-form">
        <router-link to="/login" class="auth-back"><AppIcon name="arrowLeft" :size="13" />返回登录</router-link>
        <div class="auth-heading"><div class="overline">WELCOME BACK</div><h2>你好，欢迎回来</h2><p>登录大学生成绩管理系统，继续你的教学与学习之旅。</p></div>
        <form @submit.prevent="submit">
          <div class="field"><label for="login-username">用户名 / 学号 / 工号</label><div class="input-wrap"><AppIcon name="user" :size="17" /><input id="login-username" v-model="form.username" class="input" autocomplete="username" placeholder="请输入您的账号" /></div></div>
          <div class="field"><label for="login-password">登录密码</label><div class="input-wrap"><AppIcon name="lock" :size="17" /><input id="login-password" v-model="form.password" class="input" :type="showPwd ? 'text' : 'password'" autocomplete="current-password" placeholder="请输入登录密码" /><button type="button" class="icon-btn input-icon-right auth-password-toggle" :aria-label="showPwd ? '隐藏密码' : '显示密码'" @click="showPwd = !showPwd"><AppIcon :name="showPwd ? 'eyeOff' : 'eye'" :size="17" /></button></div></div>
          <Transition name="fade-slide"><div v-if="error" class="form-error"><AppIcon name="warn" :size="16" />{{ error }}</div></Transition>
          <button class="btn btn-primary btn-block auth-submit" :disabled="loading"><span v-if="loading" class="spinner small light"></span>{{ loading ? '正在验证身份…' : '登 录' }}<AppIcon v-if="!loading" name="arrowRight" :size="17" /></button>
        </form>
        <div class="auth-divider">演示账号 · 点击自动填充</div>
        <div class="demo-accounts"><button v-for="d in demos" :key="d.user" type="button" class="demo-account" :class="{ active: form.username === d.user }" @click="fill(d)"><span :class="d.tone"><AppIcon :name="d.icon" :size="15" /></span><div><strong>{{ d.role }} · {{ d.user }}</strong><small>{{ d.desc }}</small></div><AppIcon name="chevronRight" :size="15" /></button></div>
        <div class="auth-switch">还没有学生账号？<router-link to="/register" class="text-link">注册学籍 <AppIcon name="arrowRight" :size="13" /></router-link></div>
        <div class="auth-legal">账号仅限本人使用 · 所有成绩改动均留痕审计</div>
      </section>
    </div>
  </div>
</template>
