<template>
  <div>
    <PageHeader
      :title="course.title || '课程详情'"
      :subtitle="course.description || '管理章节、视频、课件'"
      :breadcrumb="[{ title: '课程管理', to: '/teacher/courses' }, { title: '课程详情' }]"
    >
      <el-button :icon="ArrowLeft" @click="goBack">返回列表</el-button>
    </PageHeader>

    <el-skeleton v-if="loading" :rows="8" animated />

    <div v-else class="detail-grid">
      <!-- 左侧 6 列：基本信息 -->
      <div class="detail-main">
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header">基本信息</div>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="课程名">{{ course.title }}</el-descriptions-item>
            <el-descriptions-item label="分类">{{ course.categoryName }}</el-descriptions-item>
            <el-descriptions-item label="教师">{{ course.teacherName }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusType(course.status)" effect="plain" size="small">{{ course.statusName }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="章节数">
              <span class="mono">{{ course.chapterCount }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="选课数">
              <span class="mono">{{ course.enrollCount }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatDateTime(course.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="课程 ID"><span class="mono">#{{ course.id }}</span></el-descriptions-item>
            <el-descriptions-item label="简介" :span="2">
              {{ course.description || '（无）' }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 章节树 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header-row">
              <span>章节（最多 2 级）</span>
              <el-button type="primary" :icon="Plus" size="small" @click="onAddChapter(null)">新增顶级章节</el-button>
            </div>
          </template>
          <el-tree
            :data="chapterTree"
            :props="{ label: 'title', children: 'children' }"
            node-key="id"
            empty-text="还没有章节，点击右上角新增"
            :render-after-expand="false"
          >
            <template #default="{ node, data }">
              <div class="chapter-node">
                <span class="chapter-title">{{ data.title }}</span>
                <div class="chapter-actions">
                  <el-button v-if="!data.parentId" size="small" text type="primary" :icon="Plus" @click.stop="onAddChapter(data)">子章节</el-button>
                  <el-button size="small" text type="primary" :icon="Edit" @click.stop="onEditChapter(data)">编辑</el-button>
                  <el-button size="small" text type="danger" :icon="Delete" @click.stop="onDeleteChapter(data)">删除</el-button>
                </div>
              </div>
            </template>
          </el-tree>
        </el-card>

        <!-- 视频列表 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header-row">
              <span>视频</span>
              <FileUpload
                type="video"
                :course-id="courseId"
                @success="onVideoUploaded"
              >
                <el-button type="primary" :icon="Upload" size="small">上传视频</el-button>
              </FileUpload>
            </div>
          </template>
          <el-table :data="videoList" size="default" empty-text="还没有视频">
            <el-table-column prop="title" label="视频名" min-width="200" />
            <el-table-column prop="durationSec" label="时长" width="100">
              <template #default="{ row }"><span class="mono">{{ formatDuration(row.durationSec) }}</span></template>
            </el-table-column>
            <el-table-column prop="size" label="大小" width="100">
              <template #default="{ row }"><span class="mono">{{ formatSize(row.size) }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="previewVideo(row)">预览</el-button>
                <el-button size="small" text type="danger" @click="deleteVideo(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- 课件列表 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header-row">
              <span>课件</span>
              <FileUpload
                type="file"
                :course-id="courseId"
                @success="onFileUploaded"
              >
                <el-button type="primary" :icon="Upload" size="small">上传课件</el-button>
              </FileUpload>
            </div>
          </template>
          <el-table :data="fileList" size="default" empty-text="还没有课件">
            <el-table-column prop="title" label="课件名" min-width="200" />
            <el-table-column prop="fileType" label="类型" width="80" />
            <el-table-column prop="size" label="大小" width="100">
              <template #default="{ row }"><span class="mono">{{ formatSize(row.size) }}</span></template>
            </el-table-column>
            <el-table-column prop="downloadCount" label="下载" width="80" align="right">
              <template #default="{ row }"><span class="mono">{{ row.downloadCount }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="downloadFile(row)">下载</el-button>
                <el-button size="small" text type="danger" @click="deleteFile(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>

      <!-- 右侧 2 列：操作区 -->
      <div class="detail-side">
        <el-card class="info-card" shadow="never">
          <template #header><div class="card-header">操作</div></template>
          <div class="action-list">
            <el-button type="primary" :icon="Edit" style="width: 100%" @click="onEditCourse">编辑课程</el-button>
            <el-button v-if="course.status !== 1" type="success" :icon="CircleCheck" style="width: 100%" @click="changeStatus(1)">上架</el-button>
            <el-button v-if="course.status !== 0" type="warning" :icon="CircleClose" style="width: 100%" @click="changeStatus(0)">下架</el-button>
            <el-button v-if="course.status !== 2" type="info" :icon="WarningFilled" style="width: 100%" @click="changeStatus(2)">设为审核中</el-button>
            <el-button type="danger" :icon="Delete" style="width: 100%" @click="onDeleteCourse">删除课程</el-button>
          </div>
        </el-card>
        <el-card class="info-card" shadow="never">
          <template #header><div class="card-header">封面</div></template>
          <el-image
            :src="course.cover || `https://picsum.photos/seed/c${course.id}/400/240`"
            fit="cover"
            class="cover-image"
          />
        </el-card>
      </div>
    </div>

    <!-- 章节对话框 -->
    <el-dialog v-model="chapterDialogVisible" :title="chapterDialogMode === 'add' ? '新增章节' : '编辑章节'" width="420px">
      <el-form ref="chapterFormRef" :model="chapterForm" :rules="chapterRules" label-width="80px">
        <el-form-item label="父章节">
          <el-input :value="chapterParentName" disabled />
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="chapterForm.title" placeholder="章节标题" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="chapterForm.sort" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="chapterSubmitting" @click="onSubmitChapter">保存</el-button>
      </template>
    </el-dialog>

    <!-- 视频预览对话框 -->
    <el-dialog v-model="videoPreviewVisible" :title="currentVideo?.title || '视频预览'" width="720px" destroy-on-close>
      <video v-if="currentVideo" :src="currentVideo.playUrl" controls style="width: 100%; max-height: 480px; background: #000"></video>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus, Edit, Delete, Upload, ArrowLeft, CircleCheck, CircleClose, WarningFilled
} from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FileUpload from '@/components/FileUpload.vue'
import { courseApi, courseFileApi } from '@/api/course'
import { formatDateTime, formatDuration, formatSize } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const courseId = Number(route.params.id)

const loading = ref(false)
const course = ref({})
const chapterTree = ref([])
const videoList = ref([])
const fileList = ref([])

const chapterDialogVisible = ref(false)
const chapterDialogMode = ref('add')
const chapterSubmitting = ref(false)
const chapterParentName = ref('顶级章节')
const chapterFormRef = ref(null)
const chapterForm = reactive({ id: null, courseId, parentId: 0, title: '', sort: 0 })
const chapterRules = {
  title: [{ required: true, message: '请输入章节标题', trigger: 'blur' }]
}

const videoPreviewVisible = ref(false)
const currentVideo = ref(null)

async function loadCourse() {
  course.value = await courseApi.detail(courseId)
}
async function loadChapters() {
  chapterTree.value = await courseApi.chapterTree(courseId)
}
async function loadVideos() {
  videoList.value = await courseFileApi.videoList(courseId)
}
async function loadFiles() {
  fileList.value = await courseFileApi.fileList(courseId)
}

async function loadAll() {
  loading.value = true
  try {
    await Promise.all([loadCourse(), loadChapters(), loadVideos(), loadFiles()])
  } finally {
    loading.value = false
  }
}

function onAddChapter(parent) {
  chapterDialogMode.value = 'add'
  chapterForm.id = null
  chapterForm.parentId = parent ? parent.id : 0
  chapterForm.title = ''
  chapterForm.sort = 0
  chapterParentName.value = parent ? parent.title : '顶级章节'
  chapterDialogVisible.value = true
}

function onEditChapter(node) {
  chapterDialogMode.value = 'edit'
  chapterForm.id = node.id
  chapterForm.title = node.title
  chapterForm.sort = node.sort || 0
  chapterParentName.value = node.parentId ? '子章节' : '顶级章节'
  chapterDialogVisible.value = true
}

async function onSubmitChapter() {
  await chapterFormRef.value.validate()
  chapterSubmitting.value = true
  try {
    await courseApi.saveChapter({
      id: chapterForm.id,
      courseId,
      parentId: chapterForm.parentId,
      title: chapterForm.title,
      sort: chapterForm.sort
    })
    ElMessage.success(chapterDialogMode.value === 'add' ? '新增成功' : '更新成功')
    chapterDialogVisible.value = false
    await loadChapters()
    await loadCourse()
  } catch (e) {
    // 错误已弹
  } finally {
    chapterSubmitting.value = false
  }
}

async function onDeleteChapter(node) {
  try {
    await ElMessageBox.confirm(`确定要删除章节「${node.title}」吗？`, '提示', { type: 'warning' })
  } catch (e) { return }
  await courseApi.deleteChapter(node.id)
  ElMessage.success('已删除')
  await loadChapters()
  await loadCourse()
}

function onEditCourse() {
  ElMessage.info('请在课程列表中编辑基本信息')
}

async function changeStatus(status) {
  await courseApi.changeStatus(courseId, status)
  ElMessage.success('状态已更新')
  await loadCourse()
}

async function onDeleteCourse() {
  try {
    await ElMessageBox.confirm('确定要删除该课程吗？所有章节、视频、课件都会被删除！', '危险操作', { type: 'error' })
  } catch (e) { return }
  await courseApi.remove(courseId)
  ElMessage.success('已删除')
  router.push('/teacher/courses')
}

function onVideoUploaded() {
  loadVideos()
  ElMessage.info('已刷新视频列表')
}
function onFileUploaded() {
  loadFiles()
  ElMessage.info('已刷新课件列表')
}

function previewVideo(row) {
  currentVideo.value = row
  videoPreviewVisible.value = true
}

async function deleteVideo(row) {
  try {
    await ElMessageBox.confirm(`确定要删除视频「${row.title}」吗？`, '提示', { type: 'warning' })
  } catch (e) { return }
  await courseFileApi.deleteVideo(row.id)
  ElMessage.success('已删除')
  loadVideos()
}

async function deleteFile(row) {
  try {
    await ElMessageBox.confirm(`确定要删除课件「${row.title}」吗？`, '提示', { type: 'warning' })
  } catch (e) { return }
  await courseFileApi.deleteFile(row.id)
  ElMessage.success('已删除')
  loadFiles()
}

async function downloadFile(row) {
  if (!row.downloadUrl) {
    ElMessage.error('下载链接无效')
    return
  }
  // 计数 +1
  try { await courseFileApi.incFileDownload(row.id) } catch (e) { /* 容错 */ }
  // 新窗口打开
  window.open(row.downloadUrl, '_blank')
  // 刷新下载次数
  setTimeout(loadFiles, 1500)
}

function statusType(status) {
  if (status === 1) return 'success'
  if (status === 0) return 'danger'
  if (status === 2) return 'warning'
  return 'info'
}

function goBack() {
  router.push('/teacher/courses')
}

onMounted(loadAll)
</script>

<style lang="scss" scoped>
.detail-grid {
  display: grid;
  grid-template-columns: 6fr 2fr;
  gap: $space-4;
}

.info-card {
  margin-bottom: $space-4;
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

.action-list {
  display: flex;
  flex-direction: column;
  gap: $space-2;
}
.action-list .el-button {
  margin-left: 0;
}

.cover-image {
  width: 100%;
  height: 180px;
  border-radius: $radius-base;
  background: $color-bg-hover;
}

.chapter-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-right: $space-4;
}
.chapter-title {
  font-size: $font-size-base;
  color: $color-text-primary;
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

@media (max-width: 768px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
