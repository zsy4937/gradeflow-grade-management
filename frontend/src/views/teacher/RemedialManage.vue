<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import ModalDialog from '../../components/ModalDialog.vue'
import { api } from '../../api/http'
import { toast } from '../../utils/toast'
import { scoreClass } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const offerings = ref([])
const selected = ref('')
const sheet = ref(null)
const loading = ref(true)
const refreshing = ref(false)
const error = ref('')
const search = ref('')
const filter = ref('')
const drafts = reactive({})
const review = ref(null)
const submitting = ref(false)

// 补考与重修成绩均应保留真实的两位小数，不能用“保留一位”的展示函数把 59.99 显示成 60.0。
const exact = (value) => {
  if (value === null || value === undefined || value === '') return '—'
  const number = Number(value)
  return Number.isFinite(number) ? String(number) : '—'
}
// 初修、重修及加权绩点采用一位小数；补考是直接录入的原始成绩，保留两位，不强行进位。
const weighted = (value) => {
  if (value === null || value === undefined || value === '') return '—'
  const number = Number(value)
  return Number.isFinite(number) ? number.toFixed(1) : '—'
}
const attemptScore = (attempt) => attempt.attemptType === 'MAKEUP' ? exact(attempt.totalScore) : weighted(attempt.totalScore)
const effectiveScore = (row) => row.outcome.standing === 'MAKEUP_PASSED' ? exact(row.outcome.effectiveScore) : weighted(row.outcome.effectiveScore)
const scoreTone = (value) => value === null || value === undefined ? 'neutral' : Number(value) >= 60 ? 'passed' : 'failed'
const current = computed(() => offerings.value.find(o => String(o.id) === selected.value) || sheet.value?.offering || null)
const published = computed(() => current.value?.status === 'PUBLISHED')
const isPublished = computed(() => sheet.value?.offering?.status === 'PUBLISHED')
const weights = computed(() => ({
  usual: Number(sheet.value?.offering?.usualWeight ?? 40),
  exam: Number(sheet.value?.offering?.examWeight ?? 60)
}))

const filters = computed(() => {
  const stats = sheet.value?.stats
  return [
    { key: '', label: '全部学生', count: stats?.total ?? 0 },
    { key: 'PENDING', label: '待处理', count: (stats?.makeupPending || 0) + (stats?.retakePending || 0) },
    { key: 'MAKEUP_PENDING', label: '待补考', count: stats?.makeupPending || 0 },
    { key: 'RETAKE_REQUIRED', label: '待重修', count: stats?.retakePending || 0 },
    { key: 'MAKEUP_PASSED', label: '补考通过', count: stats?.makeupPassed || 0 },
    { key: 'RETAKE_PASSED', label: '重修通过', count: stats?.retakePassed || 0 },
    { key: 'REGULAR_PASSED', label: '初修通过', count: stats?.regularPassed || 0 }
  ]
})
const rows = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  return (sheet.value?.rows || []).filter(row => {
    const standing = row.outcome?.standing
    const statusMatch = !filter.value || (filter.value === 'PENDING' ? ['MAKEUP_PENDING', 'RETAKE_REQUIRED'].includes(standing) : standing === filter.value)
    const g = row.grade || {}
    const textMatch = !keyword || `${g.studentName || ''}${g.studentNo || ''}${g.className || ''}`.toLowerCase().includes(keyword)
    return statusMatch && textMatch
  })
})

const rowsFor = (row) => String(row?.grade?.enrollmentId || '')
const statusTone = (standing) => ({
  REGULAR_PASSED: 'success', MAKEUP_PASSED: 'teal', RETAKE_PASSED: 'success',
  MAKEUP_PENDING: 'amber', RETAKE_REQUIRED: 'danger', UNGRADED: 'muted'
}[standing] || 'muted')
const needsAction = (row) => ['MAKEUP_PENDING', 'RETAKE_REQUIRED'].includes(row?.outcome?.standing)
const nextRetakeNo = (row) => Math.max(0, ...(row?.attempts || []).filter(a => a.attemptType === 'RETAKE').map(a => Number(a.attemptNo) || 0)) + 1
const sortedAttempts = (row) => [...(row?.attempts || [])].sort((a, b) => String(a.createdAt || '').localeCompare(String(b.createdAt || '')) || Number(a.id) - Number(b.id))
const attemptName = (attempt) => attempt.attemptType === 'MAKEUP' ? '补考' : `第 ${attempt.attemptNo} 次重修`

