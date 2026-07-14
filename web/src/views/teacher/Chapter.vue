<template>
  <div>
    <PageHeader
      title="章节管理"
      subtitle="按课程组织章节结构（最多 2 级）"
      :breadcrumb="[{ title: '课程管理', to: '/teacher/courses' }, { title: '章节管理' }]"
    />

    <div class="chapter-layout">
      <!-- 左侧课程选择 -->
      <el-card class="course-pane" shadow="never">
        <template #header>
          <div class="card-header">我的课程</div>
        </template>
        <el-input
          v-model="courseKeyword"
          placeholder="搜索课程名"
          clearable
          size="small"
          :prefix-icon="Search"
          @input="onFilterCourses"
          style="margin-bottom: $space-3"
        />
        <el-skeleton v-if="coursesLoading" :rows="4" animated />
        <el-empty v-else-if="filteredCourses.length === 0" description="暂无课程" :image-size="60" />
        <div v-else class="course-list">
          <div
            v-for="c in filteredCourses"
            :key="c.id"
            class="course-item"
            :class="{ active: c.id === currentCourseId }"
            @click="selectCourse(c)"
          >
            <div class="course-item-title">{{ c.title }}</div>
            <div class="course-item-meta">
              <span>{{ c.categoryName }}</span>
              <span>{{ c.chapterCount }} 章</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 右侧章节树 -->
      <el-card class="chapter-pane" shadow="never">
        <template #header>
          <div class="card-header-row">
            <span>
              {{ currentCourse?.title || '章节' }}
              <span v-if="currentCourse" class="course-tag">#{{ currentCourse.id }}</span>
            </span>
            <el-button
              type="primary"
              size="small"
              :icon="Plus"
              :disabled="!currentCourseId"
              @click="onAddChapter(null)"
            >
              新增顶级章节
            </el-button>
          </div>
        </template>

        <el-skeleton v-if="treeLoading" :rows="6" animated />

        <el-empty
          v-else-if="!currentCourseId"
          description="请先在左侧选择一门课程"
          :image-size="80"
        />

        <el-empty
          v-else-if="chapterTree.length === 0"
          description="还没有章节，点击右上角新增"
          :image-size="80"
        />

        <el-tree
          v-else
          :data="chapterTree"
          :props="{ label: 'title', children: 'children' }"
          node-key="id"
          empty-text="还没有章节"
          :render-after-expand="false"
          :default-expand-all="true"
        >
          <template #default="{ node, data }">
            <div class="chapter-node">
              <div class="chapter-info">
                <span class="chapter-title">{{ data.title }}</span>
                <el-tag v-if="data.parentId" size="small" type="info" effect="plain">子章节</el-tag>
                <el-tag v-else size="small" type="primary" effect="plain">顶级</el-tag>
                <span class="chapter-sort">排序: {{ data.sort || 0 }}</span>
              </div>
              <div class="chapter-actions">
                <el-button
                  v-if="!data.parentId"
                  size="small"
                  text
                  type="primary"
                  :icon="Plus"
                  @click.stop="onAddChapter(data)"
                >
                  子章节
                </el-button>
                <el-button size="small" text type="primary" :icon="Edit" @click.stop="onEditChapter(data)">
                  编辑
                </el-button>
                <el-button size="small" text type="danger" :icon="Delete" @click.stop="onDeleteChapter(data)">
                  删除
                </el-button>
              </div>
            </div>
          </template>
        </el-tree>
      </el-card>
    </div>

    <!-- 章节对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新增章节' : '编辑章节'"
      width="420px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="所属课程">
          <el-input :value="currentCourse?.title || '-'" disabled />
        </el-form-item>
        <el-form-item label="父章节">
          <el-input :value="parentName" disabled />
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="章节标题" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
          <div class="form-tip">数字越小越靠前</div>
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { courseApi } from '@/api/course'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

// === 课程列表 ===
const allCourses = ref([])
const coursesLoading = ref(false)
const courseKeyword = ref('')
const currentCourseId = ref(null)

const filteredCourses = computed(() => {
  const kw = courseKeyword.value.trim().toLowerCase()
  if (!kw) return allCourses.value
  return allCourses.value.filter((c) => c.title?.toLowerCase().includes(kw))
})

const currentCourse = computed(() =>
  allCourses.value.find((c) => c.id === currentCourseId.value) || null
)

function onFilterCourses() { /* computed handles it */ }

// === 章节树 ===
const chapterTree = ref([])
const treeLoading = ref(false)

