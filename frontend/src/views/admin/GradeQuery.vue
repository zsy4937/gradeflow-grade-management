<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import ModalDialog from '../../components/ModalDialog.vue'
import PaginationBar from '../../components/PaginationBar.vue'
import { api } from '../../api/http'
import { formatDate, formatShortDate, scoreClass } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(true)
const error = ref('')
const summary = ref(null)
const semesters = ref([])
const detail = ref(null)
const filters = reactive({ keyword: '', semesterId: '', status: 'PUBLISHED', standing: '' })
const activeFilters = computed(() => [filters.keyword.trim(), filters.semesterId, filters.status !== 'PUBLISHED', filters.standing].filter(Boolean).length)

const standingMeta = {
  UNPUBLISHED: { label: '成绩待发布', tone: 'neutral', hint: '教学班仍为草稿，发布后纳入正式统计' },
  UNGRADED: { label: '未录入', tone: 'neutral', hint: '尚未录入初修成绩' },
  REGULAR_PASSED: { label: '初修通过', tone: 'success', hint: '以初修总评计入有效成绩' },
  MAKEUP_PENDING: { label: '待补考', tone: 'warning', hint: '初修未通过，尚未登记补考' },
  MAKEUP_PASSED: { label: '补考通过', tone: 'teal', hint: '以补考实际成绩计入有效成绩' },
  RETAKE_REQUIRED: { label: '待重修', tone: 'warning', hint: '补考未通过，尚未取得重修通过成绩' },
  RETAKE_PASSED: { label: '重修通过', tone: 'violet', hint: '以最近一次重修通过的实际成绩计入' },
}
function meta(standing) { return standingMeta[standing] || { label: standing || '—', tone: 'neutral', hint: '' } }
function score(value) {
  if (value === null || value === undefined || value === '') return '—'
  return Number(value).toFixed(2).replace(/\.?0+$/, '')
}
function gradePoint(value) {
  if (value === null || value === undefined || value === '') return '—'
  return Number(value).toFixed(2).replace(/\.?0+$/, '')
}
function attemptsSummary(row) {
  if (!row.attempts?.length) return row.totalScore == null ? '—' : '无'
  const makeup = row.attempts.filter(a => a.attemptType === 'MAKEUP')
  const retake = row.attempts.filter(a => a.attemptType === 'RETAKE')
  const parts = []
  if (makeup.length) parts.push(`补考 ${score(makeup[0].totalScore)}`)
  if (retake.length) parts.push(`重修 ${retake.length} 次`)
  return parts.join(' · ')
}
function attemptVerdict(a) { return Number(a.totalScore) >= 60 }
function attemptName(a) { return a.attemptType === 'MAKEUP' ? '补考' : `重修（第 ${a.attemptNo} 次）` }
async function load(silent = false) {
  if (!silent) loading.value = true
  error.value = ''
  try {
    const q = { page: page.value, size }
    if (filters.keyword.trim()) q.keyword = filters.keyword.trim()
    if (filters.semesterId) q.semesterId = filters.semesterId
    if (filters.status) q.status = filters.status
    if (filters.standing) q.standing = filters.standing
    const r = await api('/admin/grades', { params: q })
    rows.value = r.items
    total.value = r.total
    summary.value = r.summary
  } catch (e) { error.value = e.message } finally { loading.value = false }
}
let timer
function search() { clearTimeout(timer); timer = setTimeout(() => { page.value = 1; load() }, 320) }
function changeFilter(key, value) { filters[key] = value; page.value = 1; load() }
function resetFilters() { Object.assign(filters, { keyword: '', semesterId: '', status: 'PUBLISHED', standing: '' }); page.value = 1; load() }
function goPage(p) { page.value = p; load() }
async function refresh() {
  loading.value = true
  try {
    const [_, options] = await Promise.all([load(true), api('/admin/semesters').catch(() => [])])
    if (Array.isArray(options)) semesters.value = options
  } finally { loading.value = false }
}
onMounted(async () => {
  try { semesters.value = await api('/admin/semesters') } catch { semesters.value = [] }
  await load()
})
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div class="page-body grade-query">
    <div class="page-head">
      <div>
        <div class="eyebrow">Grade Overview</div>
        <h1>全校成绩查询</h1>
        <p>集中查看全校学生的初修成绩、补考与重修轨迹及当前有效成绩。本模块为只读视图，成绩变更仍由授课教师和审计流程完成。</p>
      </div>
      <div class="readonly-seal"><span><AppIcon name="shield" :size="19" /></span><div><strong>全校只读视图</strong><small>覆盖全部专业 · 班级 · 教学班</small></div></div>
    </div>

    <section v-if="summary" class="summary-grid" aria-label="成绩统计">
      <article class="summary-card blue">
        <div class="summary-top"><span class="summary-icon"><AppIcon name="book" :size="19" /></span><span>成绩记录</span></div>
        <div class="summary-value">{{ summary.total }}<small>条</small></div>
        <div class="summary-hint">已录入 {{ summary.gradedCount }} 条 · 已发布 {{ summary.publishedCount }} 条</div>
      </article>
      <article class="summary-card teal">
        <div class="summary-top"><span class="summary-icon"><AppIcon name="check" :size="19" /></span><span>有效通过</span></div>
        <div class="summary-value">{{ summary.passedCount }}<small>条</small></div>
        <div class="summary-hint">初修通过 {{ summary.regularPassedCount }} 条，含补救通过 {{ summary.remedialPassedCount }} 条</div>
      </article>
      <article class="summary-card violet">
        <div class="summary-top"><span class="summary-icon"><AppIcon name="award" :size="19" /></span><span>补救通过</span></div>
        <div class="summary-value">{{ summary.remedialPassedCount }}<small>条</small></div>
        <div class="summary-hint">补考通过 {{ summary.makeupPassedCount }} 条 · 重修通过 {{ summary.retakePassedCount }} 条</div>
      </article>
      <article class="summary-card amber">
        <div class="summary-top"><span class="summary-icon"><AppIcon name="clock" :size="19" /></span><span>待补救</span></div>
        <div class="summary-value">{{ summary.remedialOngoingCount }}<small>条</small></div>
        <div class="summary-hint">待补考 {{ summary.makeupPendingCount }} 条 · 待重修 {{ summary.retakeRequiredCount }} 条</div>
      </article>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <div class="input-wrap filter-search">
          <AppIcon name="search" :size="17" />
          <input v-model="filters.keyword" class="input" aria-label="搜索全校成绩" placeholder="搜索学生、学号、课程、教师、班级或专业" @input="search" />
        </div>
        <select class="select" aria-label="筛选学期" :value="filters.semesterId" @change="changeFilter('semesterId', $event.target.value)">
          <option value="">全部学期</option>
          <option v-for="s in semesters" :key="s.id" :value="String(s.id)">{{ s.name }}{{ s.current ? '（当前学期）' : '' }}</option>
        </select>
        <select class="select" aria-label="筛选结果状态" :value="filters.standing" @change="changeFilter('standing', $event.target.value)">
          <option value="">全部结果状态</option>
          <option v-for="(m, key) in standingMeta" :key="key" :value="key">{{ m.label }}</option>
        </select>
        <select class="select" aria-label="筛选发布状态" :value="filters.status" @change="changeFilter('status', $event.target.value)">
          <option value="PUBLISHED">仅已发布</option>
          <option value="">全部成绩单</option>
          <option value="DRAFT">仅录入中</option>
        </select>
        <button class="btn btn-secondary btn-sm reset-btn" type="button" :disabled="!activeFilters" @click="resetFilters"><AppIcon name="refresh" :size="15" />重置</button>
      </div>
      <div class="filter-summary">
        <span><AppIcon name="filter" :size="14" />当前筛选得到 <strong>{{ total }}</strong> 条记录</span>
        <span v-if="summary" class="scope-note">统计基于当前学期、发布状态和搜索词，不随“结果状态”单独变化</span>
      </div>
    </section>

    <section class="table-card">
      <div v-if="loading" class="loading-block"><span class="spinner"></span>正在汇总全校成绩记录…</div>
      <EmptyState v-else-if="error" icon="warn" title="成绩记录暂时无法加载" :description="error">
        <button class="btn btn-secondary btn-sm" @click="load()">重新加载</button>
      </EmptyState>
      <EmptyState v-else-if="!rows.length" icon="search" title="没有符合条件的成绩记录" description="可以调整关键词、学期或结果状态后重新查询。">
        <button class="btn btn-secondary btn-sm" @click="resetFilters">清空筛选</button>
      </EmptyState>
      <template v-else>
        <div class="table-wrap">
          <table class="data-table grade-table">
            <thead>
              <tr><th>学生</th><th>课程与教学班</th><th>初修成绩</th><th>补考 / 重修轨迹</th><th>当前有效成绩</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.enrollmentId">
                <td>
                  <div class="student-cell"><span class="avatar avatar-sm avatar-teal">{{ row.studentName?.slice(-1) }}</span><div><div class="cell-title">{{ row.studentName }}</div><div class="cell-sub mono">{{ row.studentNo }} · {{ row.className }}</div></div></div>
                  <div class="major-text">{{ row.majorName }}</div>
                </td>
                <td>
                  <div class="course-title"><span class="code-pill">{{ row.courseCode }}</span><strong>{{ row.courseName }}</strong></div>
                  <div class="cell-sub">{{ row.offeringName }}</div>
                  <div class="cell-sub">{{ row.semesterName }} · {{ score(row.credit) }} 学分</div>
                </td>
                <td>
                  <div class="initial-score" :class="scoreClass(row.totalScore)">{{ score(row.totalScore) }}<small v-if="row.totalScore != null">分</small></div>
                  <div class="cell-sub mono" v-if="row.totalScore != null">平时 {{ score(row.usualScore) }} · 期末 {{ score(row.examScore) }}</div>
                  <div class="cell-sub" v-else>尚未录入</div>
                </td>
                <td>
                  <div v-if="row.attempts?.length" class="attempt-summary has">{{ attemptsSummary(row) }}</div>
                  <div v-if="row.attempts?.length" class="attempt-inline">
                    <span v-for="a in row.attempts.slice(0, 3)" :key="a.id" :class="attemptVerdict(a) ? 'pass' : 'fail'">{{ a.attemptType === 'MAKEUP' ? '补考' : '重修' + a.attemptNo }} {{ score(a.totalScore) }}<AppIcon :name="attemptVerdict(a) ? 'check' : 'x'" :size="11" /></span>
                  </div>
                  <span v-else class="cell-sub">无需补救</span>
                </td>
                <td>
                  <template v-if="row.outcome.standing === 'UNPUBLISHED'">
                    <span class="standing-badge neutral">待发布</span>
                    <div class="cell-sub">草稿成绩不纳入正式统计</div>
                  </template>
                  <template v-else>
                    <div class="effective-line"><strong :class="scoreClass(row.outcome.effectiveScore)">{{ score(row.outcome.effectiveScore) }}</strong><span>分</span><small v-if="row.outcome.effectiveGradePoint != null">绩点 {{ gradePoint(row.outcome.effectiveGradePoint) }}</small></div>
                    <span class="standing-badge" :class="meta(row.outcome.standing).tone"><i></i>{{ row.outcome.standingLabel || meta(row.outcome.standing).label }}</span>
                  </template>
                </td>
                <td><button class="btn btn-secondary btn-sm detail-btn" type="button" @click="detail = row"><AppIcon name="eye" :size="15" />详情</button></td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="table-footer"><PaginationBar :page="page" :size="size" :total="total" @change="goPage" /></div>
      </template>
    </section>

    <div class="form-note"><AppIcon name="info" :size="17" /><span><strong>如何理解有效成绩：</strong>已发布教学班按统一规则计算，初修通过取初修总评；补考或重修通过后以实际通过成绩和绩点计入；通过前仍显示初修不及格且不计学分。原始初修成绩与全部尝试始终保留，管理端不提供改分、登记或删除入口。</span></div>

    <ModalDialog :model-value="!!detail" title="学生成绩详情" :subtitle="detail ? `${detail.studentName} · ${detail.studentNo} · ${detail.className}` : ''" width="780px" @update:model-value="v => { if (!v) detail = null }">
      <template v-if="detail">
        <div class="detail-course">
          <div><span class="code-pill">{{ detail.courseCode }}</span><strong>{{ detail.courseName }}</strong><span class="badge" :class="detail.offeringStatus === 'PUBLISHED' ? 'badge-published' : 'badge-draft'">{{ detail.offeringStatus === 'PUBLISHED' ? '成绩已发布' : '成绩录入中' }}</span></div>
          <p>{{ detail.offeringName }} · {{ detail.semesterName }} · {{ score(detail.credit) }} 学分</p>
        </div>
        <div class="score-pair">
          <div class="score-box initial">
            <span class="box-label">初修成绩</span>
            <div class="box-value">{{ score(detail.totalScore) }}<small v-if="detail.totalScore != null">分</small></div>
            <div class="weight-formula" v-if="detail.totalScore != null">平时 {{ score(detail.usualScore) }} × {{ score(detail.usualWeight) }}% ＋ 期末 {{ score(detail.examScore) }} × {{ score(detail.examWeight) }}%</div>
            <div class="weight-formula" v-else>尚未录入</div>
            <small>原始记录 {{ detail.totalScore != null ? `· 绩点 ${gradePoint(detail.gradePoint)} · ${detail.level}` : '' }}</small>
          </div>
          <div class="score-arrow"><AppIcon name="arrowRight" :size="20" /></div>
          <div class="score-box effective" :class="{ pending: detail.outcome.standing === 'UNPUBLISHED' || detail.outcome.standing === 'UNGRADED' }">
            <span class="box-label">当前有效成绩</span>
            <template v-if="detail.outcome.standing === 'UNPUBLISHED'"><div class="box-value">—</div><div class="weight-formula">教学班尚未发布，暂不计入正式结果</div></template>
            <template v-else-if="detail.outcome.standing === 'UNGRADED'"><div class="box-value">—</div><div class="weight-formula">尚未录入成绩</div></template>
            <template v-else><div class="box-value">{{ score(detail.outcome.effectiveScore) }}<small>分</small></div><div class="weight-formula">绩点 {{ gradePoint(detail.outcome.effectiveGradePoint) }} · 等级 {{ detail.outcome.effectiveLevel }}</div></template>
            <span class="standing-badge" :class="meta(detail.outcome.standing).tone"><i></i>{{ detail.outcome.standingLabel || meta(detail.outcome.standing).label }}</span>
            <small>{{ meta(detail.outcome.standing).hint }}</small>
          </div>
        </div>
        <div class="detail-section-title"><h4>补考与重修记录</h4><span>{{ detail.attempts?.length || 0 }} 次尝试</span></div>
        <div v-if="detail.attempts?.length" class="history-list">
          <div v-for="a in detail.attempts" :key="a.id" class="history-item" :class="attemptVerdict(a) ? 'pass' : 'fail'">
            <span class="history-dot"><AppIcon :name="attemptVerdict(a) ? 'check' : 'x'" :size="14" /></span>
            <div class="history-main"><strong>{{ attemptName(a) }}</strong><small>{{ formatDate(a.createdAt, true) }} · 登记人 {{ a.operatorName }}</small></div>
            <div class="history-score"><strong>{{ score(a.totalScore) }}<small>分</small></strong><span>{{ attemptVerdict(a) ? '通过' : '未通过' }}</span></div>
            <div class="history-weight"><template v-if="a.attemptType === 'MAKEUP'">考试占 100%<br />无平时成绩</template><template v-else>平时 {{ score(a.usualScore) }} × {{ score(a.usualWeight) }}%<br />期末 {{ score(a.examScore) }} × {{ score(a.examWeight) }}%</template></div>
          </div>
        </div>
        <div v-else class="no-history"><AppIcon name="info" :size="16" />该记录暂无补考或重修。</div>
        <p class="detail-foot">本页为只读视图，数据由后端统一核算，仅供教务核查；如需更正，须由授课教师按原流程修改或申请解锁并留存审计。</p>
      </template>
      <template #footer><button class="btn btn-secondary" type="button" @click="detail = null">关闭</button></template>
    </ModalDialog>
  </div>
