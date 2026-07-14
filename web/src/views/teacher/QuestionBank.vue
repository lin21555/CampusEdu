<template>
  <div>
    <PageHeader title="题库管理" subtitle="维护课程题库（单选 / 多选 / 判断 / 简答）">
      <el-button type="primary" :icon="Plus" @click="onAdd">新建题目</el-button>
    </PageHeader>

    <FilterBar>
      <el-select v-model="query.courseId" placeholder="选择课程" clearable style="width: 220px" @change="onSearch">
        <el-option v-for="c in myCourses" :key="c.id" :value="c.id" :label="c.title" />
      </el-select>
      <el-select v-model="query.type" placeholder="题型" clearable style="width: 140px" @change="onSearch">
        <el-option value="SINGLE" label="单选" />
        <el-option value="MULTI" label="多选" />
        <el-option value="JUDGE" label="判断" />
        <el-option value="ESSAY" label="简答" />
      </el-select>
      <el-select v-model="query.difficulty" placeholder="难度" clearable style="width: 120px" @change="onSearch">
        <el-option :value="1" label="易" />
        <el-option :value="2" label="中" />
        <el-option :value="3" label="难" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="搜索题干" clearable style="width: 220px"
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
      empty-text="还没有题目"
      @page="onPage"
    >
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="type" label="题型" width="100">
        <template #default="{ row }">
          <el-tag :type="typeColor(row.type)" size="small">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="difficulty" label="难度" width="80">
        <template #default="{ row }">
          <span :class="['diff', `diff-${row.difficulty}`]">{{ diffLabel(row.difficulty) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="stem" label="题干" min-width="320" show-overflow-tooltip />
      <el-table-column prop="score" label="分值" width="80" align="right">
        <template #default="{ row }"><span class="mono">{{ row.score }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="onEdit(row)">编辑</el-button>
          <el-button text type="danger" @click="confirmDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑题目' : '新建题目'"
      width="720px"
      :close-on-click-modal="false"
      @closed="onDialogClosed"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="form.courseId" placeholder="选择课程" style="width: 100%">
            <el-option v-for="c in myCourses" :key="c.id" :value="c.id" :label="c.title" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio-button value="SINGLE">单选</el-radio-button>
            <el-radio-button value="MULTI">多选</el-radio-button>
            <el-radio-button value="JUDGE">判断</el-radio-button>
            <el-radio-button value="ESSAY">简答</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="难度">
          <el-rate v-model="form.difficulty" :max="3" />
        </el-form-item>
        <el-form-item label="题干" prop="stem">
          <el-input v-model="form.stem" type="textarea" :rows="3" placeholder="输入题干" />
        </el-form-item>
        <el-form-item v-if="needsOptions" label="选项">
          <div class="option-row" v-for="(opt, idx) in optionList" :key="idx">
            <span class="option-letter">{{ String.fromCharCode(65 + idx) }}.</span>
            <el-input v-model="optionList[idx]" :placeholder="`选项 ${String.fromCharCode(65 + idx)}`" />
            <el-button v-if="optionList.length > 2" text type="danger" :icon="Delete" @click="optionList.splice(idx, 1)" />
          </div>
          <el-button v-if="optionList.length < 8" size="small" :icon="Plus" @click="optionList.push('')">添加选项</el-button>
        </el-form-item>
        <el-form-item label="正确答案" prop="answer">
          <template v-if="form.type === 'SINGLE'">
            <el-radio-group v-model="form.answer">
              <el-radio v-for="(_, idx) in optionList" :key="idx" :value="String.fromCharCode(65 + idx)">
                {{ String.fromCharCode(65 + idx) }}
              </el-radio>
            </el-radio-group>
          </template>
          <template v-else-if="form.type === 'MULTI'">
            <el-checkbox-group v-model="multiAnswer">
              <el-checkbox v-for="(_, idx) in optionList" :key="idx" :value="String.fromCharCode(65 + idx)">
                {{ String.fromCharCode(65 + idx) }}
              </el-checkbox>
            </el-checkbox-group>
          </template>
          <template v-else-if="form.type === 'JUDGE'">
            <el-radio-group v-model="form.answer">
              <el-radio value="true">正确</el-radio>
              <el-radio value="false">错误</el-radio>
            </el-radio-group>
          </template>
          <template v-else>
            <el-input v-model="form.answer" type="textarea" :rows="2" placeholder="参考答案（多个关键词用 | 分隔）" />
          </template>
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="form.analysis" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
        <el-form-item label="分值">
          <el-input-number v-model="form.score" :min="1" :max="100" />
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
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Delete } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import DataTable from '@/components/DataTable.vue'
import { teacherQuestionApi } from '@/api/exam'
import { courseApi } from '@/api/course'

const query = reactive({ current: 1, size: 10, courseId: null, type: null, difficulty: null, keyword: '' })
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = computed(() => ({ current: query.current, size: query.size, total: total.value }))

const myCourses = ref([])

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, courseId: null, type: 'SINGLE', difficulty: 1, stem: '', options: null, answer: '', analysis: '', score: 5 })
const optionList = ref(['', '', '', ''])
const multiAnswer = ref([])

