<template>
  <div>
    <PageHeader title="课程管理" subtitle="管理课程（新增、上下架、编辑）">
      <el-button type="primary" :icon="Plus" @click="onAdd">新建课程</el-button>
    </PageHeader>

    <FilterBar>
      <el-input
        v-model="query.keyword"
        placeholder="搜索课程名"
        clearable
        style="width: 240px"
        :prefix-icon="Search"
        @keyup.enter="onSearch"
        @clear="onSearch"
      />
      <el-cascader
        v-model="categoryCascader"
        :options="categoryOptions"
        :props="{ value: 'id', label: 'name', children: 'children', checkStrictly: true, emitPath: false }"
        placeholder="全部分类"
        clearable
        style="width: 220px"
        @change="onSearch"
      />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 140px" @change="onSearch">
        <el-option :value="0" label="下架" />
        <el-option :value="1" label="已上架" />
        <el-option :value="2" label="审核中" />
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
      empty-text="还没有课程，点击右上角新建吧"
      @page="onPage"
    >
      <el-table-column label="课程" min-width="280">
        <template #default="{ row }">
          <div class="course-cell">
            <el-image
              :src="row.cover || `https://picsum.photos/seed/c${row.id}/80/48`"
              :preview-src-list="row.cover ? [row.cover] : []"
              fit="cover"
              class="course-thumb"
            />
            <div class="course-info">
              <div class="course-title">{{ row.title }}</div>
              <div class="course-desc">{{ row.description || '暂无简介' }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="categoryName" label="分类" width="140" />
      <el-table-column prop="teacherName" label="教师" width="120" />
      <el-table-column prop="chapterCount" label="章节" width="80" align="right">
        <template #default="{ row }"><span class="mono">{{ row.chapterCount }}</span></template>
      </el-table-column>
      <el-table-column prop="enrollCount" label="选课" width="80" align="right">
        <template #default="{ row }"><span class="mono">{{ row.enrollCount }}</span></template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" effect="plain" size="small">
            {{ row.statusName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="goDetail(row)">详情</el-button>
          <el-button text type="primary" @click="onEdit(row)">编辑</el-button>
          <el-dropdown @command="(c) => onCommand(c, row)">
            <el-button text type="primary">更多<el-icon><ArrowDown /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-if="row.status !== 1" command="up">上架</el-dropdown-item>
                <el-dropdown-item v-if="row.status !== 0" command="down">下架</el-dropdown-item>
                <el-dropdown-item command="audit" v-if="row.status !== 2">设为审核中</el-dropdown-item>
                <el-dropdown-item command="delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </DataTable>

    <!-- 新增 / 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新建课程' : '编辑课程'"
      width="540px"
      @closed="onDialogClosed"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="课程名" prop="title">
          <el-input v-model="form.title" placeholder="请输入课程名" maxlength="80" show-word-limit />
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-cascader
            v-model="categoryCascader"
            :options="categoryOptions"
            :props="{ value: 'id', label: 'name', children: 'children', checkStrictly: true, emitPath: false }"
            placeholder="选择分类"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="课程简介" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="封面" prop="cover">
          <el-input v-model="form.cover" placeholder="封面 URL（可空）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="onSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, ArrowDown } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import DataTable from '@/components/DataTable.vue'
import { courseApi, categoryApi } from '@/api/course'

const route = useRoute()
const router = useRouter()

const query = reactive({ keyword: '', categoryId: null, status: null, current: 1, size: 10 })
const categoryCascader = ref(null)
const categoryOptions = ref([])
const tableData = ref([])
const pagination = ref({ current: 1, size: 10, total: 0 })
const loading = ref(false)

const dialogVisible = ref(false)
const dialogMode = ref('add')
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, title: '', description: '', cover: '' })
const rules = {
  title: [{ required: true, message: '请输入课程名', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }]
}

watch(categoryCascader, (v) => { form.categoryId = v })

async function loadCategories() {
  categoryOptions.value = await categoryApi.tree()
}

async function loadData() {
  loading.value = true
  try {
    const res = await courseApi.page(query)
    tableData.value = res.records
    pagination.value = { current: res.current, size: res.size, total: res.total }
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.categoryId = categoryCascader.value || null
  query.current = 1
  loadData()
}

function onReset() {
  query.keyword = ''
  query.categoryId = null
  query.status = null
  categoryCascader.value = null
  query.current = 1
  loadData()
}

function onPage({ current, size }) {
  query.current = current
  query.size = size
  loadData()
}

function onAdd() {
  dialogMode.value = 'add'
  Object.assign(form, { id: null, title: '', description: '', cover: '' })
  categoryCascader.value = null
  dialogVisible.value = true
}

function onEdit(row) {
  dialogMode.value = 'edit'
  Object.assign(form, { id: row.id, title: row.title, description: row.description, cover: row.cover })
  categoryCascader.value = row.categoryId
  dialogVisible.value = true
}

async function onSubmit() {
  await formRef.value.validate()
  if (!form.categoryId && !categoryCascader.value) {
    ElMessage.warning('请选择分类')
    return
  }
  form.categoryId = categoryCascader.value || form.categoryId
  submitting.value = true
  try {
    if (dialogMode.value === 'add') {
      await courseApi.add({ ...form, categoryId: categoryCascader.value })
      ElMessage.success('新建成功')
    } else {
      await courseApi.update({ id: form.id, title: form.title, description: form.description, cover: form.cover, categoryId: categoryCascader.value })
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    // 错误已弹
  } finally {
    submitting.value = false
  }
}

async function onCommand(cmd, row) {
  if (cmd === 'delete') {
    try {
      await ElMessageBox.confirm(`确定要删除「${row.title}」吗？章节与视频/课件也会被删除。`, '提示', { type: 'warning' })
    } catch (e) { return }
    await courseApi.remove(row.id)
    ElMessage.success('删除成功')
    loadData()
  } else if (cmd === 'up') {
    await courseApi.changeStatus(row.id, 1)
    ElMessage.success('已上架')
    loadData()
  } else if (cmd === 'down') {
    await courseApi.changeStatus(row.id, 0)
    ElMessage.success('已下架')
    loadData()
  } else if (cmd === 'audit') {
    await courseApi.changeStatus(row.id, 2)
    ElMessage.success('已设为审核中')
    loadData()
  }
}

function goDetail(row) {
  router.push(`/teacher/course/${row.id}`)
}

function statusType(status) {
  if (status === 1) return 'success'
  if (status === 0) return 'danger'
  if (status === 2) return 'warning'
  return 'info'
}

onMounted(async () => {
  await loadCategories()
  // 接受 query 预填（从分类管理跳转过来时）
  if (route.query.categoryId) {
    query.categoryId = Number(route.query.categoryId)
    categoryCascader.value = Number(route.query.categoryId)
  }
  if (route.query.status) {
    query.status = Number(route.query.status)
  }
  loadData()
})
</script>

<style lang="scss" scoped>
.course-cell {
  display: flex;
  align-items: center;
  gap: $space-3;
  padding: $space-1 0;
}
.course-thumb {
  width: 80px;
  height: 48px;
  border-radius: $radius-sm;
  background: $color-bg-hover;
  flex-shrink: 0;
}
.course-info {
  min-width: 0;
  flex: 1;
}
.course-title {
  font-size: $font-size-base;
  font-weight: $font-weight-medium;
  color: $color-text-primary;
  line-height: $line-height-tight;
  margin-bottom: $space-1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.course-desc {
  font-size: $font-size-xs;
  color: $color-text-secondary;
  line-height: $line-height-tight;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 320px;
}
</style>