function initDrafts(data, preserve = false) {
  const previous = preserve ? { ...drafts } : {}
  Object.keys(drafts).forEach(key => delete drafts[key])
  for (const row of data?.rows || []) {
    if (!['MAKEUP_PENDING', 'RETAKE_REQUIRED'].includes(row.outcome?.standing)) continue
    const id = rowsFor(row)
    const old = previous[id]
    // 补考未通过后同一学生会立即进入重修表单；保留其他行草稿，同时为状态切换补齐新表单字段。
    drafts[id] = old
      ? { score: old.score ?? '', usual: old.usual ?? '', exam: old.exam ?? '' }
      : { score: '', usual: '', exam: '' }
  }
}
function draftCount() {
  return Object.values(drafts).filter(d => [d.score, d.usual, d.exam].some(value => String(value ?? '').trim() !== '')).length
}
async function loadOffering(id, preserve = false) {
  if (!id) { sheet.value = null; loading.value = false; return }
  const target = offerings.value.find(o => String(o.id) === String(id))
  if (target && target.status !== 'PUBLISHED') { sheet.value = null; error.value = ''; initDrafts(null); loading.value = false; return }
  loading.value = true
  error.value = ''
  try {
    const data = await api(`/teacher/offerings/${id}/remedial`)
    sheet.value = data
    initDrafts(data, preserve)
  } catch (e) {
    error.value = e.message
    sheet.value = null
  } finally {
    loading.value = false
  }
}
async function selectOffering(id) {
  if (String(id) === selected.value) return
  if (draftCount() > 0 && !window.confirm('当前有尚未提交的补考或重修草稿，切换教学班将清空这些输入。确认切换吗？')) return
  selected.value = String(id)
  filter.value = ''
  search.value = ''
  router.replace({ query: { offeringId: id } })
  await loadOffering(id)
}
async function refresh() {
  if (!selected.value || !published.value) return
  refreshing.value = true
  try {
    const data = await api(`/teacher/offerings/${selected.value}/remedial`)
    sheet.value = data
    initDrafts(data, true)
    toast.success('已刷新最新成绩与补救记录')
  } catch (e) { toast.error(e.message) } finally { refreshing.value = false }
}

function validScore(value) {
  const raw = String(value ?? '').trim()
  if (!/^\d{1,3}(\.\d{0,2})?$/.test(raw)) return false
  const number = Number(raw)
  return Number.isFinite(number) && number >= 0 && number <= 100
}
function scoreError(value, label) {
  if (String(value ?? '').trim() === '') return `请输入${label}`
  return validScore(value) ? '' : `${label}须为 0–100 之间的数字，最多保留两位小数`
}
function previewMakeup(value) {
  if (!validScore(value)) return null
  return Number(value)
}
function previewRetake(row) {
  const d = drafts[rowsFor(row)]
  if (!d || !validScore(d.usual) || !validScore(d.exam)) return null
  const { usual: usualWeight, exam: examWeight } = weights.value
  const weighted = Math.round(Number(d.usual) * 100) * Math.round(usualWeight * 100) + Math.round(Number(d.exam) * 100) * Math.round(examWeight * 100)
  return Math.floor((weighted * 10 + 500000) / 1000000) / 10
}
function openMakeup(row) {
  const d = drafts[rowsFor(row)]
  const message = scoreError(d?.score, '补考成绩')
  if (message) { toast.error(message); return }
  review.value = { mode: 'MAKEUP', row, preview: previewMakeup(d.score) }
}
function openRetake(row) {
  const d = drafts[rowsFor(row)]
  const usualError = scoreError(d?.usual, '重修平时成绩')
  if (usualError) { toast.error(usualError); return }
  const examError = scoreError(d?.exam, '重修考试成绩')
  if (examError) { toast.error(examError); return }
  review.value = { mode: 'RETAKE', row, preview: previewRetake(row), attemptNo: nextRetakeNo(row) }
}
function closeReview() { if (!submitting.value) review.value = null }
async function confirmSubmit() {
  const job = review.value
  if (!job || submitting.value) return
  submitting.value = true
  const row = job.row
  const id = rowsFor(row)
  const d = drafts[id]
  try {
    let saved
    if (job.mode === 'MAKEUP') {
      saved = await api(`/teacher/enrollments/${id}/makeup`, { method: 'POST', body: { score: Number(d.score) } })
    } else {
      saved = await api(`/teacher/enrollments/${id}/retake`, { method: 'POST', body: { usualScore: Number(d.usual), examScore: Number(d.exam) } })
    }
    // POST 返回刚保存的单次尝试；随后重新读取整张补救成绩单，保证统计、有效成绩和操作人均来自数据库。
    const data = await api(`/teacher/offerings/${selected.value}/remedial`)
    sheet.value = data
    initDrafts(data, true)
    // 提交成功后清空本次输入，但保留响应式键位，避免状态切换的同一次重渲染读取到 undefined。
    if (drafts[id]) drafts[id] = { score: '', usual: '', exam: '' }
    const resultScore = saved?.totalScore
    if (Number(resultScore) >= 60) {
      toast.success(`${row.grade.studentName} 的${job.mode === 'MAKEUP' ? '补考' : '重修'}已通过，有效成绩与绩点已更新`)
    } else {
      toast.info(`${row.grade.studentName} 的${job.mode === 'MAKEUP' ? '补考' : '重修'}仍未达到 60 分，已保留记录并继续待${job.mode === 'MAKEUP' ? '重修' : '重修'}`)
    }
    review.value = null
  } catch (e) {
    toast.error(e.message)
  } finally { submitting.value = false }
}

onMounted(async () => {
  try {
    offerings.value = await api('/teacher/offerings')
    const queryId = Number(route.query.offeringId)
    const target = offerings.value.find(o => o.id === queryId) || offerings.value.find(o => o.status === 'PUBLISHED') || offerings.value[0]
    if (target) selected.value = String(target.id)
    await loadOffering(selected.value)
  } catch (e) { error.value = e.message; loading.value = false }
})
watch(() => route.query.offeringId, async value => {
  if (value && String(value) !== selected.value) { selected.value = String(value); await loadOffering(value) }
})
</script>

