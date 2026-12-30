<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { api } from '../api/http'
import { toast } from '../utils/toast'
const router = useRouter(), loading = ref(false), optionsLoading = ref(true), error = ref(''), majors = ref([]), classes = ref([])
const form = reactive({ studentNo: '', name: '', gender: '男', majorId: '', classId: '', phone: '', email: '', password: '', confirm: '' })
const availableClasses = computed(() => { const major = majors.value.find(m => m.id === Number(form.majorId)); return major ? classes.value.filter(c => c.majorName === major.name) : [] })
onMounted(async () => { try { const data = await api('/public/registration-options'); majors.value = data.majors; classes.value = data.classes } catch (e) { error.value = e.message } finally { optionsLoading.value = false } })
function changedMajor() { form.classId = '' }
async function submit() {
  error.value = ''
  if (!form.studentNo.trim()) error.value = '请输入学号'
  else if (!/^\d{4,20}$/.test(form.studentNo.trim())) error.value = '学号必须为 4–20 位数字'
  else if (!form.name.trim()) error.value = '请输入真实姓名'
  else if (!form.majorId || !form.classId) error.value = '请选择专业与班级'
  else if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) error.value = '邮箱格式不正确'
  else if (form.password.length < 8) error.value = '密码至少需要 8 位'
  else if (form.password !== form.confirm) error.value = '两次输入的密码不一致'
  if (error.value) return
  loading.value = true
  try { await api('/auth/register', { method: 'POST', body: { ...form, studentNo: form.studentNo.trim(), name: form.name.trim(), password: form.password, majorId: Number(form.majorId), classId: Number(form.classId), phone: form.phone.trim() || null, email: form.email.trim() || null } }); toast.success('学籍注册成功，请使用学号登录'); router.push('/login') }
  catch (e) { error.value = e.message } finally { loading.value = false }
}
</script>
<template>
  <div class="auth-shell">
    <div class="auth-card" style="min-height:740px">
      <section class="auth-art"><div class="auth-orbit"></div><div class="auth-logo"><span><AppIcon name="award" :size="24" /></span><div><strong>大学生成绩管理系统</strong><small>GRADE MANAGEMENT</small></div></div><div class="auth-quote"><div class="kicker">NEW CHAPTER STARTS HERE</div><h1>开启你的<br /><em>大学学业篇章</em>。</h1><p>完成学籍注册后，即可查询已发布的课程成绩，<br />追踪学分进度，看见自己的每一次进步。</p></div><div class="auth-stats"><div><strong>100%</strong><span>成绩数据可验证</span></div><div><strong>实时</strong><span>学业进展反馈</span></div></div></section>
      <section class="auth-form" style="padding-top:34px;padding-bottom:32px"><router-link to="/login" class="auth-back"><AppIcon name="arrowLeft" :size="13" />已有账号？返回登录</router-link><div class="auth-heading" style="margin-bottom:19px"><div class="overline">STUDENT REGISTRATION</div><h2>创建学生账号</h2><p>请使用真实学籍信息注册，带 <span class="required">*</span> 为必填项。</p></div>
        <form @submit.prevent="submit" style="gap:13px">
          <div class="form-grid">
            <div class="field"><label for="reg-no">学号 <span class="required">*</span></label><input id="reg-no" v-model="form.studentNo" class="input" maxlength="20" autocomplete="username" placeholder="如 2023010101" /></div>
            <div class="field"><label for="reg-name">姓名 <span class="required">*</span></label><input id="reg-name" v-model="form.name" class="input" maxlength="40" autocomplete="name" placeholder="请输入真实姓名" /></div>
            <div class="field"><label for="reg-major">专业 <span class="required">*</span></label><select id="reg-major" v-model="form.majorId" class="select" :disabled="optionsLoading" @change="changedMajor"><option value="" disabled>{{ optionsLoading ? '加载中…' : '请选择专业' }}</option><option v-for="m in majors" :key="m.id" :value="m.id">{{ m.name }}（{{ m.code }}）</option></select></div>
            <div class="field"><label for="reg-class">班级 <span class="required">*</span></label><select id="reg-class" v-model="form.classId" class="select" :disabled="!form.majorId"><option value="" disabled>{{ form.majorId ? '请选择班级' : '请先选择专业' }}</option><option v-for="c in availableClasses" :key="c.id" :value="c.id">{{ c.name }} · {{ c.gradeYear }}级</option></select></div>
            <div class="field"><span class="label">性别 <span class="required">*</span></span><div class="segmented" style="width:fit-content"><button v-for="g in ['男','女']" :key="g" type="button" :class="{ active: form.gender === g }" @click="form.gender = g">{{ g }}</button></div></div>
            <div class="field"><label for="reg-phone">手机号码</label><input id="reg-phone" v-model="form.phone" class="input" maxlength="30" autocomplete="tel" placeholder="选填，用于联系" /></div>
            <div class="field span-2"><label for="reg-email">电子邮箱</label><input id="reg-email" v-model="form.email" class="input" type="email" maxlength="100" autocomplete="email" placeholder="选填，如 name@stu.jxust.edu.cn" /></div>
            <div class="field"><label for="reg-pwd">设置密码 <span class="required">*</span></label><input id="reg-pwd" v-model="form.password" class="input" type="password" minlength="8" maxlength="64" autocomplete="new-password" placeholder="至少 8 位字符" /></div>
            <div class="field"><label for="reg-confirm">确认密码 <span class="required">*</span></label><input id="reg-confirm" v-model="form.confirm" class="input" type="password" minlength="8" maxlength="64" autocomplete="new-password" placeholder="请再次输入密码" /></div>
          </div>
          <Transition name="fade-slide"><div v-if="error" class="form-error"><AppIcon name="warn" :size="16" />{{ error }}</div></Transition>
          <button class="btn btn-primary btn-block auth-submit" :disabled="loading || optionsLoading"><span v-if="loading" class="spinner small light"></span>{{ loading ? '正在提交学籍注册…' : '完成注册' }}<AppIcon v-if="!loading" name="arrowRight" :size="17" /></button>
        </form><div class="auth-legal">注册即表示同意学校学籍信息管理规定 · 注册后由系统即时进行学籍信息核验</div>
      </section>
    </div>
  </div>
</template>
