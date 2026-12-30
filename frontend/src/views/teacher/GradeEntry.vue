<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { api } from '../../api/http'
import { toast } from '../../utils/toast'
import { formatScore, scoreClass } from '../../utils/format'

const route = useRoute(), router = useRouter()
const offerings = ref([]), selected = ref(''), sheet = ref(null), loading = ref(true), saving = ref(false), publishing = ref(false), error = ref(''), search = ref(''), onlyMissing = ref(false), drafts = reactive({}), editing = ref('')
const weightDraft = reactive({ usual: '', exam: '' }), weightSaving = ref(false)
const pub = computed(() => sheet.value?.offering?.status === 'PUBLISHED')
const rows = computed(() => { const k = search.value.trim().toLowerCase(); return (sheet.value?.rows || []).filter(r => (!onlyMissing.value || r.usualScore == null && r.examScore == null) && (!k || `${r.studentName}${r.studentNo}${r.className}`.toLowerCase().includes(k))) })
const dirtyCount = computed(() => (sheet.value?.rows || []).filter(r => isDirty(r)).length)

const normalizeScore = v => { const s = String(v ?? '').trim(); return s !== '' && Number.isFinite(Number(s)) ? String(Number(s)) : s }
const sameScore = (a, b) => normalizeScore(a) === normalizeScore(b)
function isDirty(r) { const d = drafts[r.enrollmentId]; return !!d && (!sameScore(d.usualScore, r.usualScore) || !sameScore(d.examScore, r.examScore)) }
function initDrafts(data, preserve = false) {
  const previous = preserve ? { ...drafts } : {}
  Object.keys(drafts).forEach(k => delete drafts[k])
  for (const r of data.rows || []) {
    const old = previous[r.enrollmentId]
    const keep = old && (!sameScore(old.usualScore, r.usualScore) || !sameScore(old.examScore, r.examScore))
    drafts[r.enrollmentId] = keep ? { ...old } : {
      usualScore: r.usualScore == null ? '' : String(r.usualScore),
      examScore: r.examScore == null ? '' : String(r.examScore)
    }
  }
}

// 百分比允许输入 0–100、最多两位小数；以“百分之一个百分点”的整数运算判断合计，避免 0.1+0.2 的浮点误差。
function weightNumber(v) {
  const raw = String(v ?? '').trim()
  if (!/^\d{1,3}(\.\d{0,2})?$/.test(raw)) return null
  const n = Number(raw)
  return Number.isFinite(n) && n >= 0 && n <= 100 ? n : null
}
function readSavedWeight(data, key, fallback) { const n = Number(data?.offering?.[key]); return Number.isFinite(n) ? n : fallback }
function initWeight(data) { weightDraft.usual = String(readSavedWeight(data, 'usualWeight', 40)); weightDraft.exam = String(readSavedWeight(data, 'examWeight', 60)) }
const parsedWeights = computed(() => {
  const u = weightNumber(weightDraft.usual), e = weightNumber(weightDraft.exam)
  return { u, e, uc: u == null ? null : Math.round(u * 100), ec: e == null ? null : Math.round(e * 100) }
})
const weightError = computed(() => {
  if (pub.value) return ''
  const rawU = String(weightDraft.usual ?? '').trim(), rawE = String(weightDraft.exam ?? '').trim()
  if (!rawU || !rawE) return '请填写平时成绩比例与期末成绩比例。'
  const { u, e, uc, ec } = parsedWeights.value
  if (u === null || e === null) return '比例须为 0–100 之间的数字，最多保留两位小数。'
  const sum = uc + ec
  if (sum !== 10000) return `平时与期末比例之和必须为 100%，当前为 ${(sum / 100).toFixed(2).replace(/\.?0+$/, '')}%。`
  return ''
})
const weightValid = computed(() => !weightError.value)
const weightDirty = computed(() => {
  if (pub.value) return false
  const { uc, ec } = parsedWeights.value
  if (uc == null || ec == null) return true
  return uc !== Math.round(readSavedWeight(sheet.value, 'usualWeight', 40) * 100) || ec !== Math.round(readSavedWeight(sheet.value, 'examWeight', 60) * 100)
})
const currentWeights = computed(() => ({ usual: readSavedWeight(sheet.value, 'usualWeight', 40), exam: readSavedWeight(sheet.value, 'examWeight', 60) }))