<template>
  <div class="page-body remedial-page">
    <div class="page-head">
      <div><div class="eyebrow">Remedial Learning</div><h1>补考与重修</h1><p>面向已发布成绩单中初修未通过的学生：先补考、后重修。补考只计考试成绩；重修按本教学班权重重新核算，通过后以实际成绩计入绩点。</p></div>
      <div class="page-actions"><button class="btn btn-secondary btn-sm" :disabled="refreshing || loading || !published" @click="refresh"><span v-if="refreshing" class="spinner small"></span><AppIcon v-else name="refresh" :size="15" />{{ refreshing ? '刷新中…' : '刷新数据' }}</button></div>
    </div>

    <section class="remedial-rule">
      <div class="rule-intro"><span class="rule-mark"><AppIcon name="refresh" :size="21" /></span><div><strong>成绩补救路径</strong><small>状态由后端成绩规则自动判定，教师仅登记真实成绩</small></div></div>
      <div class="rule-steps">
        <div class="rule-step"><b>01</b><span><strong>初修总评</strong><small>平时 × 权重 + 期末 × 权重</small></span></div><AppIcon name="chevronRight" :size="16" />
        <div class="rule-step amber"><b>02</b><span><strong>补考 · 100%</strong><small>低于 60 分进入补考，不设平时分</small></span></div><AppIcon name="chevronRight" :size="16" />
        <div class="rule-step coral"><b>03</b><span><strong>重修 · 班级权重</strong><small>补考仍低于 60 分须重修，未通过可继续</small></span></div><AppIcon name="chevronRight" :size="16" />
        <div class="rule-step green"><b>≥ 60</b><span><strong>通过并计入学分</strong><small>按补考 / 重修实际成绩计算 GPA</small></span></div>
      </div>
    </section>

    <div v-if="loading && !sheet" class="card"><div class="loading-block"><span class="spinner"></span>正在加载补救培养名单…</div></div>
    <EmptyState v-else-if="error" icon="warn" title="补考重修数据加载失败" :description="error"><button class="btn btn-secondary btn-sm" @click="loadOffering(selected)">重试</button></EmptyState>
    <EmptyState v-else-if="!offerings.length" icon="book" title="暂无授课教学班" description="待教务管理员完成排课后，即可查看补考与重修名单。" />
    <template v-else>
      <div class="remedial-toolbar card">
        <div class="course-select"><span class="cs-ico"><AppIcon name="refresh" :size="19" /></span><div class="cs-main"><label>查看教学班</label><select :value="selected" aria-label="选择教学班" @change="selectOffering($event.target.value)"><option v-for="o in offerings" :key="o.id" :value="o.id">{{ o.courseName }} · {{ o.semesterName }} · {{ o.classNames }}（{{ o.status === 'PUBLISHED' ? '已发布' : '未发布' }}）</option></select></div></div>
        <div class="toolbar-facts" v-if="sheet"><span><small>课程</small><b>{{ sheet.offering.courseCode }}</b></span><span><small>学分</small><b>{{ exact(sheet.offering.credit) }}</b></span><span><small>初修核算</small><b>平时 {{ exact(sheet.offering.usualWeight) }}% / 期末 {{ exact(sheet.offering.examWeight) }}%</b></span></div>
        <span class="badge" :class="published ? 'badge-published' : 'badge-draft'">{{ published ? '初修成绩已发布' : '初修成绩未发布' }}</span>
      </div>

      <EmptyState v-if="!published" icon="lock" :title="current ? '成绩单尚未发布' : '暂无可查看的已发布教学班'" :description="current ? `《${current.courseName}》仍处于成绩录入阶段。初修成绩发布后，低于 60 分的学生才会进入补考重修流程。` : '请选择已发布成绩单的教学班，或等待教务完成成绩发布。'" />
      <template v-else-if="sheet">
        <section class="remedial-stats">
          <div class="card rstat"><span class="rstat-icon blue"><AppIcon name="users" :size="19" /></span><div><small>名单总人数</small><strong>{{ sheet.stats.total }}<em>人</em></strong><p>已发布成绩的初修名单</p></div></div>
          <div class="card rstat"><span class="rstat-icon green"><AppIcon name="shield" :size="19" /></span><div><small>初修通过</small><strong>{{ sheet.stats.regularPassed }}<em>人</em></strong><p>总评达到 60 分</p></div></div>
          <div class="card rstat"><span class="rstat-icon amber"><AppIcon name="clock" :size="19" /></span><div><small>待补考</small><strong>{{ sheet.stats.makeupPending }}<em>人</em></strong><p>可登记补考成绩</p></div></div>
          <div class="card rstat"><span class="rstat-icon teal"><AppIcon name="check" :size="19" /></span><div><small>补考通过</small><strong>{{ sheet.stats.makeupPassed }}<em>人</em></strong><p>以补考成绩计为通过</p></div></div>
          <div class="card rstat"><span class="rstat-icon coral"><AppIcon name="refresh" :size="19" /></span><div><small>待重修</small><strong>{{ sheet.stats.retakePending }}<em>人</em></strong><p>补考未通过或重修未通过</p></div></div>
          <div class="card rstat"><span class="rstat-icon violet"><AppIcon name="award" :size="19" /></span><div><small>重修通过</small><strong>{{ sheet.stats.retakePassed }}<em>人</em></strong><p>以重修实际成绩计入 GPA</p></div></div>
        </section>

        <div class="toolbar filter-bar">
          <div class="filter-pills" role="tablist" aria-label="按成绩状态筛选">
            <button v-for="item in filters" :key="item.key" type="button" role="tab" :aria-selected="filter === item.key" :class="{ active: filter === item.key }" @click="filter = item.key">{{ item.label }}<b>{{ item.count }}</b></button>
          </div>
          <div class="toolbar-spacer"></div>
          <div class="input-wrap"><AppIcon name="search" :size="16" /><input v-model="search" class="input" placeholder="搜索学生姓名 / 学号 / 班级" aria-label="搜索学生" /></div>
        </div>

        <section class="table-card">
          <div class="table-title"><div><h2>课程补救记录 <span class="code-pill">{{ sheet.offering.courseCode }}</span></h2><p>{{ sheet.offering.courseName }} · {{ sheet.offering.semesterName }} · {{ sheet.offering.teacherName }} · {{ sheet.offering.classNames }}</p></div><span class="table-count">当前显示 <strong>{{ rows.length }}</strong> 人</span></div>
          <div v-if="rows.length" class="table-wrap"><table class="data-table remedial-table">
            <thead><tr><th>学生</th><th>初修成绩</th><th>当前状态</th><th>有效成绩</th><th>补考 / 重修处理</th></tr></thead>
            <tbody>
              <tr v-for="row in rows" :key="rowsFor(row)" :class="{ 'action-row': needsAction(row), 'passed-row': ['MAKEUP_PASSED', 'RETAKE_PASSED'].includes(row.outcome.standing) }">
                <td><div class="person"><div class="avatar avatar-sm" :class="row.outcome.standing.includes('PENDING') || row.outcome.standing === 'RETAKE_REQUIRED' ? 'avatar-coral' : row.outcome.standing === 'MAKEUP_PASSED' ? 'avatar-teal' : 'avatar-blue'">{{ row.grade.studentName?.slice(-2) }}</div><div class="person-main"><div class="person-name">{{ row.grade.studentName }}</div><div class="person-sub mono">{{ row.grade.studentNo }} · {{ row.grade.className }}</div></div></div></td>
                <td><div class="initial-score"><span>平时 <b>{{ exact(row.grade.usualScore) }}</b></span><i>× {{ exact(weights.usual) }}%</i><span>期末 <b>{{ exact(row.grade.examScore) }}</b></span><i>× {{ exact(weights.exam) }}%</i></div><div class="initial-total"><span>初修总评</span><strong :class="scoreTone(row.grade.totalScore)">{{ weighted(row.grade.totalScore) }}</strong><small>原始记录保留</small></div></td>
                <td><span class="standing" :class="'standing-' + statusTone(row.outcome.standing)"><i></i>{{ row.outcome.standingLabel }}</span><small v-if="row.outcome.standing === 'REGULAR_PASSED'" class="under-hint">无需补考</small><small v-else-if="row.outcome.standing === 'MAKEUP_PENDING'" class="under-hint">等待补考登记</small><small v-else-if="row.outcome.standing === 'RETAKE_REQUIRED'" class="under-hint">等待重修登记</small><small v-else class="under-hint">已取得学分效力</small></td>
                <td><template v-if="row.outcome.effectiveScore !== null && row.outcome.effectiveScore !== undefined"><div class="effective-score" :class="scoreTone(row.outcome.effectiveScore)">{{ effectiveScore(row) }}<small>分</small></div><div class="effective-meta"><span>绩点 {{ exact(row.outcome.effectiveGradePoint) }}</span><span class="badge no-dot" :class="'badge-' + scoreClass(row.outcome.effectiveScore)">{{ row.outcome.effectiveLevel }}</span></div><small class="under-hint">{{ row.outcome.standing === 'MAKEUP_PASSED' || row.outcome.standing === 'RETAKE_PASSED' ? '替代成绩已生效' : '当前生效成绩' }}</small></template><span v-else class="muted">—</span></td>
                <td class="handling-cell">
                  <div v-if="row.attempts?.length" class="attempt-trail"><div v-for="a in sortedAttempts(row)" :key="a.id" class="attempt-item" :class="scoreTone(a.totalScore)"><span class="attempt-dot"></span><div><strong>{{ attemptName(a) }} · {{ attemptScore(a) }} 分 <em>{{ Number(a.totalScore) >= 60 ? '通过' : '未通过' }}</em></strong><small>{{ a.attemptType === 'MAKEUP' ? '考试成绩 × 100%，无平时分' : `平时 ${exact(a.usualScore)} × ${exact(a.usualWeight)}% + 考试 ${exact(a.examScore)} × ${exact(a.examWeight)}%` }} · {{ a.createdAt ? String(a.createdAt).slice(0, 10) : '—' }} · {{ a.operatorName || '教师' }}</small></div></div></div>
                  <form v-if="row.outcome.standing === 'MAKEUP_PENDING'" class="entry-form makeup-form" @submit.prevent="openMakeup(row)">
                    <div class="entry-heading"><strong>登记补考成绩</strong><small>补考无平时分，考试成绩占 100%</small></div>
                    <div class="entry-controls"><label class="score-box"><span>补考成绩</span><input v-model="drafts[rowsFor(row)].score" type="number" inputmode="decimal" min="0" max="100" step="0.01" placeholder="0–100" :aria-label="`${row.grade.studentName}的补考成绩`" :disabled="submitting" /><b>分</b></label><button class="btn btn-primary btn-sm" type="submit" :disabled="submitting || !validScore(drafts[rowsFor(row)]?.score)"><AppIcon name="upload" :size="14" />提交补考</button></div>
                    <p v-if="validScore(drafts[rowsFor(row)].score)" class="preview-line" :class="scoreTone(drafts[rowsFor(row)].score)">预计补考总评 <strong>{{ exact(previewMakeup(drafts[rowsFor(row)].score)) }}</strong> 分 · {{ Number(drafts[rowsFor(row)].score) >= 60 ? '通过，可计入学分与 GPA' : '低于 60 分，须重修' }}</p><p v-else-if="String(drafts[rowsFor(row)].score ?? '').trim()" class="preview-line failed">请输入 0–100，最多两位小数</p>
                  </form>
                  <form v-else-if="row.outcome.standing === 'RETAKE_REQUIRED'" class="entry-form retake-form" @submit.prevent="openRetake(row)">
                    <div class="entry-heading"><strong>登记第 {{ nextRetakeNo(row) }} 次重修成绩</strong><small>重修重新核算平时与考试，按本班比例 平时 {{ exact(weights.usual) }}% / 考试 {{ exact(weights.exam) }}%</small></div>
                    <div class="entry-controls"><label class="score-box"><span>重修平时 ({{ exact(weights.usual) }}%)</span><input v-model="drafts[rowsFor(row)].usual" type="number" inputmode="decimal" min="0" max="100" step="0.01" placeholder="0–100" :aria-label="`${row.grade.studentName}的重修平时成绩`" :disabled="submitting" /><b>分</b></label><label class="score-box"><span>重修考试 ({{ exact(weights.exam) }}%)</span><input v-model="drafts[rowsFor(row)].exam" type="number" inputmode="decimal" min="0" max="100" step="0.01" placeholder="0–100" :aria-label="`${row.grade.studentName}的重修考试成绩`" :disabled="submitting" /><b>分</b></label><button class="btn btn-primary btn-sm" type="submit" :disabled="submitting || previewRetake(row) === null"><AppIcon name="refresh" :size="14" />提交重修</button></div>
                    <p v-if="previewRetake(row) !== null" class="preview-line" :class="scoreTone(previewRetake(row))">预计第 {{ nextRetakeNo(row) }} 次重修总评 <strong>{{ previewRetake(row).toFixed(1) }}</strong> 分 · {{ previewRetake(row) >= 60 ? '通过，以实际成绩计入学分与 GPA' : '未达到 60 分，可继续参加下一次重修' }}</p><p v-else-if="String(drafts[rowsFor(row)]?.usual ?? '').trim() || String(drafts[rowsFor(row)]?.exam ?? '').trim()" class="preview-line failed">两项均须为 0–100，最多两位小数</p>
                  </form>
                  <div v-else class="no-action"><AppIcon :name="row.outcome.standing === 'REGULAR_PASSED' ? 'shield' : 'check'" :size="16" /><span>{{ row.outcome.standing === 'REGULAR_PASSED' ? '初修已达到 60 分，无需参加补考或重修。' : `${row.outcome.standingLabel}，以本次实际成绩 ${effectiveScore(row)} 分计入学分与 GPA。` }}</span></div>
                </td>
              </tr>
            </tbody>
          </table></div>
          <EmptyState v-else compact icon="search" title="没有符合条件的学生" description="可以调整成绩状态筛选或清空搜索关键词。" />
        </section>
        <div class="form-note"><AppIcon name="info" :size="17" /><span><strong>规则说明：</strong>初修总评低于 60 分自动进入待补考；补考不设平时分，仅以考试成绩的 100% 记分，低于 60 分须重修。重修成绩按该教学班当前平时、期末权重核算，未通过可继续参加下一次重修，直至达到 60 分。通过前有效成绩仍为初修成绩；补考或重修通过后，以通过的实际成绩计算绩点、学分与 GPA，历次原始记录和审计日志完整保留。</span></div>
      </template>
    </template>

    <ModalDialog :model-value="!!review" :title="review?.mode === 'MAKEUP' ? '确认登记补考成绩' : `确认登记第 ${review?.attemptNo || ''} 次重修成绩`" :subtitle="review ? `${review.row.grade.studentName} · ${review.row.grade.studentNo} · 初修总评 ${weighted(review.row.grade.totalScore)} 分` : ''" width="540px" :closeable="!submitting" @update:model-value="closeReview">
      <template v-if="review">
        <div class="review-grid"><div><small>学生</small><strong>{{ review.row.grade.studentName }}</strong></div><div><small>初修总评</small><strong>{{ weighted(review.row.grade.totalScore) }}</strong></div><div v-if="review.mode === 'MAKEUP'"><small>补考成绩（占 100%）</small><strong>{{ exact(drafts[rowsFor(review.row)]?.score) }} 分</strong></div><template v-else><div><small>重修平时 × {{ exact(weights.usual) }}%</small><strong>{{ exact(drafts[rowsFor(review.row)]?.usual) }} 分</strong></div><div><small>重修考试 × {{ exact(weights.exam) }}%</small><strong>{{ exact(drafts[rowsFor(review.row)]?.exam) }} 分</strong></div></template></div>
        <div class="review-result" :class="scoreTone(review.preview)"><span>{{ review.mode === 'MAKEUP' ? '补考总评' : '重修总评' }}</span><strong>{{ review.mode === 'RETAKE' ? Number(review.preview).toFixed(1) : exact(review.preview) }}<small>分</small></strong><b>{{ Number(review.preview) >= 60 ? '达到 60 分 · 通过' : '低于 60 分 · 未通过' }}</b></div>
        <p class="review-note"><AppIcon name="info" :size="15" /><span>{{ review.mode === 'MAKEUP' ? '补考不设平时分，成绩只取本次考试成绩。达到 60 分记“补考通过”，低于 60 分进入待重修。' : `重修按教学班当前比例核算。达到 60 分记“重修通过”，以本次实际成绩计入学分与 GPA；未达到 60 分则继续保留待重修状态，可参加下一次重修。` }}成绩提交后立即生效并写入审计，不能直接修改。</span></p>
      </template>
      <template #footer><button class="btn btn-secondary" type="button" :disabled="submitting" @click="closeReview">再核对一下</button><button class="btn btn-primary" type="button" :disabled="submitting" @click="confirmSubmit"><span v-if="submitting" class="spinner small light"></span><AppIcon v-else name="check" :size="16" />{{ submitting ? '正在核算…' : '确认提交并核算' }}</button></template>
    </ModalDialog>
  </div>