</template>

<style scoped>
.readonly-seal { display: flex; align-items: center; gap: 10px; padding: 10px 15px; border: 1px solid #dce5ff; border-radius: 14px; background: #f7f9ff; flex-shrink: 0; }
.readonly-seal > span { display: inline-flex; width: 34px; height: 34px; align-items: center; justify-content: center; border-radius: 10px; color: #3156d9; background: #e8efff; }
.readonly-seal strong { display: block; color: #2f4ca9; font-size: 12.5px; line-height: 1.4; }
.readonly-seal small { display: block; color: #7a8bae; font-size: 10.5px; margin-top: 2px; white-space: nowrap; }
.summary-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
.summary-card { position: relative; overflow: hidden; isolation: isolate; padding: 19px 21px 17px; border-radius: 18px; background: #fff; border: 1px solid rgba(224,230,242,.92); box-shadow: var(--shadow-card); }
.summary-card::after { content: ""; position: absolute; z-index: -1; right: -35px; top: -45px; width: 118px; height: 118px; border-radius: 50%; opacity: .75; }
.summary-card.blue::after { background: radial-gradient(circle,#e6edff 0,transparent 70%); }
.summary-card.teal::after { background: radial-gradient(circle,#d8f5ef 0,transparent 70%); }
.summary-card.violet::after { background: radial-gradient(circle,#eeebff 0,transparent 70%); }
.summary-card.amber::after { background: radial-gradient(circle,#fff1d9 0,transparent 70%); }
.summary-top { display: flex; align-items: center; gap: 9px; color: var(--muted); font-size: 12.5px; font-weight: 600; }
.summary-icon { width: 35px; height: 35px; border-radius: 11px; display: inline-flex; align-items: center; justify-content: center; }
.blue .summary-icon { background: #eaf1ff; color: #3156d9; }.teal .summary-icon { background: #e5f8f2; color: #0b9680; }.violet .summary-icon { background: #f0edff; color: #7056ca; }.amber .summary-icon { background: #fff3de; color: #ce861e; }
.summary-value { margin-top: 12px; color: var(--ink); font-size: 31px; font-weight: 750; letter-spacing: -.03em; line-height: 1.2; font-variant-numeric: tabular-nums; }
.summary-value small { margin-left: 5px; font-size: 12px; font-weight: 500; letter-spacing: 0; color: var(--muted); }
.summary-hint { margin-top: 7px; font-size: 11.5px; color: #8290a7; line-height: 1.55; }
.filter-panel { padding: 15px 16px 13px; background: #fff; border: 1px solid var(--line); border-radius: 16px; box-shadow: var(--shadow-sm); }
.filter-row { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }
.filter-search { flex: 1 1 280px; max-width: 430px; min-width: 230px; }.filter-search .input { height: 40px; font-size: 13px; }
.filter-row .select { width: auto; min-width: 135px; height: 40px; font-size: 13px; }
.filter-row .reset-btn { height: 40px; padding: 0 14px; }
.filter-summary { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 6px 15px; padding: 10px 3px 0; font-size: 12px; color: var(--muted); }
.filter-summary > span { display: inline-flex; align-items: center; gap: 5px; }.filter-summary strong { color: var(--ink); }.scope-note { color: #94a0b4; font-size: 11.5px; }
.grade-table { min-width: 1040px; }.grade-table th { padding: 13px 15px; }.grade-table td { padding: 14px 15px; vertical-align: top; }
.student-cell { display: flex; align-items: center; gap: 9px; }.student-cell .avatar { flex-shrink: 0; font-size: 12px; }.student-cell .cell-sub { white-space: nowrap; }.major-text { margin: 7px 0 0 41px; color: #8794aa; font-size: 11.5px; }
.course-title { display: flex; align-items: center; gap: 7px; flex-wrap: wrap; }.course-title strong { font-size: 14px; line-height: 1.5; }.course-title .code-pill { padding: 2px 5px; font-size: 10.5px; }
.initial-score { font-size: 22px; line-height: 1.3; font-weight: 750; letter-spacing: -.02em; color: var(--ink); font-variant-numeric: tabular-nums; margin-bottom: 3px; }.initial-score small { margin-left: 2px; font-size: 10.5px; font-weight: 500; color: var(--muted); }.initial-score.excellent { color: #c48216; }.initial-score.good { color: #0b957c; }.initial-score.medium { color: #3156d9; }.initial-score.pass { color: #5e4fc2; }.initial-score.fail { color: #d44a58; }
.attempt-summary { margin-bottom: 5px; color: #8c98aa; font-size: 12.5px; }.attempt-summary.has { font-weight: 600; color: #4a5a77; }
.attempt-inline { display: flex; flex-wrap: wrap; gap: 5px; }.attempt-inline span { display: inline-flex; align-items: center; gap: 2px; border-radius: 6px; padding: 2px 6px; font-size: 10.5px; white-space: nowrap; font-weight: 600; font-variant-numeric: tabular-nums; }.attempt-inline .pass { color: #0b8b66; background: #e8f8f1; }.attempt-inline .fail { color: #c64554; background: #fff0f1; }
.effective-line { display: flex; align-items: baseline; gap: 4px; white-space: nowrap; }.effective-line strong { font-size: 23px; line-height: 1.25; font-weight: 750; color: var(--ink); letter-spacing: -.02em; }.effective-line span { color: var(--muted); font-size: 11px; }.effective-line small { margin-left: 5px; color: #7b89a1; font-size: 11px; }.effective-line strong.fail { color: #d44a58; }.effective-line strong.pass { color: #5e4fc2; }.effective-line strong.medium { color: #3156d9; }.effective-line strong.good { color: #0b957c; }.effective-line strong.excellent { color: #c48216; }
.standing-badge { display: inline-flex; align-items: center; gap: 5px; height: 23px; padding: 0 8px; border-radius: 7px; margin-top: 4px; white-space: nowrap; font-size: 11.5px; line-height: 1; font-weight: 600; }.standing-badge i { width: 5px; height: 5px; border-radius: 50%; background: currentColor; opacity: .8; }.standing-badge.neutral { color: #66748b; background: #eef1f6; }.standing-badge.success { color: #0b8b66; background: #e8f8f1; }.standing-badge.warning { color: #ad7318; background: #fff3df; }.standing-badge.teal { color: #087f83; background: #e5f7f7; }.standing-badge.violet { color: #674fc0; background: #f0edff; }
.detail-btn { height: 32px; padding: 0 10px; font-size: 12px; }
.detail-course { background: #f7f9fd; border: 1px solid #e8edf7; border-radius: 13px; padding: 13px 15px; }.detail-course > div { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }.detail-course strong { font-size: 16px; }.detail-course p { margin-top: 5px; color: var(--muted); font-size: 12px; }
.score-pair { display: grid; grid-template-columns: 1fr 30px 1fr; align-items: stretch; gap: 8px; margin-top: 15px; }.score-arrow { display: flex; align-items: center; justify-content: center; color: #9aa9c1; }.score-box { position: relative; display: flex; flex-direction: column; align-items: flex-start; border-radius: 15px; padding: 15px 17px; min-height: 143px; border: 1px solid #e4e9f4; background: #fbfcfe; }.score-box.effective { background: linear-gradient(145deg, #f3f7ff, #f8fbff); border-color: #d7e3ff; }.score-box.effective.pending { background: #f9fafc; border-color: #e5e9f0; }.box-label { color: #6f7f98; font-size: 12px; font-weight: 600; }.box-value { margin-top: 4px; font-size: 31px; font-weight: 750; line-height: 1.3; color: #202f50; letter-spacing: -.02em; }.box-value small { font-size: 11px; font-weight: 500; color: var(--muted); margin-left: 3px; }.weight-formula { color: #4f6282; font-size: 12px; line-height: 1.7; }.score-box > small { display: block; margin-top: 3px; font-size: 11px; color: #8795ab; line-height: 1.5; }.score-box .standing-badge { margin-top: 8px; }
.detail-section-title { display: flex; justify-content: space-between; align-items: center; margin-top: 19px; }.detail-section-title h4 { font-size: 14px; margin: 0; }.detail-section-title span { color: var(--muted); font-size: 11.5px; }
.history-list { margin-top: 9px; display: flex; flex-direction: column; gap: 7px; }.history-item { display: flex; align-items: center; gap: 9px; padding: 10px 11px; border-radius: 11px; border: 1px solid #f0dce0; background: #fffafb; }.history-item.pass { border-color: #d5f0e9; background: #f7fdfa; }.history-dot { width: 27px; height: 27px; border-radius: 8px; display: inline-flex; align-items: center; justify-content: center; color: #d19420; background: #fff2d7; flex-shrink: 0; }.history-item.fail .history-dot { color: #ce4856; background: #ffe8eb; }.history-item.pass .history-dot { color: #0c977b; background: #dff6ee; }.history-main { flex: 1; min-width: 0; }.history-main strong { display: block; color: #33435f; font-size: 12.5px; }.history-main small { display: block; color: #8794aa; font-size: 10.5px; margin-top: 2px; }.history-score { width: 76px; flex-shrink: 0; }.history-score strong { font-size: 16px; color: #33435f; }.history-score small { font-size: 10px; font-weight: 500; color: var(--muted); margin-left: 2px; }.history-score span { display: block; font-size: 10.5px; color: #bf6e27; }.history-item.pass .history-score span { color: #0b8c6c; }.history-weight { width: 147px; font-size: 10.5px; line-height: 1.65; color: #7f8ca3; }
.no-history { display: flex; gap: 7px; align-items: center; margin-top: 10px; padding: 12px; background: #f8fafc; color: var(--muted); border-radius: 11px; font-size: 12px; }.detail-foot { margin-top: 15px; padding-top: 12px; border-top: 1px dashed #e1e7f1; color: #8794ab; font-size: 11.5px; line-height: 1.75; }
@media (max-width: 1180px) { .summary-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } .filter-search { max-width: none; } }
@media (max-width: 720px) { .page-head { align-items: flex-start; flex-direction: column; } .readonly-seal { width: 100%; } .summary-grid { gap: 10px; } .summary-card { padding: 15px 14px; } .summary-value { font-size: 26px; }.summary-hint { font-size: 10.5px; }.filter-row .select { flex: 1 1 140px; min-width: 0; }.filter-search { flex-basis: 100%; min-width: 0; max-width: none; }.filter-summary { align-items: flex-start; flex-direction: column; }.scope-note { display: none !important; }.score-pair { grid-template-columns: 1fr; }.score-arrow { transform: rotate(90deg); height: 22px; }.history-item { flex-wrap: wrap; }.history-weight { width: 100%; padding-left: 36px; }.history-score { margin-left: auto; }.grade-query :deep(.modal-body) { padding-left: 17px; padding-right: 17px; } }
@media (max-width: 420px) { .summary-grid { grid-template-columns: 1fr; } }
</style>
