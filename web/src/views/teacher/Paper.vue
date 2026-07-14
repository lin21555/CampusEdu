<template>
  <div>
    <PageHeader title="试卷管理" subtitle="章节测试与正式考试，关联题库选题">
      <el-button type="primary" :icon="Plus" @click="onAdd">新建试卷</el-button>
    </PageHeader>

    <FilterBar>
      <el-select v-model="query.examType" placeholder="类型" clearable style="width: 140px" @change="onSearch">
        <el-option value="CHAPTER" label="章节测试" />
        <el-option value="FORMAL" label="正式考试" />
      </el-select>
      <el-select v-model="query.courseId" placeholder="选择课程" clearable style="width: 220px" @change="onSearch">
        <el-option v-for="c in myCourses" :key="c.id" :value="c.id" :label="c.title" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="搜索试卷标题" clearable style="width: 220px"
        :prefix-icon="Search" @keyup.enter="onSearch" @clear="onSearch" />
      <template #actions>
        <el-button text @click="onReset">重置</el-button>
        <el-button type="primary" :icon="Search" @click="onSearch">搜索</el-button>
      </template>
    </FilterBar>

    <DataTable
      :data="tableData"
      :loading="loading"
      :pagination="pagination"
      empty-text="还没有试卷"
      @page="onPage"
    >
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="examType" label="类型" width="110">
        <template #default="{ row }">
          <el-tag :type="row.examType === 'FORMAL' ? 'danger' : 'primary'" size="small">
            {{ row.examType === 'FORMAL' ? '正式考试' : '章节测试' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="试卷标题" min-width="240" show-overflow-tooltip />
      <el-table-column label="课程" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ courseTitle(row.courseId) }}</template>
      </el-table-column>
      <el-table-column prop="durationMin" label="时长" width="100" align="right">
        <template #default="{ row }"><span class="mono">{{ row.durationMin || '-' }} 分钟</span></template>
      </el-table-column>
      <el-table-column prop="totalScore" label="总分" width="80" align="right">
        <template #default="{ row }"><span class="mono">{{ row.totalScore || 0 }}</span></template>
      </el-table-column>
      <el-table-column prop="passScore" label="及格" width="80" align="right">
        <template #default="{ row }"><span class="mono">{{ row.passScore || 60 }}</span></template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="onEdit(row)">编辑</el-button>
          <el-button text type="danger" @click="confirmDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑试卷' : '新建试卷'"
      width="900px"
      :close-on-click-modal="false"
      @closed="onDialogClosed"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="试卷类型" prop="examType">
              <el-radio-group v-model="form.examType">
                <el-radio-button value="CHAPTER">章节测试</el-radio-button>
                <el-radio-button value="FORMAL">正式考试</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属课程" prop="courseId">
              <el-select v-model="form.courseId" placeholder="选择课程" style="width: 100%" @change="onCourseChange">
                <el-option v-for="c in myCourses" :key="c.id" :value="c.id" :label="c.title" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12" v-if="form.examType === 'CHAPTER'">
            <el-form-item label="关联章节" prop="chapterId">
              <el-tree-select
                v-model="form.chapterId"
                :data="chapterTreeData"
                :props="{ value: 'id', label: 'title', children: 'children' }"
                placeholder="选择章节"
                check-strictly
                clearable
                style="width: 100%"
                :disabled="!form.courseId"
              />
            </el-form-item>
          </el-col>
          <el-col :span="form.examType === 'CHAPTER' ? 12 : 24">
            <el-form-item label="试卷标题" prop="title">
              <el-input v-model="form.title" placeholder="试卷标题" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="时长(分钟)">
              <el-input-number v-model="form.durationMin" :min="5" :max="600" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="及格分">
              <el-input-number v-model="form.passScore" :min="0" :max="1000" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-switch v-model="form.statusBool" :active-value="1" :inactive-value="0"
                active-text="启用" inactive-text="停用" inline-prompt />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16" v-if="form.examType === 'FORMAL'">
          <el-col :span="12">
            <el-form-item label="开始时间">
              <el-date-picker v-model="form.startTime" type="datetime" placeholder="开始时间"
                value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间">
              <el-date-picker v-model="form.endTime" type="datetime" placeholder="结束时间"
                value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="选题" prop="questionIds">
          <div class="picker-toolbar">
            <el-input v-model="qPicker.keyword" placeholder="按题干搜索（可选）" clearable
              style="width: 220px" :prefix-icon="Search" />
            <el-select v-model="qPicker.type" placeholder="题型" clearable style="width: 120px">
              <el-option value="SINGLE" label="单选" />
              <el-option value="MULTI" label="多选" />
              <el-option value="JUDGE" label="判断" />
              <el-option value="ESSAY" label="简答" />
            </el-select>
            <el-button :icon="Refresh" @click="loadQuestionBank">刷新题库</el-button>
            <span class="picker-summary">
              已选 <strong>{{ form.questionIds.length }}</strong> 题，总分 <strong>{{ computedTotalScore }}</strong>
            </span>
          </div>
          <el-table
            ref="bankTableRef"
            :data="bankList"
            height="320"
            border
            stripe
            @selection-change="onBankSelectionChange"
            empty-text="请先选择课程"
          >
            <el-table-column type="selection" width="50" />
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column label="题型" width="80">
              <template #default="{ row }">
                <el-tag size="small">{{ typeLabel(row.type) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="stem" label="题干" min-width="260" show-overflow-tooltip />
            <el-table-column prop="score" label="分值" width="70" align="right">
              <template #default="{ row }"><span class="mono">{{ row.score }}</span></template>
            </el-table-column>
            <el-table-column label="难度" width="70">
              <template #default="{ row }">
                <span :class="['diff', `diff-${row.difficulty}`]">{{ diffLabel(row.difficulty) }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import DataTable from '@/components/DataTable.vue'
import { teacherPaperApi, teacherQuestionApi } from '@/api/exam'
import { courseApi } from '@/api/course'

const query = reactive({ current: 1, size: 10, examType: null, courseId: null, keyword: '' })
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = computed(() => ({ current: query.current, size: query.size, total: total.value }))

const myCourses = ref([])
const courseMap = computed(() => {
  const m = {}
  for (const c of myCourses.value) m[c.id] = c.title
  return m
})
function courseTitle(id) { return courseMap.value[id] || '-' }

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const bankTableRef = ref(null)
const form = reactive({
  id: null,
  examType: 'CHAPTER',
  courseId: null,
  chapterId: null,
  title: '',
  durationMin: 30,
  passScore: 60,
  totalScore: 0,
  statusBool: 1,
  startTime: null,
  endTime: null,
  questionIds: []
})

const chapterTreeData = ref([])

const bankList = ref([])
const qPicker = reactive({ keyword: '', type: null })

const computedTotalScore = computed(() => {
  const map = new Map()
  for (const q of bankList.value) map.set(q.id, q.score || 0)
  return form.questionIds.reduce((s, id) => s + (map.get(id) || 0), 0)
})

const rules = {
  examType: [{ required: true, message: '请选择试卷类型', trigger: 'change' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  chapterId: [{
    validator: (rule, value, cb) => {
      if (form.examType === 'CHAPTER' && !value) cb(new Error('章节测试必须选择章节'))
      else cb()
    },
    trigger: 'change'
  }],
  title: [{ required: true, message: '请输入试卷标题', trigger: 'blur' }],
  questionIds: [{
    validator: (rule, value, cb) => {
      if (!value || value.length === 0) cb(new Error('请至少选题 1 道'))
      else cb()
    },
    trigger: 'change'
  }]
}

function typeLabel(t) { return { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', ESSAY: '简答' }[t] || t }
function diffLabel(d) { return ['-', '易', '中', '难'][d || 1] }

async function loadCourses() {
  try {
    const list = await courseApi.myCourses()
    myCourses.value = list || []
  } catch (e) { /* */ }
}

async function load() {
  loading.value = true
  try {
    const data = await teacherPaperApi.page(query)
    tableData.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) { /* */ }
  finally { loading.value = false }
}

function onSearch() { query.current = 1; load() }
function onReset() { query.examType = null; query.courseId = null; query.keyword = ''; onSearch() }
function onPage(p) { query.current = p.current; query.size = p.size; load() }

function resetForm() {
  Object.assign(form, {
    id: null,
    examType: 'CHAPTER',
    courseId: null,
    chapterId: null,
    title: '',
    durationMin: 30,
    passScore: 60,
    totalScore: 0,
    statusBool: 1,
    startTime: null,
    endTime: null,
    questionIds: []
  })
  bankList.value = []
  qPicker.keyword = ''
  qPicker.type = null
  chapterTreeData.value = []
}

function onAdd() {
  resetForm()
  dialogVisible.value = true
}

async function onEdit(row) {
  resetForm()
  const detail = await teacherPaperApi.detail(row.examType, row.id)
  Object.assign(form, {
    id: detail.id,
    examType: detail.examType,
    courseId: detail.courseId,
    chapterId: detail.chapterId,
    title: detail.title,
    durationMin: detail.durationMin,
    passScore: detail.passScore,
    totalScore: detail.totalScore,
    statusBool: detail.status == null ? 1 : detail.status,
    startTime: detail.startTime,
    endTime: detail.endTime
  })
  form.questionIds = (detail.questions || []).map((q) => q.id)
  await onCourseChange()
  // 等待题目加载完毕后勾选
  await nextTick()
  bankList.value.forEach((q) => {
    if (form.questionIds.includes(q.id)) {
      bankTableRef.value?.toggleRowSelection(q, true)
    }
  })
  dialogVisible.value = true
}

async function onCourseChange() {
  form.chapterId = null
  chapterTreeData.value = []
  bankList.value = []
  form.questionIds = []
  if (!form.courseId) return
  // 加载章节树
  try {
    const tree = await courseApi.chapterTree(form.courseId)
    chapterTreeData.value = normalizeChapter(tree)
  } catch (e) { /* */ }
  await loadQuestionBank()
}

function normalizeChapter(list) {
  if (!list) return []
  return list.map((n) => ({
    id: n.id,
    title: n.title,
    children: n.children ? normalizeChapter(n.children) : undefined
  }))
}

async function loadQuestionBank() {
  if (!form.courseId) {
    bankList.value = []
    return
  }
  try {
    const data = await teacherQuestionApi.page({
      current: 1, size: 200, courseId: form.courseId,
      type: qPicker.type || undefined, keyword: qPicker.keyword || undefined
    })
    bankList.value = data?.records || []
  } catch (e) { bankList.value = [] }
}

function onBankSelectionChange(sel) {
  form.questionIds = sel.map((q) => q.id)
}

watch(() => [qPicker.keyword, qPicker.type], () => {
  loadQuestionBank()
})

async function onSave() {
  await formRef.value.validate()
  const payload = {
    id: form.id,
    examType: form.examType,
    courseId: form.courseId,
    chapterId: form.examType === 'CHAPTER' ? form.chapterId : null,
    title: form.title,
    durationMin: form.durationMin,
    passScore: form.passScore,
    totalScore: computedTotalScore.value,
    status: form.statusBool,
    startTime: form.examType === 'FORMAL' ? form.startTime : null,
    endTime: form.examType === 'FORMAL' ? form.endTime : null,
    questionIds: form.questionIds
  }
  saving.value = true
  try {
    await teacherPaperApi.save(payload)
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } catch (e) { /* */ }
  finally { saving.value = false }
}

async function confirmDelete(row) {
  try { await ElMessageBox.confirm(`确定删除试卷「${row.title}」？`, '提示', { type: 'warning' }) } catch (e) { return }
  try {
    await teacherPaperApi.remove(row.examType, row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) { /* */ }
}

function onDialogClosed() {
  formRef.value?.resetFields()
}

onMounted(async () => {
  await loadCourses()
  await load()
})
</script>

<style lang="scss" scoped>
.mono {
  font-family: $font-family-mono;
}
.diff-1 { color: $color-success; }
.diff-2 { color: $color-warning; }
.diff-3 { color: $color-danger; }

.picker-toolbar {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-2;
}
.picker-summary {
  margin-left: auto;
  font-size: $font-size-sm;
  color: $color-text-secondary;
  strong {
    color: $color-primary;
    margin: 0 4px;
    font-weight: $font-weight-semibold;
  }
}
</style>