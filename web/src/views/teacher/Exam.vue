<template>
  <div>
    <PageHeader title="考试管理" subtitle="查看班级答卷 / 批改主观题" />

    <FilterBar>
      <el-select v-model="query.examType" placeholder="类型" clearable style="width: 140px" @change="onSearch">
        <el-option value="CHAPTER" label="章节测试" />
        <el-option value="FORMAL" label="正式考试" />
      </el-select>
      <el-select v-model="query.courseId" placeholder="选择课程" clearable style="width: 220px" @change="onCourseChange">
        <el-option v-for="c in myCourses" :key="c.id" :value="c.id" :label="c.title" />
      </el-select>
      <el-select v-model="query.examId" placeholder="选择试卷" clearable style="width: 280px" @change="onSearch"
        :disabled="!query.courseId">
        <el-option v-for="p in paperList" :key="p.examType + ':' + p.id"
          :value="paperValue(p)" :label="paperLabel(p)" />
      </el-select>
      <template #actions>
        <el-button text @click="onReset">重置</el-button>
        <el-button type="primary" :icon="Search" @click="onSearch">搜索</el-button>
      </template>
    </FilterBar>

    <DataTable
      :data="tableData"
      :loading="loading"
      :pagination="pagination"
      empty-text="还没有答卷记录"
      @page="onPage"
    >
      <el-table-column prop="id" label="答卷ID" width="100" />
      <el-table-column label="学生" min-width="160">
        <template #default="{ row }">学生 #{{ row.userId }}</template>
      </el-table-column>
      <el-table-column prop="examTitle" label="试卷" min-width="240" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="得分" width="120" align="right">
        <template #default="{ row }">
          <span :class="['score', row.userScore >= (passScoreOf(row)) ? 'pass' : (row.userScore > 0 ? 'fail' : 'zero')]">
            {{ row.userScore || 0 }} / {{ row.totalScore || 0 }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="startTime" label="开始时间" width="170">
        <template #default="{ row }">{{ fmt(row.startTime) }}</template>
      </el-table-column>
      <el-table-column prop="submitTime" label="提交时间" width="170">
        <template #default="{ row }">{{ fmt(row.submitTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="onView(row)">查看</el-button>
          <el-button v-if="row.status === 'SUBMITTED'" text type="warning" @click="onGrade(row)">批改</el-button>
        </template>
      </el-table-column>
    </DataTable>

    <!-- 答卷详情对话框 -->
    <el-dialog
      v-model="viewDialogVisible"
      :title="`答卷详情 #${currentRecord?.id || ''}`"
      width="780px"
      :close-on-click-modal="false"
    >
      <div v-if="currentRecord" class="record-summary">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="试卷">{{ currentRecord.examTitle }}</el-descriptions-item>
          <el-descriptions-item label="类型">
            <el-tag size="small" :type="currentRecord.examType === 'FORMAL' ? 'danger' : 'primary'">
              {{ currentRecord.examType === 'FORMAL' ? '正式考试' : '章节测试' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="statusType(currentRecord.status)">{{ statusLabel(currentRecord.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="得分">
            <strong :class="['score', currentRecord.userScore >= (currentRecord.totalScore || 0) * 0.6 ? 'pass' : 'fail']">
              {{ currentRecord.userScore || 0 }} / {{ currentRecord.totalScore || 0 }}
            </strong>
          </el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ fmt(currentRecord.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ fmt(currentRecord.submitTime) }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <div v-if="currentRecord?.answers" class="answer-list">
        <div v-for="(a, idx) in currentRecord.answers" :key="a.questionId" class="answer-item">
          <div class="answer-head">
            <span class="answer-no">第 {{ idx + 1 }} 题</span>
            <el-tag size="small">{{ typeLabel(a.type) }}</el-tag>
            <el-tag size="small" :type="a.correct === 1 ? 'success' : (a.correct === 0 ? 'danger' : 'warning')">
              {{ a.correct === 1 ? '正确' : (a.correct === 0 ? '错误' : '待批') }}
            </el-tag>
            <span class="answer-score">{{ a.score || 0 }} / {{ a.fullScore || 0 }} 分</span>
          </div>
          <div class="answer-stem">{{ a.stem }}</div>
          <div v-if="a.options" class="answer-options">
            <div v-for="(v, k) in parseOptions(a.options)" :key="k" class="opt">
              <span class="opt-key">{{ k }}.</span>{{ v }}
            </div>
          </div>
          <div class="answer-line">
            <span class="lbl">学生答案：</span>
            <span :class="a.correct === 1 ? 'good' : 'bad'">{{ a.userAnswer || '(空)' }}</span>
          </div>
          <div class="answer-line">
            <span class="lbl">正确答案：</span>
            <span class="good">{{ a.correctAnswer }}</span>
          </div>
          <div v-if="a.analysis" class="answer-analysis">解析：{{ a.analysis }}</div>
        </div>
      </div>

      <template #footer>
        <el-button @click="viewDialogVisible = false">关闭</el-button>
        <el-button v-if="currentRecord?.status === 'SUBMITTED'" type="primary" @click="onGrade(currentRecord)">
          去批改
        </el-button>
      </template>
    </el-dialog>

    <!-- 批改对话框 -->
    <el-dialog
      v-model="gradeDialogVisible"
      :title="`批改答卷 #${currentRecord?.id || ''}`"
      width="780px"
      :close-on-click-modal="false"
      @closed="resetGradeForm"
    >
      <div v-if="currentRecord" class="grade-list">
        <div v-for="a in essayAnswers" :key="a.questionId" class="grade-item">
          <div class="grade-head">
            <span class="answer-no">题 #{{ a.questionId }}</span>
            <el-tag size="small">简答</el-tag>
            <span class="answer-score">满分 {{ a.fullScore || 0 }} 分</span>
          </div>
          <div class="answer-stem">{{ a.stem }}</div>
          <div class="answer-line">
            <span class="lbl">学生答案：</span>{{ a.userAnswer || '(空)' }}
          </div>
          <div class="answer-line">
            <span class="lbl">参考答案：</span>{{ a.correctAnswer }}
          </div>
          <el-form-item label="给分" label-width="80px">
            <el-input-number v-model="gradeMap[a.questionId]" :min="0" :max="a.fullScore || 0" />
            <span class="grade-tip">分（0 ~ {{ a.fullScore || 0 }}）</span>
          </el-form-item>
        </div>
      </div>
      <template #footer>
        <el-button @click="gradeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="grading" @click="onSubmitGrade">提交批改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import DataTable from '@/components/DataTable.vue'
import { teacherExamApi } from '@/api/exam'
import { teacherPaperApi } from '@/api/exam'
import { courseApi } from '@/api/course'

const query = reactive({ current: 1, size: 10, examType: null, courseId: null, examId: null })
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = computed(() => ({ current: query.current, size: query.size, total: total.value }))

const myCourses = ref([])
const paperList = ref([])
const courseMap = computed(() => {
  const m = {}
  for (const c of myCourses.value) m[c.id] = c
  return m
})

const viewDialogVisible = ref(false)
const gradeDialogVisible = ref(false)
const currentRecord = ref(null)
const grading = ref(false)
const gradeMap = reactive({})

function paperValue(p) { return p.examType + ':' + p.id }
function paperLabel(p) { return `${p.examType === 'FORMAL' ? '[正式]' : '[章节]'} ${p.title}` }
function fmt(t) {
  if (!t) return '-'
  const d = new Date(t)
  if (isNaN(d.getTime())) return '-'
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function statusLabel(s) {
  return { ONGOING: '进行中', SUBMITTED: '待批改', GRADED: '已批改' }[s] || s
}
function statusType(s) {
  return { ONGOING: '', SUBMITTED: 'warning', GRADED: 'success' }[s] || 'info'
}
function typeLabel(t) { return { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', ESSAY: '简答' }[t] || t }

function parseOptions(json) {
  try { return JSON.parse(json) } catch (e) { return {} }
}

function passScoreOf(row) {
  // 简单用 60% 作为及格线
  return Math.ceil((row.totalScore || 0) * 0.6)
}

async function loadCourses() {
  try {
    const list = await courseApi.myCourses()
    myCourses.value = list || []
  } catch (e) { /* */ }
}

async function loadPapers(courseId) {
  if (!courseId) { paperList.value = []; return }
  try {
    const data = await teacherPaperApi.page({ current: 1, size: 200, courseId, examType: query.examType })
    paperList.value = data?.records || []
  } catch (e) { paperList.value = [] }
}

async function load() {
  if (!query.examId) { tableData.value = []; total.value = 0; return }
  const [examType, examId] = String(query.examId).split(':')
  loading.value = true
  try {
    const data = await teacherExamApi.classRecords({ examType, examId, current: query.current, size: query.size })
    tableData.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) { /* */ }
  finally { loading.value = false }
}

function onCourseChange() {
  query.examId = null
  loadPapers(query.courseId)
}
function onSearch() { query.current = 1; load() }
function onReset() {
  query.examType = null; query.courseId = null; query.examId = null
  paperList.value = []
  onSearch()
}
function onPage(p) { query.current = p.current; query.size = p.size; load() }

async function onView(row) {
  try {
    const detail = await teacherExamApi.record(row.id)
    currentRecord.value = detail
    viewDialogVisible.value = true
  } catch (e) { /* */ }
}

const essayAnswers = computed(() => (currentRecord.value?.answers || []).filter((a) => a.type === 'ESSAY'))

function onGrade(row) {
  currentRecord.value = row
  // 重新拉详情，确保 answers 全
  teacherExamApi.record(row.id).then((detail) => {
    currentRecord.value = detail
    resetGradeForm()
    gradeDialogVisible.value = true
  })
}

function resetGradeForm() {
  for (const k of Object.keys(gradeMap)) delete gradeMap[k]
}

async function onSubmitGrade() {
  const grades = essayAnswers.value.map((a) => ({
    questionId: a.questionId,
    userAnswer: String(gradeMap[a.questionId] || 0)
  }))
  grading.value = true
  try {
    const updated = await teacherExamApi.grade(currentRecord.value.id, grades)
    ElMessage.success('已批改')
    gradeDialogVisible.value = false
    currentRecord.value = updated
    await load()
  } catch (e) { /* */ }
  finally { grading.value = false }
}

watch(() => query.examType, () => {
  if (query.courseId) loadPapers(query.courseId)
})

onMounted(async () => {
  await loadCourses()
})
</script>

<style lang="scss" scoped>
.mono {
  font-family: $font-family-mono;
}
.score {
  font-family: $font-family-mono;
  font-weight: $font-weight-semibold;
  &.pass { color: $color-success; }
  &.fail { color: $color-danger; }
  &.zero { color: $color-text-tertiary; }
}

.record-summary {
  margin-bottom: $space-3;
}

.answer-list, .grade-list {
  max-height: 60vh;
  overflow-y: auto;
}
.answer-item, .grade-item {
  border: 1px solid $color-border-base;
  border-radius: $radius-sm;
  padding: $space-3;
  margin-bottom: $space-3;
  background: $color-bg-page;
}
.answer-head, .grade-head {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-2;
}
.answer-no {
  font-weight: $font-weight-semibold;
  color: $color-primary;
}
.answer-score {
  margin-left: auto;
  font-family: $font-family-mono;
  font-size: $font-size-sm;
  color: $color-text-secondary;
}
.answer-stem {
  font-size: $font-size-base;
  color: $color-text-primary;
  line-height: 1.6;
  margin-bottom: $space-2;
}
.answer-options {
  margin-bottom: $space-2;
  padding-left: $space-3;
}
.opt {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  line-height: 1.8;
}
.opt-key {
  display: inline-block;
  width: 24px;
  color: $color-text-tertiary;
}
.answer-line {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin-bottom: $space-1;
  .lbl {
    color: $color-text-tertiary;
    margin-right: $space-1;
  }
  .good { color: $color-success; font-weight: $font-weight-medium; }
  .bad { color: $color-danger; font-weight: $font-weight-medium; }
}
.answer-analysis {
  margin-top: $space-2;
  padding: $space-2;
  background: $color-bg-card;
  border-radius: $radius-sm;
  font-size: $font-size-sm;
  color: $color-text-secondary;
}
.grade-tip {
  margin-left: $space-2;
  font-size: $font-size-xs;
  color: $color-text-tertiary;
}
</style>