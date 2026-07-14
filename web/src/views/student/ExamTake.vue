<template>
  <div class="exam-take" v-loading="loading">
    <template v-if="paper">
      <!-- 顶部信息条 -->
      <div class="exam-bar">
        <div class="bar-left">
          <span class="bar-title">{{ paper.title }}</span>
          <el-tag size="small" :type="paper.examType === 'FORMAL' ? 'danger' : 'primary'">
            {{ paper.examType === 'FORMAL' ? '正式考试' : '章节测试' }}
          </el-tag>
        </div>
        <div class="bar-mid">
          <span class="bar-stat">题数 <strong>{{ paper.questions.length }}</strong></span>
          <span class="bar-stat">总分 <strong>{{ paper.totalScore || 0 }}</strong></span>
        </div>
        <div class="bar-right">
          <span v-if="timeStr" :class="['timer', lowTime ? 'danger' : '']">
            <el-icon><Clock /></el-icon>
            剩余 {{ timeStr }}
          </span>
        </div>
      </div>

      <div class="exam-body">
        <!-- 左侧题目 -->
        <div class="exam-main">
          <div v-for="(q, idx) in paper.questions" :key="q.id" :id="`q-${q.id}`" class="question-item">
            <div class="q-head">
              <span class="q-no">第 {{ idx + 1 }} 题</span>
              <el-tag size="small">{{ typeLabel(q.type) }}</el-tag>
              <span class="q-score">{{ q.score || 0 }} 分</span>
              <span v-if="answers[q.id]" class="q-answered"><el-icon><Check /></el-icon></span>
            </div>
            <div class="q-stem">{{ q.stem }}</div>

            <!-- 选项 -->
            <div v-if="q.options" class="q-options">
              <div v-for="(v, k) in parseOptions(q.options)" :key="k" class="opt-row">
                <template v-if="q.type === 'SINGLE'">
                  <el-radio v-model="answers[q.id]" :value="k" class="opt-radio">
                    <span class="opt-key">{{ k }}.</span>{{ v }}
                  </el-radio>
                </template>
                <template v-else-if="q.type === 'MULTI'">
                  <el-checkbox v-model="multiAnswers[q.id]" :value="k" class="opt-radio">
                    <span class="opt-key">{{ k }}.</span>{{ v }}
                  </el-checkbox>
                </template>
                <template v-else>
                  <div class="opt-static">
                    <span class="opt-key">{{ k }}.</span>{{ v }}
                  </div>
                </template>
              </div>
            </div>

            <!-- 简答 / 判断 -->
            <template v-if="q.type === 'JUDGE'">
              <el-radio-group v-model="answers[q.id]">
                <el-radio value="true">正确</el-radio>
                <el-radio value="false">错误</el-radio>
              </el-radio-group>
            </template>
            <template v-if="q.type === 'ESSAY'">
              <el-input v-model="answers[q.id]" type="textarea" :rows="4" placeholder="请输入答案" />
            </template>
          </div>

          <!-- 底部按钮 -->
          <div class="exam-footer">
            <el-button text @click="$router.push('/exam')">放弃本次作答</el-button>
            <el-button type="primary" :loading="submitting" @click="confirmSubmit">
              提交答卷
            </el-button>
          </div>
        </div>

        <!-- 右侧答题卡 -->
        <div class="exam-side">
          <div class="card-box">
            <div class="card-title">答题卡</div>
            <div class="card-meta">
              <span><span class="dot dot-answered"></span>已答 {{ answeredCount }}</span>
              <span><span class="dot dot-unanswered"></span>未答 {{ paper.questions.length - answeredCount }}</span>
            </div>
            <div class="card-grid">
              <div v-for="(q, idx) in paper.questions" :key="q.id"
                :class="['card-cell', answers[q.id] ? 'answered' : '', q.id === currentQId ? 'current' : '']"
                @click="scrollToQ(q.id)">
                {{ idx + 1 }}
              </div>
            </div>
            <div class="card-summary">
              <div class="sum-row">已答 <strong>{{ answeredCount }}</strong> / {{ paper.questions.length }}</div>
              <el-button type="primary" size="small" :loading="submitting" style="width: 100%" @click="confirmSubmit">
                提交答卷
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="未找到答卷" :image-size="100" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Clock, Check } from '@element-plus/icons-vue'
import { studentExamApi } from '@/api/exam'