// 与后端 HALF_UP 到 1 位小数一致：原始分×100 与比例×100 均为整数，加权和再四舍五入为“十分位”。
function preview(r) {
  const d = drafts[r.enrollmentId]
  if (!d || d.usualScore === '' || d.examScore === '' || !weightValid.value) return '—'
  const u = Number(d.usualScore), e = Number(d.examScore)
  if (!Number.isFinite(u) || !Number.isFinite(e)) return '—'
  const { uc, ec } = parsedWeights.value
  const weighted = Math.round(u * 100) * uc + Math.round(e * 100) * ec
  const tenths = Math.floor((weighted * 10 + 500000) / 1000000)
  return (tenths / 10).toFixed(1)
}
function validScore(v) { if (v === '' || v == null) return false; const n = Number(v); return Number.isFinite(n) && n >= 0 && n <= 100 }

async function loadSheet(id, preserve = false) {
  if (!id) { sheet.value = null; loading.value = false; return }
  loading.value = true; error.value = ''
  try {
    const data = await api(`/teacher/offerings/${id}/grades`)
    sheet.value = data
    initDrafts(data, preserve)
    initWeight(data)
  } catch (e) { error.value = e.message } finally { loading.value = false }
}
async function selectOffering(id) {
  if (String(id) === selected.value) return
  const parts = []
  if (dirtyCount.value) parts.push(`${dirtyCount.value} 条尚未保存的成绩修改`)
  if (weightDirty.value) parts.push('尚未应用的考核比例调整')
  if (parts.length && !window.confirm(`当前有${parts.join('，以及')}，切换教学班将丢失这些修改。确认切换吗？`)) return
  selected.value = String(id); router.replace({ query: { offeringId: id } }); await loadSheet(id)
}
async function applyWeights() {
  if (pub.value) return
  if (!weightValid.value) { toast.error(weightError.value || '考核比例无效，请检查后重试'); return }
  if (!weightDirty.value) { toast.info('当前考核比例已经应用，无需重复操作'); return }
  weightSaving.value = true
  try {
    const u = Number(weightDraft.usual), e = Number(weightDraft.exam)
    const data = await api(`/teacher/offerings/${sheet.value.offering.id}/weights`, { method: 'PUT', body: { usualWeight: u, examWeight: e } })
    sheet.value = data
    // 服务端只重算已保存的原始分；前端未保存的草稿保留，后续保存时按新比例计算。
    initDrafts(data, true)
    initWeight(data)
    toast.success(`已将平时/期末比例调整为 ${u}% / ${e}%，并重新核算全部已保存成绩`)
  } catch (e) { toast.error(e.message) } finally { weightSaving.value = false }
}
async function saveRow(r) {
  if (weightDirty.value) { toast.error('考核比例已修改但尚未应用，请先点击“应用比例”'); return false }
  const d = drafts[r.enrollmentId]
  if (!validScore(d.usualScore) || !validScore(d.examScore)) { toast.error('平时成绩和期末成绩均需为 0–100 之间的数字'); return false }
  editing.value = String(r.enrollmentId)
  try { const saved = await api(`/teacher/enrollments/${r.enrollmentId}/grade`, { method: 'PUT', body: { usualScore: Number(d.usualScore), examScore: Number(d.examScore) } }); Object.assign(r, saved); d.usualScore = saved.usualScore == null ? '' : String(saved.usualScore); d.examScore = saved.examScore == null ? '' : String(saved.examScore); await loadSheet(sheet.value.offering.id, true); return true } catch (e) { toast.error(e.message); return false } finally { editing.value = '' }
}
async function saveAll() {
  if (weightDirty.value) { toast.error('考核比例已修改但尚未应用，请先点击“应用比例”'); return }
  const changed = sheet.value.rows.filter(isDirty)
  if (!changed.length) { toast.info('当前没有需要保存的修改'); return }
  const bad = changed.find(r => !validScore(drafts[r.enrollmentId].usualScore) || !validScore(drafts[r.enrollmentId].examScore))
  if (bad) { toast.error(`${bad.studentName} 的成绩无效，请填写 0–100 之间的分数`); return }
  saving.value = true; let ok = 0
  try { for (const r of changed) { const d = drafts[r.enrollmentId]; const saved = await api(`/teacher/enrollments/${r.enrollmentId}/grade`, { method: 'PUT', body: { usualScore: Number(d.usualScore), examScore: Number(d.examScore) } }); Object.assign(r, saved); ok++ } if (ok) { await loadSheet(sheet.value.offering.id, false); toast.success(`已保存 ${ok} 条成绩，总评与绩点已重新核算`) } } catch (e) { toast.error(`已保存 ${ok} 条，后续保存失败：${e.message}`); await loadSheet(sheet.value.offering.id, true) } finally { saving.value = false }
}
async function publish() {
  if (weightDirty.value) { toast.error('考核比例已修改但尚未应用，请先点击“应用比例”再发布'); return }
  if (dirtyCount.value) { toast.error('还有未保存的修改，请先保存再发布'); return }
  const st = sheet.value.stats
  if (st.pending > 0) { toast.error(`还有 ${st.pending} 名学生未录入成绩，全部录入后方可发布`); return }
  const { usual, exam } = currentWeights.value
  if (!window.confirm(`确认发布《${sheet.value.offering.courseName}》成绩单吗？\n\n考核比例：平时 ${usual}% / 期末 ${exam}%\n共 ${st.graded} 名学生，平均分 ${formatScore(st.average)}。\n发布后学生即可查询，成绩与考核比例将被锁定，如需更正须联系教务管理员解锁。`)) return
  publishing.value = true
  try { await api(`/teacher/offerings/${sheet.value.offering.id}/publish`, { method: 'POST' }); toast.success('成绩单已发布，学生现在可以查询成绩'); await loadSheet(sheet.value.offering.id) } catch (e) { toast.error(e.message) } finally { publishing.value = false }
}
onMounted(async () => { try { offerings.value = await api('/teacher/offerings'); const q = Number(route.query.offeringId); const target = offerings.value.find(o => o.id === q) || offerings.value[0]; if (target) { selected.value = String(target.id); await loadSheet(target.id) } else loading.value = false } catch (e) { error.value = e.message; loading.value = false } })
watch(() => route.query.offeringId, v => { if (v && String(v) !== selected.value) { selected.value = String(v); loadSheet(v) } })
</script>
<template>
  <div class="page-body">
    <div class="page-head"><div><div class="eyebrow">Grade Workspace</div><h1>成绩录入</h1><p>考核比例按教学班设置，默认平时 40% · 期末 60%；可修改表头比例并点击“应用比例”，系统按新比例重新核算成绩单。</p></div></div>
    <div v-if="loading && !sheet" class="card"><div class="loading-block"><span class="spinner"></span>正在加载成绩单…</div></div>
    <EmptyState v-else-if="error" icon="warn" title="成绩单加载失败" :description="error"><button class="btn btn-secondary btn-sm" @click="loadSheet(selected)">重试</button></EmptyState>
    <EmptyState v-else-if="!offerings.length" icon="book" title="暂无可录入的教学班" description="待管理员为您安排教学任务后，即可在此录入成绩。" />
    <template v-else>
      <div class="grade-toolbar card">
        <div class="course-select"><span class="cs-ico"><AppIcon name="clipboard" :size="19" /></span><div style="flex:1"><label>当前教学班</label><select :value="selected" aria-label="选择教学班" @change="selectOffering($event.target.value)"><option v-for="o in offerings" :key="o.id" :value="o.id">{{ o.courseName }} · {{ o.classNames || o.name }}（{{ o.semesterName }}）</option></select></div></div>
        <span class="badge" :class="pub ? 'badge-published' : 'badge-draft'">{{ pub ? '成绩单已发布' : '成绩录入中' }}</span>
      </div>
      <template v-if="sheet">
        <div v-if="pub" class="published-banner"><AppIcon name="lock" :size="19" /><div><strong>该成绩单已发布，当前为只读状态</strong><p>成绩与考核比例均已锁定。如确需更正，请联系教务管理员填写原因并解锁，修改后须重新发布。</p></div></div>

        <section class="stat-strip" :class="{ stale: weightDirty }">
          <div class="card"><small>教学班学生</small><strong>{{ sheet.stats.total }}<em>人</em></strong></div>
          <div class="card"><small>已录入成绩</small><strong>{{ sheet.stats.graded }}<em>份</em></strong></div>
          <div class="card"><small>待录入</small><strong :style="{color: sheet.stats.pending ? 'var(--amber)' : 'var(--success)'}">{{ sheet.stats.pending }}<em>份</em></strong></div>
          <div class="card"><small>平均分</small><strong>{{ formatScore(sheet.stats.average) }}<em>分</em></strong></div>
          <div class="card"><small>最高 / 最低</small><strong style="font-size:21px">{{ formatScore(sheet.stats.highest) }}<em>/</em>{{ formatScore(sheet.stats.lowest) }}</strong></div>
          <div class="card"><small>及格率</small><strong>{{ formatScore(sheet.stats.passRate) }}<em>%</em></strong></div>
        </section>

        <div class="card card-pad sheet-card">
          <div class="sheet-head">
            <div><h2>{{ sheet.offering.courseName }} <span class="code-pill">{{ sheet.offering.courseCode }}</span></h2><p>{{ sheet.offering.name }} · {{ sheet.offering.semesterName }} · {{ sheet.offering.credit }} 学分 · {{ sheet.offering.classNames }}</p></div>
            <div class="sheet-tools"><div class="input-wrap"><AppIcon name="search" :size="16" /><input v-model="search" class="input" placeholder="搜索学生姓名 / 学号" /></div><label class="miss-check"><input v-model="onlyMissing" type="checkbox" />只看未录入</label></div>
          </div>

          <div class="weight-note" :class="{ applied: !weightDirty && weightValid, pending: weightDirty && weightValid, invalid: !!weightError }" role="status" aria-live="polite">
            <div class="wn-main"><span class="wn-icon"><AppIcon name="activity" :size="16" /></span><div>
              <strong v-if="pub">考核比例已随成绩单锁定：平时 {{ currentWeights.usual }}% · 期末 {{ currentWeights.exam }}%</strong>
              <strong v-else-if="weightError">考核比例输入有误，请先修正</strong>
              <strong v-else-if="weightDirty">新的试算比例：平时 {{ parsedWeights.u }}% · 期末 {{ parsedWeights.e }}%（尚未应用）</strong>
              <strong v-else>当前考核比例已生效：平时 {{ currentWeights.usual }}% · 期末 {{ currentWeights.exam }}%</strong>
              <p v-if="weightError" class="wn-error">{{ weightError }}</p>
              <p v-else-if="pub">原始分、考核比例与据此生成的总评、绩点均保留在已发布成绩单中。</p>
              <p v-else-if="weightDirty">上方总评列按新比例试算，绩点暂不更新。请点击右侧“应用比例”，系统仅重算已保存的成绩；未保存的分数草稿会继续保留。</p>
              <p v-else>可在表头直接修改两项比例，两项合计须为 100%；调整后需点击“应用比例”完成重算，未应用的修改不能保存成绩或发布。</p>
            </div></div>
            <button v-if="!pub" class="btn btn-secondary btn-sm" :disabled="!weightDirty || !weightValid || weightSaving || saving || publishing" @click="applyWeights"><span v-if="weightSaving" class="spinner small"></span><AppIcon v-else name="refresh" :size="14" />{{ weightSaving ? '正在重算…' : '应用比例' }}</button>
          </div>

          <div v-if="sheet.rows.length" class="table-wrap">
            <table class="data-table grade-input">
              <thead><tr>
                <th>#</th><th>学生</th><th>行政班</th>
                <th class="weight-th"><span class="weight-heading">平时成绩</span><span class="weight-control"><input v-model="weightDraft.usual" class="weight-input" type="number" min="0" max="100" step="0.01" inputmode="decimal" :disabled="pub || saving || publishing || weightSaving" aria-label="平时成绩比例" /><span>%</span></span></th>
                <th class="weight-th"><span class="weight-heading">期末成绩</span><span class="weight-control"><input v-model="weightDraft.exam" class="weight-input" type="number" min="0" max="100" step="0.01" inputmode="decimal" :disabled="pub || saving || publishing || weightSaving" aria-label="期末成绩比例" /><span>%</span></span></th>
                <th>总评（预览）</th><th>绩点 / 等级</th><th>操作</th>
              </tr></thead>
              <tbody><tr v-for="(r,i) in rows" :key="r.enrollmentId" :class="{ dirty: isDirty(r) }">
                <td class="row-no">{{ String(i + 1).padStart(2, '0') }}</td>
                <td><div class="person"><div class="avatar avatar-sm avatar-blue">{{ r.studentName?.slice(-2) }}</div><div class="person-main"><div class="person-name">{{ r.studentName }}</div><div class="person-sub mono">{{ r.studentNo }}</div></div></div></td>
                <td><span class="class-chip">{{ r.className }}</span></td>
                <td><input v-model="drafts[r.enrollmentId].usualScore" class="score-input" type="number" min="0" max="100" step="0.01" inputmode="decimal" :disabled="pub || weightDirty || weightSaving" :placeholder="r.usualScore == null ? '待录入' : ''" aria-label="平时成绩" /></td>
                <td><input v-model="drafts[r.enrollmentId].examScore" class="score-input" type="number" min="0" max="100" step="0.01" inputmode="decimal" :disabled="pub || weightDirty || weightSaving" :placeholder="r.examScore == null ? '待录入' : ''" aria-label="期末成绩" /></td>
                <td><strong class="preview-total" :class="preview(r) !== '—' ? scoreClass(Number(preview(r))) : ''">{{ preview(r) }}</strong><small v-if="!pub && weightDirty && weightValid" class="preview-pending">按新比例试算</small></td>
                <td><template v-if="!pub && (weightDirty || weightSaving)"><span class="badge no-dot badge-pending">{{ weightSaving ? '重算中' : weightValid ? '待应用' : '待修正' }}</span></template><template v-else-if="r.totalScore != null"><strong class="mono">{{ formatScore(r.gradePoint) }}</strong><span v-if="r.level" class="badge no-dot" :class="'badge-' + scoreClass(r.totalScore)">{{ r.level }}</span></template><span v-else class="muted">—</span></td>
                <td><button v-if="!pub" class="btn btn-ghost btn-sm" :disabled="!isDirty(r) || saving || weightSaving || weightDirty || !weightValid || editing === String(r.enrollmentId)" @click="saveRow(r)"><span v-if="editing === String(r.enrollmentId)" class="spinner small"></span><AppIcon v-else name="save" :size="14" />保存</button><span v-else class="badge badge-success">已发布</span></td>
              </tr></tbody>
            </table>
          </div>
          <EmptyState v-else compact title="没有符合条件的学生" description="可以调整搜索关键词或取消“只看未录入”。" />

          <div v-if="!pub && sheet.rows.length" class="sheet-foot">
            <div class="save-hint"><span class="dot" :class="{ on: dirtyCount || weightDirty }"></span><template v-if="weightDirty">考核比例尚未应用，请先完成比例重算</template><template v-else>{{ dirtyCount ? `有 ${dirtyCount} 条修改尚未保存` : '所有修改均已保存' }}</template><small v-if="!weightDirty"> · 可逐行保存，也可一次性保存全部改动</small></div>
            <div class="foot-actions"><button class="btn btn-secondary" :disabled="!dirtyCount || saving || publishing || weightDirty || !weightValid" @click="saveAll"><span v-if="saving" class="spinner small"></span><AppIcon v-else name="save" :size="16" />{{ saving ? '正在保存…' : '保存全部修改' }}</button><button class="btn btn-primary" :disabled="saving || publishing || weightDirty || !weightValid || sheet.stats.pending > 0" :title="weightDirty ? '请先应用考核比例' : sheet.stats.pending > 0 ? '仍有学生未录入，全部录入后方可发布' : ''" @click="publish"><span v-if="publishing" class="spinner small light"></span><AppIcon v-else name="upload" :size="16" />{{ publishing ? '正在发布…' : '发布成绩单' }}</button></div>
          </div>
          <div v-else-if="pub" class="sheet-foot"><span class="muted" style="font-size:12px"><AppIcon name="info" :size="15" style="display:inline;vertical-align:-2px" /> 已发布成绩单不可直接编辑。若需更正，请联系教务管理员。</span></div>
        </div>
      </template>
    </template>
  </div>
