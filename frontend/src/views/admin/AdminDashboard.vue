<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { api } from '../../api/http'
import { auth } from '../../stores/auth'
import { formatNumber, formatScore, formatDate } from '../../utils/format'
const router = useRouter(), data = ref(null), loading = ref(true), error = ref(''), refreshing = ref(false)
const greeting = computed(() => { const h = new Date().getHours(); return h < 6 ? '夜深了' : h < 11 ? '上午好' : h < 14 ? '中午好' : h < 18 ? '下午好' : '晚上好' })
const dist = computed(() => data.value?.distribution || [])
const distMax = computed(() => Math.max(1, ...dist.value.map(d => Number(d.value || 0))))
const totalDist = computed(() => dist.value.reduce((s, d) => s + Number(d.value || 0), 0))
const maxMajor = computed(() => Math.max(1, ...(data.value?.majorStats || []).map(m => Number(m.studentCount || 0))))
async function load(silent = false) { if (!silent) loading.value = true; else refreshing.value = true; error.value = ''; try { data.value = await api('/admin/dashboard') } catch (e) { error.value = e.message } finally { loading.value = false; refreshing.value = false } }
onMounted(() => load())
const tones = ['blue', 'teal', 'amber', 'violet']
const stats = computed(() => { const d = data.value; if (!d) return []; return [
  { label: '在籍学生', value: formatNumber(d.studentCount), hint: d.pendingStudentCount ? `${d.pendingStudentCount} 人待审核` : '学籍状态正常', icon: 'users', tone: 'blue', to: '/admin/students' },
  { label: '在职教师', value: formatNumber(d.teacherCount), hint: `${d.majorCount} 个专业协同教学`, icon: 'user', tone: 'teal', to: '/admin/teachers' },
  { label: '开设教学班', value: formatNumber(d.offeringCount), hint: `已发布 ${d.publishedOfferingCount} 个成绩单`, icon: 'clipboard', tone: 'amber', to: '/admin/offerings' },
  { label: '全校平均分', value: formatScore(d.averageScore), hint: `及格率 ${formatScore(d.passRate)}%`, icon: 'trend', tone: 'violet', to: '/admin/audit' }
] })
</script>
<template>
  <div class="page-body">
    <div v-if="loading" class="card"><div class="loading-block"><span class="spinner"></span>正在整理全校教务数据…</div></div>
    <EmptyState v-else-if="error" icon="warn" title="工作台数据暂时无法加载" :description="error"><button class="btn btn-secondary btn-sm" @click="load()">重新加载</button></EmptyState>
    <template v-else-if="data">
      <section class="hero">
        <div class="hero-copy">
          <div class="hero-kicker"><span></span>ACADEMIC OVERVIEW · {{ data.currentSemester?.name || '当前学期' }}</div>
          <h1>{{ greeting }}，{{ auth.user?.realName || '管理员' }}</h1>
          <p>今天校园里，有 {{ data.studentCount }} 名学生的学业正在被认真记录。<br />从教务运行到成绩发布，全局进展一目了然。</p>
          <div class="hero-actions"><button class="btn hero-btn" @click="router.push('/admin/offerings')"><AppIcon name="clipboard" :size="16" />管理教学班与成绩</button><button class="btn hero-ghost" :disabled="refreshing" @click="load(true)"><AppIcon name="refresh" :size="16" />{{ refreshing ? '刷新中…' : '刷新数据' }}</button></div>
        </div>
        <div class="hero-visual" aria-hidden="true">
          <div class="ring r1"></div><div class="ring r2"></div><div class="hero-medal"><AppIcon name="award" :size="36" :stroke-width="1.5" /><small>EXCELLENCE</small></div>
          <span class="float-tag t1"><AppIcon name="book" :size="14" />{{ data.courseCount }} 门课程</span><span class="float-tag t2"><AppIcon name="layers" :size="14" />{{ data.classCount }} 个班级</span>
        </div>
      </section>
      <section class="stat-grid">
        <router-link v-for="(s, i) in stats" :key="s.label" :to="s.to" class="stat-card" :class="'tone-' + tones[i]">
          <div class="stat-top"><span class="stat-icon"><AppIcon :name="s.icon" :size="21" /></span><span class="stat-label">{{ s.label }}</span><AppIcon name="arrowUp" :size="15" class="stat-arrow" /></div>
          <div class="stat-value">{{ s.value }}<small v-if="s.label === '全校平均分'">分</small></div>
          <div class="stat-hint"><span class="hint-dot"></span>{{ s.hint }}</div>
        </router-link>
      </section>
      <section class="dash-grid">
        <div class="card card-pad dist-card">
          <div class="card-head"><div><h2>成绩分布</h2><p>已发布成绩的总评分数段 · 共 {{ formatNumber(totalDist) }} 条记录</p></div><span class="card-tag">全校</span></div>
          <div v-if="dist.length" class="bars">
            <div v-for="(d, i) in dist" :key="d.label" class="bar-row"><span class="bar-label">{{ d.label }}</span><div class="bar-track"><div class="bar-fill" :class="'bar-' + i" :style="{ width: Math.max(Number(d.value) ? 4 : 0, Number(d.value) / distMax * 100) + '%' }"></div></div><strong class="bar-val">{{ formatNumber(d.value) }}</strong><small>{{ totalDist ? (Number(d.value) / totalDist * 100).toFixed(1) : '0.0' }}%</small></div>
          </div>
          <EmptyState v-else compact icon="activity" title="暂无成绩分布" description="成绩发布后将在这里生成可视化分布。" />
          <div class="dist-foot"><span><i class="legend gold"></i>优秀 ≥ 90</span><span><i class="legend green"></i>及格率 {{ formatScore(data.passRate) }}%</span><span><i class="legend blue"></i>平均分 {{ formatScore(data.averageScore) }}</span></div>
        </div>
        <div class="card card-pad quick-card">
          <div class="card-head"><div><h2>教务快捷入口</h2><p>常用管理操作，一步直达</p></div></div>
          <div class="quick-list">
            <router-link to="/admin/students" class="quick-item"><span class="q-icon blue"><AppIcon name="users" :size="19" /></span><div><strong>学生学籍管理</strong><small>查询、维护学籍档案与在籍状态</small></div><AppIcon name="chevronRight" :size="16" /></router-link>
            <router-link to="/admin/academics" class="quick-item"><span class="q-icon teal"><AppIcon name="layers" :size="19" /></span><div><strong>教学资源库</strong><small>专业、班级、课程与学期设置</small></div><AppIcon name="chevronRight" :size="16" /></router-link>
            <router-link to="/admin/offerings" class="quick-item"><span class="q-icon amber"><AppIcon name="clipboard" :size="19" /></span><div><strong>教学班与成绩发布</strong><small>排课、核对进度、解锁成绩单</small></div><AppIcon name="chevronRight" :size="16" /></router-link>
            <router-link to="/admin/audit" class="quick-item"><span class="q-icon violet"><AppIcon name="shield" :size="19" /></span><div><strong>成绩变更审计</strong><small>追踪每一次成绩修改、发布与解锁</small></div><AppIcon name="chevronRight" :size="16" /></router-link>
          </div>
        </div>
      </section>
      <section class="dash-grid lower">
        <div class="card card-pad">
          <div class="card-head"><div><h2>各专业学业表现</h2><p>按在籍学生规模与已发布成绩综合统计</p></div><router-link to="/admin/academics" class="text-link">专业概况 <AppIcon name="chevronRight" :size="13" /></router-link></div>
          <div v-if="data.majorStats?.length" class="major-list">
            <div v-for="(m, i) in data.majorStats" :key="m.majorName" class="major-row"><span class="major-rank" :class="{ top: i < 3 }">{{ String(i + 1).padStart(2, '0') }}</span><div class="major-name"><strong>{{ m.majorName }}</strong><small>{{ m.studentCount }} 名学生</small></div><div class="major-bar"><div class="progress"><span :style="{ width: m.studentCount / maxMajor * 100 + '%' }"></span></div></div><div class="major-data"><strong>{{ formatScore(m.avgScore) }}</strong><small>平均分</small></div><div class="major-data"><strong>{{ formatScore(m.passRate) }}%</strong><small>及格率</small></div></div>
          </div><EmptyState v-else compact title="暂无专业统计" />
        </div>
        <div class="card card-pad pending-card">
          <div class="card-head"><div><h2>待审核注册</h2><p>新提交的学生学籍申请</p></div><span class="count-badge">{{ data.pendingStudents?.length || 0 }}</span></div>
          <div v-if="data.pendingStudents?.length" class="pending-list"><div v-for="s in data.pendingStudents.slice(0, 4)" :key="s.id" class="pending-item"><div class="avatar avatar-sm avatar-teal">{{ s.name?.slice(-2) }}</div><div class="pending-info"><strong>{{ s.name }} <span class="code-pill">{{ s.studentNo }}</span></strong><small>{{ s.majorName }} · {{ s.className }} · {{ formatDate(s.createdAt) }}</small></div><router-link to="/admin/students?status=PENDING" class="btn btn-secondary btn-sm">去审核</router-link></div></div>
          <EmptyState v-else compact icon="check" title="学籍审核已全部处理" description="当前没有等待审核的学生注册申请。" />
        </div>
      </section>
      <section class="card upcoming">
        <div class="card-head" style="padding:23px 25px 0;margin-bottom:15px"><div><h2>近期教学班动态</h2><p>{{ data.currentSemester?.name }} · 最近的开设与更新记录</p></div><router-link to="/admin/offerings" class="text-link">查看全部 <AppIcon name="arrowRight" :size="14" /></router-link></div>
        <div v-if="data.recentOfferings?.length" class="table-wrap"><table class="data-table"><thead><tr><th>教学班</th><th>课程</th><th>授课教师</th><th>成绩进度</th><th>状态</th><th>更新时间</th></tr></thead><tbody><tr v-for="o in data.recentOfferings" :key="o.id" @click="router.push('/admin/offerings')" style="cursor:pointer"><td><div class="cell-title">{{ o.name }}</div><div class="cell-sub">{{ o.semesterName }} · {{ o.classNames || '—' }}</div></td><td><div class="cell-title">{{ o.courseName }}</div><div class="cell-sub">{{ o.courseCode }} · {{ o.credit }} 学分</div></td><td>{{ o.teacherName }}</td><td><div class="progress-row"><div class="progress" :class="{ teal: o.gradedCount === o.enrolledCount }"><span :style="{ width: (o.enrolledCount ? o.gradedCount / o.enrolledCount * 100 : 0) + '%' }"></span></div><small>{{ o.gradedCount }}/{{ o.enrolledCount }}</small></div></td><td><span class="badge" :class="o.status === 'PUBLISHED' ? 'badge-published' : 'badge-draft'">{{ o.status === 'PUBLISHED' ? '已发布' : '草稿' }}</span></td><td class="muted mono">{{ formatDate(o.updatedAt) }}</td></tr></tbody></table></div><EmptyState v-else compact title="暂无教学班动态" />
      </section>
    </template>
  </div>
