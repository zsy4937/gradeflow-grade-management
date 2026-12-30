<script setup>
import { ref, reactive, onMounted } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import PaginationBar from '../../components/PaginationBar.vue'
import { api } from '../../api/http'
import { formatDate, formatScore } from '../../utils/format'
const rows = ref([]), total = ref(0), page = ref(1), size = 10, loading = ref(true), error = ref('')
const filters = reactive({ keyword: '', action: '' })
const actions = { PUBLISH: { label: '发布成绩单', icon: 'upload', tone: 'green' }, UNLOCK: { label: '解锁成绩单', icon: 'unlock', tone: 'amber' }, UPDATE: { label: '修改成绩', icon: 'edit', tone: 'blue' }, GRADE_UPDATE: { label: '修改成绩', icon: 'edit', tone: 'blue' }, WEIGHT: { label: '调整考核比例', icon: 'refresh', tone: 'amber' }, MAKEUP: { label: '补考登记', icon: 'clock', tone: 'teal' }, RETAKE: { label: '重修登记', icon: 'refresh', tone: 'violet' } }
const info = a => actions[a] || { label: a, icon: 'activity', tone: 'blue' }
function auditScore(row, value) {
  if (['MAKEUP', 'RETAKE'].includes(row.action)) return Number(value).toFixed(2).replace(/\\.?0+$/, '')
  return formatScore(value)
}
async function load() { loading.value = true; error.value = ''; try { const q = { page: page.value, size }; if (filters.keyword.trim()) q.keyword = filters.keyword.trim(); if (filters.action) q.action = filters.action; const r = await api('/admin/audit-logs', { params: q }); rows.value = r.items; total.value = r.total } catch (e) { error.value = e.message } finally { loading.value = false } }
let timer; function search() { clearTimeout(timer); timer = setTimeout(() => { page.value = 1; load() }, 300) }
onMounted(load)
</script>
<template>
  <div class="page-body">
    <div class="page-head"><div><div class="eyebrow">Grade Audit</div><h1>成绩审计</h1><p>每一次成绩更正、成绩单发布与解锁都被完整记录。让成绩变动有据可查，让教学评价真实可信。</p></div><div class="audit-seal"><AppIcon name="shield" :size="18" /><span><strong>全程留痕</strong><small>不可篡改的操作记录</small></span></div></div>
    <div class="toolbar"><div class="input-wrap"><AppIcon name="search" :size="17" /><input v-model="filters.keyword" class="input" placeholder="搜索课程 / 学生 / 操作人 / 原因" @input="search" /></div><select v-model="filters.action" class="select" aria-label="操作类型" @change="page = 1; load()"><option value="">全部操作类型</option><option value="PUBLISH">发布成绩单</option><option value="UNLOCK">解锁成绩单</option><option value="UPDATE">修改成绩</option><option value="GRADE_UPDATE">修改成绩</option><option value="WEIGHT">调整考核比例</option><option value="MAKEUP">补考登记</option><option value="RETAKE">重修登记</option></select><div class="toolbar-spacer"></div><span class="toolbar-count">共 <strong>{{ total }}</strong> 条审计记录</span></div>
    <div class="table-card"><div v-if="loading" class="loading-block"><span class="spinner"></span>正在读取审计记录…</div><EmptyState v-else-if="error" icon="warn" title="审计记录加载失败" :description="error"><button class="btn btn-secondary btn-sm" @click="load">重试</button></EmptyState><EmptyState v-else-if="!rows.length" icon="shield" title="暂无审计记录" description="没有符合当前筛选条件的成绩操作记录。" /><template v-else><div class="table-wrap"><table class="data-table"><thead><tr><th>操作时间</th><th>操作类型</th><th>课程 / 教学班</th><th>涉及学生</th><th>成绩变化</th><th>操作人</th><th>原因 / 说明</th></tr></thead><tbody><tr v-for="r in rows" :key="r.id"><td><div class="cell-title mono" style="font-weight:500">{{ formatDate(r.createdAt) }}</div><div class="cell-sub">审计编号 #{{ String(r.id).padStart(5, '0') }}</div></td><td><span class="audit-action" :class="info(r.action).tone"><AppIcon :name="info(r.action).icon" :size="14" />{{ info(r.action).label }}</span></td><td><div class="cell-title">{{ r.courseName || '—' }}</div><div class="cell-sub">{{ r.offeringName }}</div></td><td><template v-if="r.studentName"><div class="cell-title">{{ r.studentName }}</div><div class="cell-sub mono">{{ r.studentNo }}</div></template><span v-else class="muted">整班成绩单</span></td><td><template v-if="r.newScore != null"><span class="score-change"><span v-if="r.oldScore != null" class="old-score">{{ auditScore(r, r.oldScore) }}</span><AppIcon v-if="r.oldScore != null" name="arrowRight" :size="13" /><strong>{{ auditScore(r, r.newScore) }}</strong></span></template><span v-else class="muted">—</span></td><td>{{ r.operatorName || '系统' }}</td><td><span class="reason-text">{{ r.reason || '—' }}</span></td></tr></tbody></table></div><div class="table-footer"><PaginationBar :page="page" :size="size" :total="total" @change="p => { page = p; load() }" /></div></template></div>
    <div class="form-note"><AppIcon name="info" :size="17" /><span><strong>关于审计记录：</strong>成绩修改前后值、操作人、操作时间及原因由服务端自动写入，管理端仅提供查询，不提供任何删除或编辑入口。成绩单解锁后须由授课教师重新核对并发布。</span></div>
  </div>
</template>
<style scoped>
.audit-seal { display: flex; gap: 10px; align-items: center; padding: 10px 14px; border: 1px solid #d8f0e9; background: #f2fbf8; border-radius: 12px; color: #0d927c; }.audit-seal strong { display: block; font-size: 12px; line-height: 1.4; }.audit-seal small { display: block; font-size: 10px; color: #6e9e94; }.audit-action { display: inline-flex; align-items: center; gap: 5px; padding: 5px 8px; border-radius: 7px; background: #edf2ff; color: #375dd3; font-size: 11.5px; font-weight: 600; white-space: nowrap; }.audit-action.green { background: #e9f8f2; color: #0d8a64 }.audit-action.amber { background: #fff3df; color: #b87a1e }.score-change { display: inline-flex; align-items: center; gap: 5px; white-space: nowrap; color: #a0aabd; }.score-change strong { color: var(--ink); font-variant-numeric: tabular-nums; }.old-score { text-decoration: line-through; color: #8b97ac; }.reason-text { display: inline-block; max-width: 240px; font-size: 12px; color: var(--ink-soft); white-space: normal; }.form-note strong { color: #36538b; }
</style>

<style scoped>
.audit-action.teal { color: #0b8578; background: #e7f7f4; }
.audit-action.violet { color: #6a51c3; background: #f0edff; }
</style>