</template>

<style scoped>
.remedial-page { position: relative; }
.remedial-rule { display: flex; align-items: center; gap: 22px; padding: 18px 22px; border-radius: 18px; color: #dbe7ff; background: radial-gradient(circle at 86% 10%, rgba(72,211,189,.23), transparent 31%), linear-gradient(112deg, #14295a, #16254c 62%, #102449); box-shadow: 0 13px 30px rgba(17,35,75,.13); overflow: hidden; }
.rule-intro { display: flex; align-items: center; gap: 11px; min-width: 185px; padding-right: 21px; border-right: 1px solid rgba(180,204,255,.17); }.rule-mark { width: 39px; height: 39px; display: grid; place-items: center; border-radius: 11px; color: #87e2d4; background: rgba(89,204,193,.15); }.rule-intro strong { display: block; color: #fff; font-size: 14px; }.rule-intro small { display: block; margin-top: 2px; color: #8fa9d1; font-size: 10px; white-space: nowrap; }
.rule-steps { display: flex; align-items: center; gap: 9px; flex: 1; min-width: 0; color: #6985b4; }.rule-step { display: flex; align-items: center; gap: 8px; min-width: 0; }.rule-step b { display: grid; place-items: center; min-width: 31px; height: 27px; border-radius: 8px; font-size: 10px; color: #96d6ff; background: rgba(112,163,255,.14); }.rule-step span { white-space: nowrap; }.rule-step strong { display: block; color: #ecf4ff; font-size: 11.5px; font-weight: 600; }.rule-step small { display: block; margin-top: 1px; color: #8fa9d1; font-size: 9.5px; }.rule-step.amber b { color: #ffd28e; background: rgba(232,158,54,.15); }.rule-step.coral b { color: #ffaca4; background: rgba(233,112,100,.15); }.rule-step.green b { color: #94efd9; background: rgba(40,186,159,.16); }
.remedial-toolbar { display: flex; align-items: center; gap: 22px; padding: 13px 19px; }.course-select { display: flex; align-items: center; gap: 11px; flex: 1; min-width: 280px; }.cs-ico { width: 38px; height: 38px; display: grid; place-items: center; border-radius: 11px; background: #eaf8f4; color: #0a9681; flex-shrink: 0; }.cs-main { flex: 1; min-width: 0; }.cs-main label { display: block; margin-bottom: 1px; color: var(--muted); font-size: 10px; }.cs-main select { width: 100%; padding: 0 22px 0 0; border: 0; outline: none; color: var(--ink); background-color: transparent; font-size: 13.5px; font-weight: 600; appearance: none; cursor: pointer; background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='%2371809a' stroke-width='2' stroke-linecap='round'%3E%3Cpath d='m6 9 6 6 6-6'/%3E%3C/svg%3E"); background-repeat: no-repeat; background-position: right center; }.toolbar-facts { display: flex; gap: 21px; padding: 0 22px; border-left: 1px solid var(--line); white-space: nowrap; }.toolbar-facts span { display: flex; flex-direction: column; gap: 1px; }.toolbar-facts small { color: var(--muted); font-size: 9.5px; }.toolbar-facts b { color: var(--ink-soft); font-size: 11.5px; font-weight: 600; }
.remedial-stats { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 13px; }.rstat { display: flex; align-items: flex-start; gap: 10px; padding: 15px 13px; }.rstat-icon { width: 34px; height: 34px; display: grid; place-items: center; flex-shrink: 0; border-radius: 10px; }.rstat-icon.blue { color: #3b61d9; background: #edf2ff; }.rstat-icon.green { color: #0a987b; background: #e8f8f2; }.rstat-icon.amber { color: #bd7b18; background: #fff3df; }.rstat-icon.teal { color: #188c9c; background: #e7f6f8; }.rstat-icon.coral { color: #d45a60; background: #fff0ef; }.rstat-icon.violet { color: #7155cd; background: #f0ecff; }.rstat small { display: block; color: var(--muted); font-size: 11px; white-space: nowrap; }.rstat strong { display: block; margin-top: 2px; color: var(--ink); font-size: 25px; font-weight: 750; line-height: 1.2; letter-spacing: -.02em; font-variant-numeric: tabular-nums; }.rstat strong em { margin-left: 3px; color: var(--muted); font-size: 10px; font-weight: 500; font-style: normal; }.rstat p { margin-top: 3px; color: #8b99af; font-size: 9.5px; white-space: nowrap; }
.filter-bar { gap: 12px; }.filter-bar .input-wrap { width: 235px; flex: 0 1 235px; }.filter-pills { display: flex; flex-wrap: wrap; align-items: center; gap: 5px; }.filter-pills button { display: inline-flex; align-items: center; gap: 5px; height: 32px; padding: 0 10px; border: 0; border-radius: 9px; color: #76859c; background: transparent; font-size: 12px; font-weight: 600; white-space: nowrap; transition: all .16s; }.filter-pills button:hover { color: var(--primary); background: #f4f6fc; }.filter-pills button.active { color: #264abf; background: #edf2ff; box-shadow: inset 0 0 0 1px #d8e1ff; }.filter-pills button b { display: inline-grid; place-items: center; min-width: 17px; height: 17px; padding: 0 3px; border-radius: 5px; background: rgba(113,128,154,.1); font-size: 10px; font-weight: 700; font-variant-numeric: tabular-nums; }.filter-pills button.active b { color: #fff; background: #5578ea; }
.table-card { overflow: hidden; border: 1px solid rgba(226,231,241,.9); border-radius: 18px; background: #fff; box-shadow: var(--shadow-card); }.table-title { display: flex; justify-content: space-between; align-items: flex-end; gap: 14px; padding: 20px 23px 16px; border-bottom: 1px solid var(--line); }.table-title h2 { color: var(--ink); font-size: 17px; font-weight: 700; }.table-title p { margin-top: 4px; color: var(--muted); font-size: 11.5px; }.table-count { color: var(--muted); font-size: 11.5px; white-space: nowrap; }.table-count strong { color: var(--ink); font-size: 14px; }.code-pill { display: inline-block; margin-left: 4px; padding: 1px 6px; border-radius: 6px; color: #65758e; background: #f0f3f8; font-size: 10px; font-weight: 600; vertical-align: 2px; }
.remedial-table { min-width: 1120px; }.remedial-table th { padding: 10px 13px; color: #8a97ab; background: #fafbfe; font-size: 10.5px; letter-spacing: .02em; text-align: left; white-space: nowrap; }.remedial-table td { padding: 15px 13px; border-top: 1px solid #eef1f6; vertical-align: middle; }.remedial-table td:first-child, .remedial-table th:first-child { padding-left: 23px; width: 188px; }.remedial-table td:last-child, .remedial-table th:last-child { padding-right: 23px; min-width: 365px; } .remedial-table tbody tr:first-child td { border-top: 0; }.remedial-table tr.action-row { background: #fffcf6; }.remedial-table tr.passed-row { background: #fcfefd; }.initial-score { display: flex; flex-wrap: wrap; align-items: center; gap: 3px 4px; color: var(--muted); font-size: 10.5px; white-space: nowrap; }.initial-score span { color: #66758d; }.initial-score span b { color: #33425e; font-weight: 650; font-variant-numeric: tabular-nums; }.initial-score i { margin-right: 3px; color: #a0aabc; font-size: 9px; font-style: normal; }.initial-total { display: flex; align-items: baseline; gap: 5px; margin-top: 4px; white-space: nowrap; }.initial-total span { color: var(--muted); font-size: 10px; }.initial-total strong { font-size: 19px; font-weight: 750; font-variant-numeric: tabular-nums; }.initial-total small { color: #9aa5b7; font-size: 9px; }.passed { color: #0c977a !important; }.failed { color: #d15a60 !important; }.neutral { color: #7f8ca1 !important; }
.standing { display: inline-flex; align-items: center; gap: 5px; height: 24px; padding: 0 8px; border-radius: 7px; font-size: 11.5px; font-weight: 650; white-space: nowrap; }.standing i { width: 5px; height: 5px; border-radius: 50%; background: currentColor; }.standing-success { color: #0b8a66; background: #e9f8f2; }.standing-teal { color: #0d8793; background: #e8f7f9; }.standing-amber { color: #b47418; background: #fff3df; }.standing-danger { color: #c14955; background: #fff0f1; }.standing-muted { color: #66748b; background: #eef1f6; }.under-hint { display: block; margin-top: 5px; color: #8b99ad; font-size: 10px; line-height: 1.4; }.effective-score { color: #15213b; font-size: 25px; font-weight: 750; line-height: 1.2; font-variant-numeric: tabular-nums; }.effective-score small { margin-left: 2px; color: #8a97ad; font-size: 9px; font-weight: 500; }.effective-meta { display: flex; align-items: center; gap: 4px; margin-top: 4px; color: #63738d; font-size: 10.5px; white-space: nowrap; }.effective-meta .badge { height: 19px; padding: 0 5px; font-size: 9.5px; }
.handling-cell { min-width: 365px; }.attempt-trail { display: flex; flex-direction: column; gap: 7px; margin-bottom: 9px; }.attempt-item { display: flex; align-items: flex-start; gap: 6px; }.attempt-dot { width: 6px; height: 6px; margin-top: 5px; border-radius: 50%; background: currentColor; flex-shrink: 0; }.attempt-item strong { display: block; color: #43526d; font-size: 11px; font-weight: 600; line-height: 1.45; }.attempt-item.passed strong { color: #157e6c; }.attempt-item.failed strong { color: #b4515a; }.attempt-item em { margin-left: 3px; padding: 1px 4px; border-radius: 4px; background: rgba(127,143,166,.1); font-size: 9px; font-style: normal; font-weight: 600; }.attempt-item.passed em { color: #087f6b; background: #e5f7f1; }.attempt-item.failed em { color: #c14d58; background: #fff0f1; }.attempt-item small { display: block; margin-top: 1px; color: #8a97ac; font-size: 9.5px; line-height: 1.5; }
.entry-form { display: flex; flex-direction: column; gap: 7px; }.entry-heading strong { display: block; color: #465b85; font-size: 11.5px; font-weight: 650; }.entry-heading small { display: block; margin-top: 1px; color: #8896ac; font-size: 9.5px; line-height: 1.5; }.entry-controls { display: flex; flex-wrap: wrap; align-items: flex-end; gap: 7px; }.score-box { position: relative; display: flex; flex-direction: column; gap: 3px; color: #7988a0; font-size: 9px; white-space: nowrap; }.score-box input { width: 106px; height: 34px; padding: 0 23px 0 9px; border: 1px solid #d9e0ee; border-radius: 8px; color: #263a64; background: #fff; font-size: 13px; font-weight: 650; font-variant-numeric: tabular-nums; transition: all .16s; appearance: textfield; }.score-box input::-webkit-inner-spin-button, .score-box input::-webkit-outer-spin-button { -webkit-appearance: none; margin: 0; }.score-box input::placeholder { color: #a8b3c3; font-size: 10px; font-weight: 400; }.score-box input:focus { outline: none; border-color: #6a86eb; box-shadow: 0 0 0 3px rgba(49,86,217,.1); }.score-box b { position: absolute; right: 8px; bottom: 8px; color: #8f9bb0; font-size: 10px; font-weight: 500; }.entry-controls .btn { height: 34px; padding: 0 11px; }.retake-form .score-box input { width: 87px; }.preview-line { margin: 0; color: #167f71; font-size: 10px; line-height: 1.5; }.preview-line strong { font-variant-numeric: tabular-nums; }.preview-line.failed { color: #be4d59; }.no-action { display: flex; align-items: flex-start; gap: 6px; color: #8593a8; font-size: 10.5px; line-height: 1.7; }.no-action .app-icon { margin-top: 2px; color: #0c987d; }
.review-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }.review-grid > div { padding: 11px 13px; border: 1px solid #e7ebf3; border-radius: 11px; background: #fafbfe; }.review-grid small { display: block; color: var(--muted); font-size: 10px; }.review-grid strong { display: block; margin-top: 3px; color: var(--ink); font-size: 15px; font-weight: 650; }.review-result { display: flex; align-items: center; gap: 11px; margin-top: 13px; padding: 14px 16px; border-radius: 13px; color: #157d6c; background: #edf9f5; }.review-result.failed { color: #bd4a57; background: #fff3f3; }.review-result span { font-size: 12px; }.review-result strong { margin-left: auto; font-size: 30px; font-weight: 750; line-height: 1.2; font-variant-numeric: tabular-nums; }.review-result strong small { margin-left: 3px; font-size: 11px; font-weight: 500; }.review-result b { padding: 4px 8px; border-radius: 6px; background: rgba(255,255,255,.65); font-size: 10.5px; font-weight: 650; white-space: nowrap; }.review-note { display: flex; align-items: flex-start; gap: 7px; margin: 13px 0 0; color: #73829a; font-size: 11.5px; line-height: 1.75; }.review-note .app-icon { margin-top: 3px; color: #5071d8; }
@media (max-width: 1420px) { .remedial-rule { flex-wrap: wrap; gap: 13px; }.rule-intro { border-right: 0; padding-right: 0; }.rule-steps { flex-basis: 100%; justify-content: space-between; }.remedial-stats { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
@media (max-width: 1100px) { .toolbar-facts { display: none; }.rule-steps { flex-wrap: wrap; }.rule-steps > .app-icon { display: none; }.rule-step { flex: 1 1 40%; } }
@media (max-width: 760px) { .remedial-rule { padding: 16px; }.rule-steps { flex-direction: column; align-items: stretch; }.rule-step { flex: none; }.remedial-stats { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }.rstat { padding: 13px 11px; gap: 8px; }.filter-bar .input-wrap { width: 100%; flex-basis: 100%; }.filter-pills { gap: 3px; }.filter-pills button { padding: 0 8px; font-size: 11px; }.table-title { align-items: flex-start; flex-direction: column; padding: 17px 16px 13px; }.remedial-page .page-actions { display: none; }.remedial-toolbar { gap: 10px; }.course-select { min-width: 0; }.review-grid { grid-template-columns: 1fr; }.review-result { flex-wrap: wrap; } }
</style>