</template>
<style scoped>
.hero { position: relative; isolation: isolate; overflow: hidden; display: flex; min-height: 242px; padding: 34px 38px; border-radius: 23px; color: #fff; background: radial-gradient(circle at 88% 20%,rgba(87,137,255,.4),transparent 35%),linear-gradient(118deg,#172b62 0%,#152452 48%,#0d1936 100%); box-shadow: 0 18px 40px rgba(15,32,78,.18); }
.hero::before { content: ""; position: absolute; inset: 0; z-index: -1; opacity: .26; background-image: linear-gradient(rgba(255,255,255,.08) 1px,transparent 1px),linear-gradient(90deg,rgba(255,255,255,.08) 1px,transparent 1px); background-size: 42px 42px; mask-image: linear-gradient(100deg,transparent 15%,#000); }
.hero-copy { position: relative; z-index: 2; }
.hero-kicker { display: flex; align-items: center; gap: 8px; font-size: 9.5px; font-weight: 600; letter-spacing: .16em; color: #8eafe9; }
.hero-kicker > span { width: 18px; height: 1.5px; background: #6fe1cc; }
.hero h1 { margin-top: 11px; font-size: clamp(26px,2.6vw,35px); font-weight: 700; letter-spacing: -.025em; }
.hero p { margin-top: 10px; color: #acbfdf; font-size: 13px; line-height: 1.9; }
.hero-actions { display: flex; gap: 9px; margin-top: 20px; flex-wrap: wrap; }
.hero-btn { height: 38px; background: #fff; color: #203b8e; font-size: 12.5px; border-radius: 10px; padding: 0 15px; box-shadow: 0 6px 16px rgba(5,14,40,.15); }
.hero-btn:hover { background: #f2f5ff; }
.hero-ghost { height: 38px; background: rgba(255,255,255,.055); border-color: rgba(255,255,255,.16); color: #dce7fb; font-size: 12.5px; font-weight: 500; border-radius: 10px; padding: 0 14px; }
.hero-ghost:hover:not(:disabled) { background: rgba(255,255,255,.11); }
.hero-visual { position: absolute; right: 5%; top: 0; bottom: 0; width: 38%; pointer-events: none; }
.ring { position: absolute; border-radius: 50%; border: 1px solid rgba(137,172,255,.18); }
.ring.r1 { width: 330px; height: 330px; right: -18px; top: -42px; }.ring.r2 { width: 228px; height: 228px; right: 25px; top: 8px; border-style: dashed; }
.hero-medal { position: absolute; right: 83px; top: 36px; width: 145px; height: 145px; border-radius: 43px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 7px; color: #d8e4ff; background: linear-gradient(145deg,rgba(111,147,255,.32),rgba(80,115,229,.12)); border: 1px solid rgba(165,193,255,.27); box-shadow: 0 22px 45px rgba(3,12,44,.3),inset 0 1px rgba(255,255,255,.2); transform: rotate(7deg); backdrop-filter: blur(4px); }
.hero-medal small { font: 8px Georgia,serif; letter-spacing: .2em; color: #a9c4fa; transform: rotate(-7deg); }.hero-medal :deep(.app-icon) { transform: rotate(-7deg); color: #9de8dc; }
.float-tag { position: absolute; display: flex; align-items: center; gap: 6px; padding: 8px 11px; border: 1px solid rgba(168,194,255,.2); background: rgba(40,67,132,.7); border-radius: 10px; font-size: 11px; color: #d7e3fc; box-shadow: 0 8px 16px rgba(6,14,42,.16); backdrop-filter: blur(5px); }
.float-tag.t1 { right: 8px; top: 28px; }.float-tag.t2 { right: 208px; bottom: 24px; }
.stat-grid { display: grid; grid-template-columns: repeat(4,minmax(0,1fr)); gap: 17px; }
.stat-card { display: block; padding: 20px 21px 17px; border-radius: 18px; background: #fff; border: 1px solid rgba(227,231,241,.9); box-shadow: var(--shadow-card); transition: transform .22s var(--ease),box-shadow .22s; }
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 16px 33px rgba(26,44,88,.09); }.stat-top { display: flex; align-items: center; gap: 9px; }.stat-icon { width: 37px; height: 37px; display: flex; align-items: center; justify-content: center; border-radius: 11px; background: #edf2ff; color: #3d62d8; }.stat-label { font-size: 12.5px; font-weight: 600; color: var(--muted); }.stat-arrow { margin-left: auto; color: #b4bfd3; transform: rotate(45deg); transition: all .2s; }.stat-card:hover .stat-arrow { color: var(--primary); transform: rotate(45deg) translateY(-2px); }.stat-value { margin-top: 15px; font-size: 32px; font-weight: 750; letter-spacing: -.035em; line-height: 1.2; color: var(--ink); font-variant-numeric: tabular-nums; }.stat-value small { font-size: 12px; font-weight: 500; color: var(--muted); margin-left: 4px; letter-spacing: 0; }.stat-hint { display: flex; align-items: center; gap: 5px; margin-top: 8px; font-size: 11px; color: #8390a6; }.hint-dot { width: 4px; height: 4px; border-radius: 50%; background: #2eb59e; }.tone-teal .stat-icon { background: #e9f9f5;color: #0a947f }.tone-teal .hint-dot { background: #e9a13b }.tone-amber .stat-icon { background: #fff5e6;color: #d28b23 }.tone-amber .hint-dot { background: #e9a13b }.tone-violet .stat-icon { background: #f0edff;color: #7860d6 }.tone-violet .hint-dot { background: #7860d6 }
.dash-grid { display: grid; grid-template-columns: 1.3fr 1fr; gap: 20px; }.dash-grid.lower { grid-template-columns: 1.3fr 1fr; }.card-tag { background: #f1f4fa; border-radius: 7px; padding: 4px 9px; color: var(--muted); font-size: 11px; }
.bars { display: flex; flex-direction: column; gap: 15px; }.bar-row { display: grid; grid-template-columns: 58px 1fr 42px 42px; align-items: center; gap: 10px; font-size: 12.5px; }.bar-label { color: var(--ink-soft); font-weight: 500; }.bar-track { height: 9px; border-radius: 4px; background: #f0f2f8; overflow: hidden; }.bar-fill { height: 100%; border-radius: inherit; background: linear-gradient(90deg,#6a8af5,#345bd7); animation: grow .8s var(--ease); }.bar-0 { background: linear-gradient(90deg,#f5ce82,#e9a238) }.bar-1 { background: linear-gradient(90deg,#6bdccb,#16a18e) }.bar-2 { background: linear-gradient(90deg,#7093fa,#3e65d9) }.bar-3 { background: linear-gradient(90deg,#ffab89,#ea7e6c) }.bar-4 { background: linear-gradient(90deg,#c0c9dc,#8594b1) }.bar-val { font-weight: 650; text-align: right; color: var(--ink); }.bar-row small { text-align: right; color: #8e9bb1; font-size: 11px; }.dist-foot { display: flex; flex-wrap: wrap; gap: 15px; margin-top: 22px; padding-top: 14px; border-top: 1px solid #eff1f6; font-size: 11px; color: var(--muted); }.dist-foot span { display: flex; align-items: center; gap: 5px; }.legend { width: 6px; height: 6px; border-radius: 2px; display: inline-block; }.legend.gold { background: #e9a43a }.legend.green { background: #1aaa93 }.legend.blue { background: #466ae0 } @keyframes grow { from { width: 0 !important; } }
.quick-list { display: flex; flex-direction: column; gap: 3px; }.quick-item { display: flex; align-items: center; gap: 11px; padding: 10px 5px; border-radius: 10px; transition: background .18s; }.quick-item:hover { background: #f6f8fd; }.quick-item > :last-child { margin-left: auto; color: #b6c0d3; }.q-icon { display: flex; align-items: center; justify-content: center; width: 38px; height: 38px; border-radius: 11px; background: #edf2ff; color: #4269dc; flex-shrink: 0; }.q-icon.teal { background: #e9f8f4;color: #0e9f8a }.q-icon.amber { background: #fff5e4;color: #dc9429 }.q-icon.violet { background: #f0edff;color: #7960d0 }.quick-item strong { display: block; font-size: 13px; font-weight: 600; line-height: 1.5; }.quick-item small { display: block; font-size: 11px; color: var(--muted); margin-top: 3px; }
.major-list { display: flex; flex-direction: column; }.major-row { display: flex; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px solid #f1f3f7; }.major-row:last-child { border: 0; padding-bottom: 0; }.major-rank { font: 11px Georgia,serif; color: #a4afc0; width: 21px; }.major-rank.top { color: var(--primary); font-weight: 700; }.major-name { width: 144px; flex-shrink: 0; }.major-name strong { display: block; font-size: 12.5px; font-weight: 600; line-height: 1.45; }.major-name small { display: block; font-size: 10.5px; color: var(--muted); }.major-bar { flex: 1; min-width: 30px; }.major-data { width: 54px; text-align: right; }.major-data strong { display: block; font-size: 12.5px; font-weight: 650; font-variant-numeric: tabular-nums; }.major-data small { display: block; font-size: 10px; color: var(--muted); }.count-badge { min-width: 27px; height: 27px; display: inline-flex; align-items: center; justify-content: center; border-radius: 8px; background: #fff3df; color: #be7d1e; font-size: 12px; font-weight: 700; }.pending-list { display: flex; flex-direction: column; gap: 10px; }.pending-item { display: flex; align-items: center; gap: 9px; padding-bottom: 11px; border-bottom: 1px solid #f1f3f7; }.pending-item:last-child { border: 0; padding-bottom: 0; }.pending-info { flex: 1; min-width: 0; }.pending-info strong { display: flex; align-items: center; gap: 7px; font-size: 12.5px; font-weight: 600; }.pending-info small { display: block; color: var(--muted); font-size: 10.5px; margin-top: 3px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }.pending-info .code-pill { font-size: 9.5px; font-weight: 500; }
@media(max-width:1200px){.hero-visual{right:1%;transform:scale(.87);transform-origin:right}.dash-grid,.dash-grid.lower{grid-template-columns:1fr}.stat-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:650px){.hero{padding:24px 22px;min-height:235px}.hero-visual{display:none}.hero p br{display:none}.stat-grid{gap:10px}.stat-card{padding:15px 13px 13px}.stat-value{font-size:27px}.stat-label{font-size:11px}.stat-icon{width:32px;height:32px}.stat-hint{font-size:10px}.major-name{width:106px}.major-bar{display:none}.major-data{width:48px}.major-row{gap:6px}.bars{padding:0}.bar-row{grid-template-columns:48px 1fr 32px 38px;gap:6px;font-size:11px}.pending-item .btn{display:none}.card-head h2{font-size:16px}}
</style>