const route = useRoute()
const router = useRouter()
const recordId = Number(route.params.recordId)

const paper = ref(null)
const answers = reactive({})         // questionId -> answer
const multiAnswers = reactive({})     // questionId -> array
const loading = ref(false)
const submitting = ref(false)
const currentQId = ref(null)
let timer = null
const remainingSec = ref(0)

function typeLabel(t) { return { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', ESSAY: '简答' }[t] || t }

function parseOptions(json) {
  try { return JSON.parse(json) } catch (e) { return {} }
}

function fmtTime(sec) {
  if (sec <= 0) return '00:00'
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
}

const timeStr = computed(() => {
  if (!paper.value) return ''
  return fmtTime(remainingSec.value)
})
const lowTime = computed(() => remainingSec.value > 0 && remainingSec.value < 60)

const answeredCount = computed(() => {
  let n = 0
  for (const q of (paper.value?.questions || [])) {
    if (q.type === 'MULTI') {
      if ((multiAnswers[q.id] || []).length > 0) n++
    } else if (answers[q.id]) {
      n++
    }
  }
  return n
})

// 监听多选答案 → 序列化到 answers
watch(multiAnswers, (val) => {
  for (const qid of Object.keys(val)) {
    const arr = val[qid] || []
    answers[qid] = arr.length > 0 ? arr.slice().sort().join('') : ''
  }
}, { deep: true })

async function load() {
  loading.value = true
  try {
    const data = await studentExamApi.paper(recordId)
    paper.value = data
    // 初始化 answers
    for (const q of (data.questions || [])) {
      if (q.type === 'MULTI') {
        multiAnswers[q.id] = q.answer ? q.answer.split('') : []
      } else if (q.answer) {
        answers[q.id] = q.answer
      }
    }
    // 启动计时
    if (data.durationMin) {
      remainingSec.value = data.durationMin * 60
      timer = setInterval(() => {
        if (remainingSec.value > 0) {
          remainingSec.value--
          if (remainingSec.value === 0) {
            ElMessage.warning('时间到，自动交卷')
            submit()
          }
        }
      }, 1000)
    }
  } catch (e) {
    // 已提交
    paper.value = null
  } finally {
    loading.value = false
  }
}

function scrollToQ(qid) {
  currentQId.value = qid
  const el = document.getElementById(`q-${qid}`)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function confirmSubmit() {
  const unanswered = (paper.value.questions || []).filter((q) => {
    if (q.type === 'MULTI') return !(multiAnswers[q.id] && multiAnswers[q.id].length > 0)
    return !answers[q.id]
  })
  try {
    let msg = '确定提交答卷？'
    if (unanswered.length > 0) msg = `还有 ${unanswered.length} 题未作答，确定提交？`
    await ElMessageBox.confirm(msg, '提示', { type: 'warning' })
  } catch (e) { return }
  await submit()
}

async function submit() {
  submitting.value = true
  try {
    const payload = { answers: Object.entries(answers).map(([qid, ua]) => ({ questionId: Number(qid), userAnswer: ua || '' })) }
    const result = await studentExamApi.submit(recordId, payload)
    if (timer) clearInterval(timer)
    ElMessage.success(`已提交，得分 ${result.userScore || 0} / ${result.totalScore || 0}`)
    router.replace({ name: 'StudentExamRecords', query: { highlight: recordId } })
  } catch (e) {
    /* */
  } finally {
    submitting.value = false
  }
}

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})

onMounted(load)
</script>

<style lang="scss" scoped>
.exam-take {
  background: $color-bg-card;
  border-radius: $radius-base;
  border: 1px solid $color-border-base;
  overflow: hidden;
}

.exam-bar {
  display: flex;
  align-items: center;
  gap: $space-4;
  padding: $space-3 $space-5;
  background: $color-bg-page;
  border-bottom: 1px solid $color-border-base;
  position: sticky;
  top: 0;
  z-index: 5;
}
.bar-left {
  display: flex;
  align-items: center;
  gap: $space-2;
  flex: 1;
  min-width: 0;
}
.bar-title {
  font-size: $font-size-md;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.bar-mid {
  display: flex;
  gap: $space-4;
  font-size: $font-size-sm;
  color: $color-text-secondary;
  .bar-stat {
    strong {
      color: $color-primary;
      margin-left: 4px;
      font-family: $font-family-mono;
    }
  }
}
.bar-right {
  display: flex;
  align-items: center;
  gap: $space-2;
}
.timer {
  display: inline-flex;
  align-items: center;
  gap: $space-1;
  padding: $space-1 $space-3;
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-sm;
  font-family: $font-family-mono;
  font-size: $font-size-base;
  font-weight: $font-weight-medium;
  color: $color-text-primary;
  &.danger {
    color: $color-danger;
    border-color: $color-danger;
    background: rgba(245, 108, 108, 0.05);
  }
}

.exam-body {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 0;
  min-height: calc(100vh - 200px);
}

.exam-main {
  padding: $space-5 $space-6;
  border-right: 1px solid $color-border-base;
  overflow-y: auto;
  max-height: calc(100vh - 200px);
}
.exam-side {
  padding: $space-4;
  background: $color-bg-page;
}

.question-item {
  margin-bottom: $space-6;
  padding-bottom: $space-5;
  border-bottom: 1px dashed $color-border-base;
  &:last-of-type {
    border-bottom: 0;
  }
}
.q-head {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-2;
}
.q-no {
  font-weight: $font-weight-semibold;
  color: $color-primary;
  font-size: $font-size-md;
}
.q-score {
  margin-left: auto;
  font-family: $font-family-mono;
  font-size: $font-size-sm;
  color: $color-warning;
}
.q-answered {
  color: $color-success;
  display: inline-flex;
  align-items: center;
}
.q-stem {
  font-size: $font-size-base;
  color: $color-text-primary;
  line-height: 1.7;
  margin-bottom: $space-3;
  white-space: pre-wrap;
}
.q-options {
  display: flex;
  flex-direction: column;
  gap: $space-2;
  padding-left: $space-2;
}
.opt-row {
  font-size: $font-size-base;
  color: $color-text-primary;
  line-height: 1.7;
}
.opt-radio {
  white-space: normal;
  align-items: flex-start;
}
.opt-key {
  display: inline-block;
  width: 24px;
  color: $color-text-tertiary;
  font-weight: $font-weight-medium;
  flex-shrink: 0;
}
.opt-static {
  font-size: $font-size-base;
  color: $color-text-secondary;
  line-height: 1.7;
}

.exam-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: $space-4 0;
  margin-top: $space-4;
  border-top: 1px solid $color-border-base;
}

// 答题卡
.card-box {
  position: sticky;
  top: 100px;
}
.card-title {
  font-size: $font-size-md;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin-bottom: $space-2;
}
.card-meta {
  display: flex;
  gap: $space-3;
  font-size: $font-size-xs;
  color: $color-text-tertiary;
  margin-bottom: $space-3;
}
.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 4px;
  &-answered { background: $color-success; }
  &-unanswered { background: $color-border-base; }
}
.card-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: $space-1;
  margin-bottom: $space-4;
}
.card-cell {
  aspect-ratio: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid $color-border-base;
  border-radius: $radius-sm;
  font-size: $font-size-sm;
  color: $color-text-secondary;
  cursor: pointer;
  transition: all $duration-fast $ease-out;
  font-family: $font-family-mono;
  &.answered {
    background: $color-success;
    border-color: $color-success;
    color: #fff;
  }
  &.current {
    outline: 2px solid $color-primary;
    outline-offset: 1px;
  }
  &:hover {
    border-color: $color-primary;
  }
}
.card-summary {
  .sum-row {
    margin-bottom: $space-2;
    font-size: $font-size-sm;
    color: $color-text-secondary;
    strong {
      color: $color-success;
      margin: 0 2px;
      font-family: $font-family-mono;
    }
  }
}

@media (max-width: 1024px) {
  .exam-body {
    grid-template-columns: 1fr;
  }
  .exam-side {
    display: none;
  }
}
</style>