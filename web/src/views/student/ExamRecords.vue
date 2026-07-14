<template>
  <div>
    <PageHeader title="我的考试" subtitle="历史答卷与成绩明细">
      <el-button :icon="Position" @click="$router.push('/exam')">考试中心</el-button>
    </PageHeader>

    <FilterBar>
      <el-input v-model="query.keyword" placeholder="搜索试卷名" clearable style="width: 220px"
        :prefix-icon="Search" @keyup.enter="onSearch" @clear="onSearch" />
      <template #actions>
        <el-button text @click="onReset">重置</el-button>
        <el-button type="primary" :icon="Search" @click="onSearch">搜索</el-button>
      </template>
    </FilterBar>

    <DataTable
      :data="filtered"
      :pagination="pagination"
      empty-text="还没有考试记录"
      @page="onPage"
    >
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="examTitle" label="试卷" min-width="240" show-overflow-tooltip />
      <el-table-column label="类型" width="110">
        <template #default="{ row }">
          <el-tag :type="row.examType === 'FORMAL' ? 'danger' : 'primary'" size="small">
            {{ row.examType === 'FORMAL' ? '正式考试' : '章节测试' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="得分" width="140" align="right">
        <template #default="{ row }">
          <span :class="['score', scoreClass(row)]">
            {{ row.userScore || 0 }} / {{ row.totalScore || 0 }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="submitTime" label="提交时间" width="170">
        <template #default="{ row }">{{ fmt(row.submitTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="onView(row)">查看明细</el-button>
        </template>
      </el-table-column>
    </DataTable>

    <!-- 详情对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="`成绩明细 - ${currentRecord?.examTitle || ''}`"
      width="780px"
      :close-on-click-modal="false"
    >
      <div v-if="currentRecord" class="record-summary">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="总分">
            <strong :class="['score', scoreClass(currentRecord)]">
              {{ currentRecord.userScore || 0 }} / {{ currentRecord.totalScore || 0 }}
            </strong>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(currentRecord.status)" size="small">{{ statusLabel(currentRecord.status) }}</el-tag>
          </el-descriptions-item>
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
            <span class="lbl">我的答案：</span>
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
        <el-button @click="dialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Search, Position } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import DataTable from '@/components/DataTable.vue'
import { studentExamApi } from '@/api/exam'

const route = useRoute()
const query = reactive({ current: 1, size: 10, keyword: '' })
const tableData = ref([])
const total = ref(0)
const pagination = computed(() => ({ current: query.current, size: query.size, total: total.value }))

const dialogVisible = ref(false)
const currentRecord = ref(null)

const filtered = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return tableData.value
  return tableData.value.filter((r) => (r.examTitle || '').toLowerCase().includes(kw))
})

function statusLabel(s) {
  return { ONGOING: '进行中', SUBMITTED: '待批改', GRADED: '已批改' }[s] || s
}
function statusType(s) {
  return { ONGOING: '', SUBMITTED: 'warning', GRADED: 'success' }[s] || 'info'
}
function typeLabel(t) { return { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', ESSAY: '简答' }[t] || t }

function fmt(t) {
  if (!t) return '-'
  const d = new Date(t)
  if (isNaN(d.getTime())) return '-'
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function scoreClass(r) {
  if (!r || !r.totalScore) return 'zero'
  const pct = (r.userScore || 0) / r.totalScore
  if (pct >= 0.6) return 'pass'
  if (pct > 0) return 'fail'
  return 'zero'
}

function parseOptions(json) {
  try { return JSON.parse(json) } catch (e) { return {} }
}

async function load() {
  try {
    const data = await studentExamApi.records({ current: query.current, size: query.size })
    tableData.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) { /* */ }
}

function onSearch() { query.current = 1 }
function onReset() { query.keyword = ''; query.current = 1 }
function onPage(p) { query.current = p.current; query.size = p.size; load() }

async function onView(row) {
  try {
    const detail = await studentExamApi.record(row.id)
    currentRecord.value = detail
    dialogVisible.value = true
  } catch (e) { /* */ }
}

onMounted(async () => {
  await load()
  // 高亮跳转
  const hid = route.query.highlight
  if (hid) {
    const target = tableData.value.find((r) => String(r.id) === String(hid))
    if (target) {
      onView(target)
    }
  }
})
</script>

<style lang="scss" scoped>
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

.answer-list {
  max-height: 60vh;
  overflow-y: auto;
}
.answer-item {
  border: 1px solid $color-border-base;
  border-radius: $radius-sm;
  padding: $space-3;
  margin-bottom: $space-3;
  background: $color-bg-page;
}
.answer-head {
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
</style>