</template>
<style scoped>
.grade-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 18px; padding: 14px 19px; }.course-select { display: flex; align-items: center; gap: 11px; flex: 1; min-width: 0; }.cs-ico { width: 38px; height: 38px; display: flex; align-items: center; justify-content: center; border-radius: 11px; background: #edf2ff; color: #3b60d6; flex-shrink: 0; }.course-select label { font-size: 10px; color: var(--muted); display: block; margin-bottom: 1px; }.course-select select { width: 100%; border: 0; background: transparent; font-size: 14px; font-weight: 600; color: var(--ink); appearance: none; padding: 0 20px 0 0; cursor: pointer; background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='%2371809a' stroke-width='2' stroke-linecap='round'%3E%3Cpath d='m6 9 6 6 6-6'/%3E%3C/svg%3E"); background-repeat: no-repeat; background-position: right center; }.course-select select:focus { outline: none; }.published-banner { display: flex; align-items: flex-start; gap: 11px; padding: 13px 17px; border-radius: 13px; background: #eef8f4; border: 1px solid #cdeade; color: #118363; }.published-banner strong { display: block; font-size: 13px; }.published-banner p { font-size: 11.5px; color: #629a89; margin-top: 2px; }.stat-strip { display: grid; grid-template-columns: repeat(6,minmax(0,1fr)); gap: 13px; }.stat-strip.stale .card { opacity: .58; }.stat-strip .card { padding: 14px 16px; border-radius: 15px; transition: opacity .18s; }.stat-strip small { display: block; color: var(--muted); font-size: 11px; }.stat-strip strong { display: block; font-size: 25px; font-weight: 750; line-height: 1.45; letter-spacing: -.02em; }.stat-strip em { font-size: 10px; font-weight: 500; color: var(--muted); font-style: normal; margin-left: 3px; }.sheet-card { padding: 0; overflow: hidden; }.sheet-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 21px 23px; flex-wrap: wrap; }.sheet-head h2 { font-size: 18px; font-weight: 700; display: flex; align-items: center; gap: 8px; }.sheet-head p { font-size: 12px; color: var(--muted); margin-top: 4px; }.sheet-tools { display: flex; align-items: center; gap: 10px; }.sheet-tools .input-wrap { width: 200px; }.sheet-tools .input { height: 37px; font-size: 12px; }.miss-check { display: flex; align-items: center; gap: 5px; font-size: 11.5px; color: var(--muted); white-space: nowrap; cursor: pointer; }.miss-check input { accent-color: var(--primary); }
.weight-note { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 12px 23px; border-top: 1px solid var(--line); border-bottom: 1px solid var(--line); background: #f6fbfa; }.weight-note.pending { background: #fffaf0; }.weight-note.invalid { background: #fff5f5; }.wn-main { display: flex; align-items: flex-start; gap: 10px; min-width: 0; }.wn-icon { width: 30px; height: 30px; display: flex; align-items: center; justify-content: center; border-radius: 9px; background: #eaf1ff; color: #3b60d6; flex-shrink: 0; }.weight-note strong { display: block; font-size: 12.5px; color: var(--ink); }.weight-note p { font-size: 11.5px; margin-top: 2px; color: var(--muted); line-height: 1.65; }.weight-note .wn-error { color: #c34650; }.weight-note .btn { flex-shrink: 0; height: 34px; }
.weight-th { white-space: nowrap; }.weight-heading { display: block; }.weight-control { display: inline-flex; align-items: center; gap: 3px; margin-top: 4px; color: var(--primary); font-size: 12px; font-weight: 700; }.weight-input { appearance: textfield; -webkit-appearance: none; width: 61px; height: 29px; padding: 0 5px; border: 1px solid #cdd8f0; border-radius: 7px; background: #fff; color: #365fd5; font-size: 12.5px; font-weight: 750; line-height: 27px; text-align: right; font-variant-numeric: tabular-nums; transition: border-color .18s, box-shadow .18s; }.weight-input::-webkit-inner-spin-button, .weight-input::-webkit-outer-spin-button { -webkit-appearance: none; margin: 0; }.weight-input:hover:not(:disabled) { border-color: #8ca4e6; }.weight-input:focus { outline: none; border-color: #5e7ee8; box-shadow: 0 0 0 3px rgba(49,86,217,.11); }.weight-input:disabled { background: #f0f3f8; border-color: #e4e8f0; color: #68758a; cursor: not-allowed; }
.grade-input th { padding-top: 11px; padding-bottom: 11px; }.grade-input th small { font-weight: 500; color: #a3aec1; margin-left: 2px; }.grade-input td { padding-top: 12px; padding-bottom: 12px; }.grade-input tr.dirty { background: #fffbf2; }.row-no { color: #a2adbf; font: 11px Georgia,serif; }.class-chip { font-size: 11.5px; color: var(--muted); white-space: nowrap; }.score-input { width: 88px; height: 37px; border: 1px solid #dfe4ee; border-radius: 9px; background: #fff; padding: 0 10px; font-weight: 600; font-variant-numeric: tabular-nums; transition: all .18s; }.score-input::placeholder { color: #acb6c8; font-weight: 400; font-size: 11px; }.score-input:hover:not(:disabled) { border-color: #9fb1e6; }.score-input:focus { outline: none; border-color: #5e7ee8; box-shadow: 0 0 0 3px rgba(49,86,217,.1); }.score-input:disabled { background: #f3f5f9; color: #6f7e94; cursor: not-allowed; border-color: #f0f2f6; }.preview-total { display: inline-block; min-width: 33px; font-size: 16px; font-weight: 750; font-variant-numeric: tabular-nums; }.preview-total.excellent { color: #c58620 }.preview-total.good { color: #08937f }.preview-total.medium { color: #365fd5 }.preview-total.pass { color: #6e57c5 }.preview-total.fail { color: #d14c59 }.preview-pending { display: block; color: #b67a16; font-size: 10px; font-weight: 500; margin-top: 2px; white-space: nowrap; }.grade-input td .badge { margin-left: 4px; padding: 0 5px; font-size: 10px; height: 20px; }.badge-pending { background: #fff3df; color: #b07316; margin-left: 0 !important; padding: 0 8px !important; font-size: 11px !important; }.sheet-foot { display: flex; align-items: center; justify-content: space-between; gap: 15px; padding: 15px 22px; background: #fbfcfe; border-top: 1px solid var(--line); flex-wrap: wrap; }.save-hint { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--ink-soft); }.save-hint small { font-weight: 400; color: var(--muted); }.save-hint .dot { width: 6px; height: 6px; border-radius: 50%; background: #22ae95; }.save-hint .dot.on { background: #e9a235; box-shadow: 0 0 0 3px #fff1d7; }.foot-actions { display: flex; gap: 9px; }.foot-actions .btn { height: 39px; font-size: 12.5px; border-radius: 11px; }
@media(max-width:1200px){.stat-strip{grid-template-columns:repeat(3,minmax(0,1fr))}}
@media(max-width:700px){.stat-strip{grid-template-columns:repeat(2,minmax(0,1fr));gap:9px}.sheet-head{padding:17px}.sheet-tools{width:100%;flex-wrap:wrap}.sheet-tools .input-wrap{flex:1}.sheet-foot{padding:14px 16px}.save-hint small{display:none}.grade-toolbar{align-items:flex-start;flex-direction:column;gap:9px}.stat-strip .card{padding:11px 13px}.weight-note{align-items:flex-start;flex-direction:column;padding:12px 17px;gap:9px}.weight-note .btn{width:100%}}
</style>
