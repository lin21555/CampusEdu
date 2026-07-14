<template>
  <div>
    <PageHeader
      :title="course.title || '课程详情'"
      :subtitle="course.description || '开始你的学习'"
      :breadcrumb="[{ title: '课程中心', to: '/courses' }, { title: course.title || '详情' }]"
    >
      <el-button :icon="ArrowLeft" @click="goBack">返回</el-button>
    </PageHeader>

    <el-skeleton v-if="loading" :rows="8" animated />

    <div v-else class="detail-grid">
      <!-- 左侧 7 列：内容区 -->
      <div class="detail-main">
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header">课程介绍</div>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="课程名">{{ course.title }}</el-descriptions-item>
            <el-descriptions-item label="分类">{{ course.categoryName }}</el-descriptions-item>
            <el-descriptions-item label="教师">{{ course.teacherName }}</el-descriptions-item>
            <el-descriptions-item label="章节数">
              <span class="mono">{{ course.chapterCount }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="选课人数">
              <span class="mono">{{ course.enrollCount }} 人在学</span>
            </el-descriptions-item>
            <el-descriptions-item label="课程 ID"><span class="mono">#{{ course.id }}</span></el-descriptions-item>
            <el-descriptions-item label="简介" :span="2">
              {{ course.description || '（暂无简介）' }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 章节大纲 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header">课程大纲</div>
          </template>
          <el-tree
            :data="chapterTree"
            :props="{ label: 'title', children: 'children' }"
            node-key="id"
            empty-text="该课程还没有章节"
            :render-after-expand="false"
            :default-expand-all="false"
          >
            <template #default="{ node, data }">
              <div class="chapter-node">
                <span class="chapter-title">{{ data.title }}</span>
                <span v-if="data.sort != null" class="chapter-sort">#{{ data.sort }}</span>
              </div>
            </template>
          </el-tree>
        </el-card>

        <!-- 视频列表 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header">视频课程</div>
          </template>
          <el-table :data="videoList" size="default" empty-text="暂无视频">
            <el-table-column type="index" label="#" width="60" align="center" />
            <el-table-column prop="title" label="视频名" min-width="200" />
            <el-table-column prop="durationSec" label="时长" width="100">
              <template #default="{ row }"><span class="mono">{{ formatDuration(row.durationSec) }}</span></template>
            </el-table-column>
            <el-table-column prop="size" label="大小" width="100">
              <template #default="{ row }"><span class="mono">{{ formatSize(row.size) }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button
                  size="small"
                  text
                  type="primary"
                  :disabled="!enrolled"
                  @click="playVideo(row)"
                >观看</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-alert
            v-if="!enrolled && course.status === 1"
            type="warning"
            :closable="false"
            style="margin-top: $space-3"
            show-icon
          >
            观看视频需先选课，点击右侧「选课」按钮即可加入学习。
          </el-alert>
        </el-card>

        <!-- 课件列表 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header">配套课件</div>
          </template>
          <el-table :data="fileList" size="default" empty-text="暂无课件">
            <el-table-column type="index" label="#" width="60" align="center" />
            <el-table-column prop="title" label="课件名" min-width="220" />
            <el-table-column prop="fileType" label="类型" width="80" />
            <el-table-column prop="size" label="大小" width="100">
              <template #default="{ row }"><span class="mono">{{ formatSize(row.size) }}</span></template>
            </el-table-column>
            <el-table-column prop="downloadCount" label="下载" width="80" align="right">
              <template #default="{ row }"><span class="mono">{{ row.downloadCount }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button
                  size="small"
                  text
                  type="primary"
                  :disabled="!enrolled"
                  @click="downloadFile(row)"
                >下载</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>

      <!-- 右侧 3 列：封面 + 学习入口 -->
      <div class="detail-side">
        <el-card class="info-card" shadow="never">
          <template #header><div class="card-header">封面</div></template>
          <el-image
            :src="course.cover || `https://picsum.photos/seed/c${course.id}/400/240`"
            fit="cover"
            class="cover-image"
          />
        </el-card>
        <el-card class="info-card" shadow="never">
          <template #header><div class="card-header">学习</div></template>
          <div class="action-list">
            <!-- 已选课：开始/继续学习 + 退课 -->
            <template v-if="enrolled">
              <el-button
                type="primary"
                :icon="VideoPlay"
                style="width: 100%"
                :disabled="videoList.length === 0"
                @click="playVideo(videoList[0])"
              >
                {{ videoList.length === 0 ? '暂无视频' : '开始学习' }}
              </el-button>
              <el-button style="width: 100%" :icon="Share" @click="onShare">分享课程</el-button>
              <el-button
                style="width: 100%"
                type="danger"
                plain
                @click="confirmUnenroll"
              >取消选课</el-button>
            </template>
            <!-- 未选课 -->
            <template v-else>
              <el-button
                v-if="course.status === 1"
                type="primary"
                :icon="Plus"
                style="width: 100%"
                :loading="enrollLoading"
                @click="onEnroll"
              >选课加入学习</el-button>
              <el-button
                v-else
                disabled
                style="width: 100%"
              >课程未上架</el-button>
              <el-button :icon="Share" style="width: 100%" @click="onShare">分享课程</el-button>
            </template>
          </div>
          <el-divider />
          <div class="course-stat">
            <div class="stat-row">
              <span class="stat-label">章节数</span>
              <span class="stat-value mono">{{ course.chapterCount || 0 }}</span>
            </div>
            <div class="stat-row">
              <span class="stat-label">视频数</span>
              <span class="stat-value mono">{{ videoList.length }}</span>
            </div>
            <div class="stat-row">
              <span class="stat-label">课件数</span>
              <span class="stat-value mono">{{ fileList.length }}</span>
            </div>
            <div class="stat-row">
              <span class="stat-label">在学人数</span>
              <span class="stat-value mono">{{ course.enrollCount || 0 }}</span>
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 视频播放对话框 -->
    <el-dialog
      v-model="playerVisible"
      :title="currentVideo?.title || '视频播放'"
      width="1000px"
      destroy-on-close
      align-center
      top="5vh"
      class="video-dialog"
    >
      <CourseVideo
        v-if="currentVideo"
        :video="currentVideo"
        @progress-finished="onVideoFinished"
      />
      <template #footer>
        <el-button @click="playerVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, VideoPlay, Share, Plus
} from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import CourseVideo from '@/components/CourseVideo.vue'
import { courseApi, courseFileApi } from '@/api/course'
import { learnApi } from '@/api/learn'
import { useLearnStore } from '@/store/learn'
import { formatDuration, formatSize } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const learnStore = useLearnStore()
const courseId = Number(route.params.id)

const loading = ref(false)
const course = ref({})
const chapterTree = ref([])
const videoList = ref([])
const fileList = ref([])
const enrolled = ref(false)
const enrollLoading = ref(false)

const playerVisible = ref(false)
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
async function loadEnrolled() {
  try {
    enrolled.value = await learnApi.isEnrolled(courseId)
  } catch (e) {
    enrolled.value = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    // course 公开访问；其他依赖登录
    await loadCourse()
    await loadEnrolled()
    // 视频/课件需要选课，未选课就别拉了（拉了也会 403）
    if (enrolled.value && course.value.status === 1) {
      await Promise.all([loadChapters(), loadVideos(), loadFiles()])
    } else {
      chapterTree.value = []
      videoList.value = []
      fileList.value = []
    }
  } finally {
    loading.value = false
  }
}

async function onEnroll() {
  enrollLoading.value = true
  try {
    await learnApi.enroll(courseId)
    ElMessage.success('选课成功，开始学习吧')
    enrolled.value = true
    learnStore.reset()
    // 加载视频和课件
    await Promise.all([loadChapters(), loadVideos(), loadFiles()])
  } catch (e) { /* 拦截器已提示 */ }
  finally { enrollLoading.value = false }
}

async function confirmUnenroll() {
  try {
    await ElMessageBox.confirm(
      `确定退选《${course.value.title}》吗？已记录的进度会被清除。`,
      '退课确认',
      { type: 'warning' }
    )
  } catch (e) { return }
  try {
    await learnApi.unenroll(courseId)
    ElMessage.success('已退课')
    enrolled.value = false
    learnStore.reset()
    videoList.value = []
    fileList.value = []
  } catch (e) { /* */ }
}

function playVideo(row) {
  currentVideo.value = row
  playerVisible.value = true
}

function onVideoFinished() {
  // 单个视频完成时，可刷新一下课件列表/进度展示
  // 这里没有特别需要做的事，预留扩展
}

async function downloadFile(row) {
  if (!row.downloadUrl) {
    ElMessage.error('下载链接无效')
    return
  }
  try { await courseFileApi.incFileDownload(row.id) } catch (e) { /* 容错 */ }
  window.open(row.downloadUrl, '_blank')
  setTimeout(loadFiles, 1500)
}

function scrollToVideos() {
  const el = document.querySelectorAll('.info-card')[2]
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function onShare() {
  const url = window.location.href
  try {
    await navigator.clipboard.writeText(url)
    ElMessage.success('课程链接已复制到剪贴板')
  } catch (e) {
    ElMessage.info('请手动复制浏览器地址')
  }
}

function goBack() {
  router.push('/courses')
}

onMounted(loadAll)
</script>

<style lang="scss" scoped>
.detail-grid {
  display: grid;
  grid-template-columns: 7fr 3fr;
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

.action-list {
  display: flex;
  flex-direction: column;
  gap: $space-2;
}
.action-list .el-button {
  margin-left: 0;
}

.course-stat {
  .stat-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: $space-2 0;
    border-bottom: 1px solid $color-border-light;
    &:last-child { border-bottom: none; }
  }
  .stat-label {
    font-size: $font-size-sm;
    color: $color-text-secondary;
  }
  .stat-value {
    font-size: $font-size-base;
    color: $color-text-primary;
    font-weight: $font-weight-medium;
  }
}

.cover-image {
  width: 100%;
  height: 200px;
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
.chapter-sort {
  font-size: $font-size-xs;
  color: $color-text-tertiary;
}

@media (max-width: 768px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>

<style lang="scss">
.video-dialog {
  .el-dialog__body {
    padding: $space-3 $space-4;
    background: $color-bg-page;
  }
  .el-dialog__header {
    padding: $space-3 $space-4;
    background: $color-bg-card;
    border-bottom: 1px solid $color-border-light;
  }
}
</style>