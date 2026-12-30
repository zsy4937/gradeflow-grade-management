<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from './AppIcon.vue'
import ModalDialog from './ModalDialog.vue'
import EmptyState from './EmptyState.vue'
import PaginationBar from './PaginationBar.vue'
import { api } from '../api/http'
import { toast } from '../utils/toast'
import { STATUS_LABEL, formatDate } from '../utils/format'
const props = defineProps({ kind: { type: String, required: true } })
const route = useRoute(), isStudent = computed(() => props.kind === 'students'), meta = ref({ classes: [], departments: [], majors: [] })
const rows = ref([]), total = ref(0), page = ref(1), size = 8, loading = ref(true), error = ref(''), saving = ref(false), modal = ref(false), editing = ref(null), formError = ref('')
const filters = reactive({ keyword: '', classId: route.query.classId || '', department: '', status: route.query.status || '' })
const blank = () => isStudent.value ? { studentNo: '', name: '', gender: '男', classId: '', phone: '', email: '', password: '' } : { teacherNo: '', name: '', title: '讲师', department: meta.value.departments?.[0] || '', phone: '', email: '', password: '' }
const form = reactive(blank())
const label = computed(() => isStudent.value ? '学生' : '教师'), noun = computed(() => isStudent.value ? '学籍' : '档案'), endpoint = computed(() => isStudent.value ? '/admin/students' : '/admin/teachers')
const query = computed(() => { const q = { page: page.value, size }; if (filters.keyword.trim()) q.keyword = filters.keyword.trim(); if (filters.status) q.status = filters.status; if (isStudent.value && filters.classId) q.classId = filters.classId; if (!isStudent.value && filters.department) q.department = filters.department; return q })
async function load() { loading.value = true; error.value = ''; try { const r = await api(endpoint.value, { params: query.value }); rows.value = r.items; total.value = r.total } catch (e) { error.value = e.message } finally { loading.value = false } }
let timer
function search() { clearTimeout(timer); timer = setTimeout(() => { page.value = 1; load() }, 280) }
function reset() { Object.assign(filters, { keyword: '', classId: '', department: '', status: '' }); page.value = 1; load() }
function open(row = null) {
  editing.value = row; formError.value = ''; Object.assign(form, blank())
  if (row) { Object.keys(form).forEach(k => { if (row[k] != null && k !== 'password') form[k] = row[k] }); if (isStudent.value) form.classId = row.classId }
  modal.value = true
}
function payload() { const data = { ...form }; delete data.password; if (form.password) data.password = form.password; if (isStudent.value) data.classId = Number(data.classId); ['classId','gradeYear'].forEach(k => { if (data[k] === '') delete data[k] }); Object.keys(data).forEach(k => { if (data[k] === '') data[k] = null }); return data }
async function save() {
  formError.value = ''
  if (!isStudent.value && !form.teacherNo && !editing.value) formError.value = '请输入教师工号'
  else if (form.phone && !/^[0-9+\- ]{6,30}$/.test(form.phone)) formError.value = '手机号码格式不正确'
  if (formError.value) return
  saving.value = true
  try { const r = editing.value ? await api(`${endpoint.value}/${editing.value.id}`, { method: 'PUT', body: payload() }) : await api(endpoint.value, { method: 'POST', body: payload() }); toast.success(editing.value ? `${label.value}${noun.value}已更新` : `${label.value}${noun.value}已创建`); modal.value = false; if (!editing.value && r?.name) await load() }
  catch (e) { formError.value = e.message } finally { saving.value = false }
}
async function toggle(row) { const next = row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'; if (!window.confirm(`确认${next === 'ACTIVE' ? '恢复' : '停用'}${label.value}“${row.name}”吗？`)) return; try { await api(`${endpoint.value}/${row.id}/status`, { method: 'PATCH', body: { status: next } }); toast.success(`${label.value}已${next === 'ACTIVE' ? '恢复启用' : '停用'}`); load() } catch (e) { toast.error(e.message) } }
watch(() => filters.status, () => { page.value = 1; load() }); watch(() => filters.classId, () => { page.value = 1; load() }); watch(() => filters.department, () => { page.value = 1; load() })
onMounted(async () => { try { meta.value = await api('/meta/options') } catch (e) { error.value = e.message } load() })
</script>
<template>
  <div class="page-body">
    <div class="page-head"><div><div class="eyebrow">{{ isStudent ? 'Student Records' : 'Faculty Office' }}</div><h1>{{ isStudent ? '学生学籍' : '教师档案' }}</h1><p>{{ isStudent ? '维护在籍学生的基本档案、专业班级归属与账号状态，注册申请在此审核。' : '统一管理授课教师档案与账号启用状态，保障教学任务有序开展。' }}</p></div><div class="page-actions"><button class="btn btn-primary" @click="open()"><AppIcon name="plus" :size="17" />新增{{ isStudent ? '学生' : '教师' }}</button></div></div>
    <div class="toolbar">
      <div class="input-wrap"><AppIcon name="search" :size="17" /><input v-model="filters.keyword" class="input" :placeholder="`搜索${isStudent ? '姓名 / 学号 / 手机' : '姓名 / 工号 / 院系'}`" @input="search" /></div>
      <select v-if="isStudent" v-model="filters.classId" class="select" aria-label="按班级筛选"><option value="">全部班级</option><option v-for="c in meta.classes" :key="c.id" :value="c.id">{{ c.name }}</option></select>
      <select v-else v-model="filters.department" class="select" aria-label="按院系筛选"><option value="">全部院系</option><option v-for="d in meta.departments" :key="d" :value="d">{{ d }}</option></select>
      <select v-model="filters.status" class="select" aria-label="按状态筛选"><option value="">全部状态</option><option value="ACTIVE">在籍 / 启用</option><option value="INACTIVE">停用</option><option value="PENDING">待审核</option></select>
      <button v-if="filters.keyword || filters.classId || filters.department || filters.status" class="btn btn-ghost btn-sm" @click="reset"><AppIcon name="refresh" :size="14" />重置</button>
      <div class="toolbar-spacer"></div><span class="toolbar-count">共 <strong>{{ total }}</strong> 条{{ noun }}记录</span>
    </div>
    <div class="table-card">
      <div v-if="loading" class="loading-block"><span class="spinner"></span>正在读取{{ noun }}数据…</div>
      <EmptyState v-else-if="error" icon="warn" title="数据加载失败" :description="error"><button class="btn btn-secondary btn-sm" @click="load">重新加载</button></EmptyState>
      <EmptyState v-else-if="!rows.length" icon="users" :title="`没有找到符合条件的${label}`" description="可以调整筛选条件，或新增一条记录。"><button class="btn btn-primary btn-sm" @click="open()">新增{{ label }}</button></EmptyState>
      <template v-else>
        <div class="table-wrap"><table class="data-table"><thead><tr><th>{{ isStudent ? '学生' : '教师' }}</th><th v-if="isStudent">学号 / 性别</th><th v-else>职称</th><th>{{ isStudent ? '专业与班级' : '所属院系' }}</th><th>联系方式</th><th>状态</th><th>建档时间</th><th>操作</th></tr></thead><tbody>
          <tr v-for="(r, i) in rows" :key="r.id"><td><div class="person"><div class="avatar" :class="'avatar-' + ['', 'teal','amber','violet'][i % 4]">{{ r.name?.slice(-2) }}</div><div class="person-main"><div class="person-name">{{ r.name }}</div><div class="person-sub">{{ isStudent ? r.majorName : r.department }}</div></div></div></td>
            <td v-if="isStudent"><div class="cell-title mono">{{ r.studentNo }}</div><div class="cell-sub">{{ r.gender }} · {{ r.enrollmentYear }}级</div></td><td v-else><span class="badge no-dot badge-info">{{ r.title || '教师' }}</span><div class="cell-sub mono" style="margin-top:5px">{{ r.teacherNo }}</div></td>
            <td><div class="cell-title">{{ isStudent ? r.className : r.department }}</div><div class="cell-sub">{{ isStudent ? r.majorName : '授课教师' }}</div></td>
            <td><div class="cell-title" style="font-weight:500">{{ r.phone || '未填写' }}</div><div class="cell-sub">{{ r.email || '—' }}</div></td>
            <td><span class="badge" :class="'badge-' + (r.status || '').toLowerCase()">{{ STATUS_LABEL[r.status] || r.status }}</span></td>
            <td class="muted mono" style="white-space:nowrap">{{ formatDate(r.createdAt) }}</td>
            <td><div class="table-actions"><button class="btn btn-ghost btn-sm" @click="open(r)"><AppIcon name="edit" :size="14" />编辑</button><button v-if="isStudent && r.status === 'PENDING'" class="btn btn-teal btn-sm" @click="toggle(r)"><AppIcon name="check" :size="14" />通过</button><button v-else class="btn btn-ghost btn-sm" :style="{color: r.status === 'ACTIVE' ? 'var(--danger)' : 'var(--success)'}" @click="toggle(r)">{{ r.status === 'ACTIVE' ? '停用' : '启用' }}</button></div></td>
          </tr>
        </tbody></table></div>
        <div class="table-footer"><PaginationBar :page="page" :size="size" :total="total" @change="p => { page = p; load() }" /></div>
      </template>
    </div>
    <ModalDialog v-model="modal" :title="editing ? `编辑${label}${noun}` : `新增${label}${noun}`" :subtitle="isStudent ? '学号与姓名将用于成绩单和学籍档案。' : '工号用于登录教师端，请确保院系信息准确。'" width="590px">
      <form id="people-form" class="form-grid" @submit.prevent="save">
        <div class="field"><label>{{ isStudent ? '学号' : '工号' }} <span class="required">*</span></label><input :value="isStudent ? form.studentNo : form.teacherNo" class="input" :disabled="!!editing" @input="isStudent ? form.studentNo = $event.target.value : form.teacherNo = $event.target.value" maxlength="20" :placeholder="isStudent ? '如 2023010101' : '如 T1013'" required /></div>
        <div class="field"><label>姓名 <span class="required">*</span></label><input v-model="form.name" class="input" maxlength="40" placeholder="真实姓名" required /></div>
        <template v-if="isStudent"><div class="field"><span class="label">性别</span><div class="segmented"><button v-for="g in ['男','女']" :key="g" type="button" :class="{active: form.gender === g}" @click="form.gender = g">{{ g }}</button></div></div><div class="field"><label>所属班级 <span class="required">*</span></label><select v-model="form.classId" class="select" required><option value="" disabled>请选择班级</option><option v-for="c in meta.classes" :key="c.id" :value="c.id">{{ c.name }} · {{ c.majorName }}</option></select></div></template>
        <template v-else><div class="field"><label>职称</label><select v-model="form.title" class="select"><option v-for="t in ['教授','副教授','讲师','助教']" :key="t">{{ t }}</option></select></div><div class="field"><label>所属院系 <span class="required">*</span></label><select v-model="form.department" class="select" required><option v-for="d in meta.departments" :key="d">{{ d }}</option></select></div></template>
        <div class="field"><label>手机号码</label><input v-model="form.phone" class="input" maxlength="30" placeholder="选填" /></div><div class="field"><label>电子邮箱</label><input v-model="form.email" class="input" type="email" maxlength="100" placeholder="选填" /></div>
        <div class="field span-2"><label>{{ editing ? '重置登录密码' : '初始登录密码' }} <span v-if="!editing" class="required">*</span></label><input v-model="form.password" class="input" type="password" minlength="8" maxlength="64" :required="!editing" autocomplete="new-password" :placeholder="editing ? '留空则保持原密码不变' : '至少 8 位，建议包含字母、数字和符号'" /><small v-if="editing">仅需重置时填写；修改后该账号需使用新密码登录。</small></div>
        <Transition name="fade-slide"><div v-if="formError" class="form-error span-2"><AppIcon name="warn" :size="16" />{{ formError }}</div></Transition>
      </form>
      <template #footer><button class="btn btn-secondary" @click="modal = false">取消</button><button class="btn btn-primary" form="people-form" :disabled="saving"><span v-if="saving" class="spinner small light"></span>{{ saving ? '保存中…' : '保存' + noun }}</button></template>
    </ModalDialog>
  </div>
</template>