const needsOptions = computed(() => form.type === 'SINGLE' || form.type === 'MULTI')

const rules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  stem: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  answer: [{ required: true, message: '请填写答案', trigger: 'change' }]
}

function typeColor(t) {
  return { SINGLE: 'primary', MULTI: 'success', JUDGE: 'warning', ESSAY: 'info' }[t] || ''
}
function typeLabel(t) {
  return { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', ESSAY: '简答' }[t] || t
}
function diffLabel(d) {
  return ['-', '易', '中', '难'][d || 1]
}

async function loadCourses() {
  try {
    const list = await courseApi.myCourses()
    myCourses.value = list || []
  } catch (e) { /* */ }
}

async function load() {
  loading.value = true
  try {
    const data = await teacherQuestionApi.page(query)
    tableData.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) { /* */ }
  finally { loading.value = false }
}

function onSearch() { query.current = 1; load() }
function onReset() {
  query.courseId = null; query.type = null; query.difficulty = null; query.keyword = ''
  onSearch()
}
function onPage(p) { query.current = p.current; query.size = p.size; load() }

function onAdd() {
  resetForm()
  dialogVisible.value = true
}
function onEdit(row) {
  resetForm()
  Object.assign(form, row)
  if (row.options) {
    try {
      const obj = JSON.parse(row.options)
      optionList.value = Object.values(obj)
    } catch (e) { optionList.value = ['', '', '', ''] }
  }
  if (row.type === 'MULTI' && row.answer) {
    multiAnswer.value = row.answer.split('')
  }
  dialogVisible.value = true
}

function resetForm() {
  Object.assign(form, { id: null, courseId: null, type: 'SINGLE', difficulty: 1, stem: '', options: null, answer: '', analysis: '', score: 5 })
  optionList.value = ['', '', '', '']
  multiAnswer.value = []
}

async function onSave() {
  await formRef.value.validate()
  // 序列化选项
  if (needsOptions.value) {
    const opts = {}
    optionList.value.forEach((v, i) => { if (v && v.trim()) opts[String.fromCharCode(65 + i)] = v.trim() })
    form.options = JSON.stringify(opts)
  } else {
    form.options = null
  }
  if (form.type === 'MULTI') {
    form.answer = (multiAnswer.value || []).sort().join('')
  }
  saving.value = true
  try {
    await teacherQuestionApi.save(form)
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } catch (e) { /* */ }
  finally { saving.value = false }
}

async function confirmDelete(row) {
  try { await ElMessageBox.confirm(`确定删除该题？`, '提示', { type: 'warning' }) } catch (e) { return }
  try {
    await teacherQuestionApi.remove(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) { /* */ }
}

function onDialogClosed() {
  formRef.value?.resetFields()
}

watch(() => form.type, (t) => {
  if (t === 'JUDGE' && form.answer !== 'true' && form.answer !== 'false') form.answer = ''
  if (t === 'SINGLE' || t === 'MULTI') optionList.value = optionList.value.length >= 2 ? optionList.value : ['', '', '', '']
})

onMounted(async () => {
  await loadCourses()
  await load()
})
</script>

<style lang="scss" scoped>
.option-row {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-2;
}
.option-letter {
  font-weight: $font-weight-medium;
  color: $color-text-secondary;
  width: 20px;
}
.diff-1 { color: $color-success; }
.diff-2 { color: $color-warning; }
.diff-3 { color: $color-danger; }
</style>