async function loadCourses() {
  coursesLoading.value = true
  try {
    // 拉所有自己的课程（不带 status 过滤）
    const res = await courseApi.page({ current: 1, size: 200, teacherId: userStore.userInfo?.id })
    allCourses.value = res.records
  } finally {
    coursesLoading.value = false
  }
}

async function loadTree() {
  if (!currentCourseId.value) {
    chapterTree.value = []
    return
  }
  treeLoading.value = true
  try {
    chapterTree.value = await courseApi.chapterTree(currentCourseId.value)
  } finally {
    treeLoading.value = false
  }
}

async function selectCourse(c) {
  currentCourseId.value = c.id
  await loadTree()
}

// === 章节对话框 ===
const dialogVisible = ref(false)
const dialogMode = ref('add')
const submitting = ref(false)
const parentName = ref('顶级章节')
const formRef = ref(null)
const form = reactive({ id: null, parentId: 0, title: '', sort: 0 })
const rules = {
  title: [{ required: true, message: '请输入章节标题', trigger: 'blur' }]
}

function onAddChapter(parent) {
  dialogMode.value = 'add'
  Object.assign(form, { id: null, parentId: parent ? parent.id : 0, title: '', sort: 0 })
  parentName.value = parent ? parent.title : '顶级章节'
  dialogVisible.value = true
}

function onEditChapter(node) {
  dialogMode.value = 'edit'
  Object.assign(form, {
    id: node.id,
    parentId: node.parentId || 0,
    title: node.title,
    sort: node.sort || 0
  })
  parentName.value = node.parentId ? '子章节' : '顶级章节'
  dialogVisible.value = true
}

async function onSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await courseApi.saveChapter({
      id: form.id,
      courseId: currentCourseId.value,
      parentId: form.parentId,
      title: form.title,
      sort: form.sort
    })
    ElMessage.success(dialogMode.value === 'add' ? '新增成功' : '更新成功')
    dialogVisible.value = false
    await loadTree()
  } catch (e) {
    // 错误已弹
  } finally {
    submitting.value = false
  }
}

async function onDeleteChapter(node) {
  try {
    await ElMessageBox.confirm(
      `确定要删除章节「${node.title}」吗？${node.children?.length ? '其下的子章节也会被删除。' : ''}`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) { return }
  await courseApi.deleteChapter(node.id)
  ElMessage.success('已删除')
  await loadTree()
}

onMounted(loadCourses)
</script>

<style lang="scss" scoped>
.chapter-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: $space-4;
}

.course-pane {
  border: 1px solid $color-border-base;
  height: fit-content;
  position: sticky;
  top: $space-4;
}
.chapter-pane {
  border: 1px solid $color-border-base;
}

.card-header {
  font-size: $font-size-base;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
}
.card-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.course-tag {
  margin-left: $space-2;
  font-size: $font-size-xs;
  color: $color-text-tertiary;
  font-weight: $font-weight-normal;
}

.course-list {
  max-height: calc(100vh - 320px);
  overflow-y: auto;
}
.course-item {
  padding: $space-2 $space-3;
  border-radius: $radius-sm;
  cursor: pointer;
  transition: background $duration-base $ease-out;
  margin-bottom: $space-1;
  &:hover {
    background: $color-bg-hover;
  }
  &.active {
    background: $color-primary-light;
    .course-item-title { color: $color-primary; font-weight: $font-weight-semibold; }
  }
}
.course-item-title {
  font-size: $font-size-sm;
  color: $color-text-primary;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: $space-1;
}
.course-item-meta {
  display: flex;
  justify-content: space-between;
  font-size: $font-size-xs;
  color: $color-text-tertiary;
}

.chapter-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-right: $space-4;
  width: 100%;
}
.chapter-info {
  display: flex;
  align-items: center;
  gap: $space-2;
}
.chapter-title {
  font-size: $font-size-base;
  color: $color-text-primary;
}
.chapter-sort {
  font-size: $font-size-xs;
  color: $color-text-tertiary;
}
.chapter-actions {
  display: flex;
  gap: $space-1;
  opacity: 0;
  transition: opacity $duration-base $ease-out;
}
:deep(.el-tree-node__content:hover) .chapter-actions {
  opacity: 1;
}

.form-tip {
  font-size: $font-size-xs;
  color: $color-text-tertiary;
  margin-top: $space-1;
}

@media (max-width: 768px) {
  .chapter-layout {
    grid-template-columns: 1fr;
  }
  .course-pane {
    position: static;
  }
}
</style>
