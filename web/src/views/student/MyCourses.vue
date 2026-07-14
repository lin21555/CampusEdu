<template>
  <div>
    <PageHeader
      title="我的学习"
      subtitle="跟踪你的每一门课程的学习进度"
      :breadcrumb="[{ title: '首页', to: '/home' }, { title: '我的学习' }]"
    />

    <el-skeleton v-if="loading" :rows="6" animated />

    <EmptyState
      v-else-if="courses.length === 0"
      title="还没有选课"
      description="去课程中心挑一门感兴趣的课程开始学习吧"
      action-text="去课程中心"
      @action="$router.push('/courses')"
    />

    <div v-else class="my-course-grid">
      <el-card
        v-for="c in courses"
        :key="c.enrollId"
        shadow="hover"
        class="course-card"
      >
        <div class="card-cover">
          <el-image
            :src="c.cover || `https://picsum.photos/seed/c${c.courseId}/400/240`"
            fit="cover"
            class="cover-img"
          />
          <div class="cover-tag" :class="{ done: c.finished === 1 }">
            {{ c.finished === 1 ? '已完成' : '学习中' }}
          </div>
        </div>

        <div class="card-body">
          <h3 class="course-title" :title="c.title">{{ c.title }}</h3>
          <div class="course-meta">
            <span v-if="c.teacherName" class="meta-item">教师：{{ c.teacherName }}</span>
            <span class="meta-item">视频：{{ c.finishedVideoCount }} / {{ c.videoCount }}</span>
          </div>

          <el-progress
            :percentage="c.progressPercent || 0"
            :stroke-width="8"
            :color="c.progressPercent >= 100 ? '#10B981' : '#3B82F6'"
          />

          <div class="card-actions">
            <el-button type="primary" size="small" :icon="VideoPlay" @click="continueLearn(c)">
              {{ c.progressPercent > 0 ? '继续学习' : '开始学习' }}
            </el-button>
            <el-button size="small" :icon="Notebook" @click="viewNotes(c)">笔记</el-button>
            <el-button size="small" text type="danger" @click="confirmUnenroll(c)">
              退课
            </el-button>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { VideoPlay, Notebook } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useLearnStore } from '@/store/learn'
import { learnApi } from '@/api/learn'

const router = useRouter()
const learnStore = useLearnStore()

const loading = ref(false)
const courses = ref([])

async function load() {
  loading.value = true
  try {
    courses.value = await learnApi.myCourses()
    learnStore.myCourses = courses.value
  } catch (e) { /* */ }
  finally { loading.value = false }
}

function continueLearn(c) {
  // 跳到课程详情页（学生侧）
  router.push(`/course/${c.courseId}`)
}

function viewNotes(c) {
  // 跳到笔记查询页（带课程过滤）
  router.push({ path: '/notes', query: { courseId: c.courseId } })
}

async function confirmUnenroll(c) {
  try {
    await ElMessageBox.confirm(
      `确定退选《${c.title}》吗？已记录的进度会被清除，笔记会保留。`,
      '退课确认',
      { type: 'warning' }
    )
  } catch (e) { return }
  try {
    await learnApi.unenroll(c.courseId)
    ElMessage.success('已退课')
    learnStore.reset()
    await load()
  } catch (e) { /* */ }
}

onMounted(load)
onActivated(load)
</script>

<style lang="scss" scoped>
.my-course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: $space-4;
}

.course-card {
  border: 1px solid $color-border-base;
  overflow: hidden;
  transition: transform $duration-base $ease-out, box-shadow $duration-base $ease-out;
  &:hover {
    transform: translateY(-2px);
  }
}

.card-cover {
  position: relative;
  width: 100%;
  height: 160px;
  overflow: hidden;
}
.cover-img {
  width: 100%;
  height: 100%;
  display: block;
  background: $color-bg-hover;
}
.cover-tag {
  position: absolute;
  top: $space-2;
  right: $space-2;
  padding: 2px 8px;
  background: rgba(59, 130, 246, 0.9);
  color: #fff;
  font-size: $font-size-xs;
  border-radius: $radius-sm;
  &.done {
    background: rgba(16, 185, 129, 0.9);
  }
}

.card-body {
  padding: $space-3 $space-4 $space-4;
}
.course-title {
  font-size: $font-size-md;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0 0 $space-2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.course-meta {
  display: flex;
  justify-content: space-between;
  font-size: $font-size-xs;
  color: $color-text-secondary;
  margin-bottom: $space-3;
}
.meta-item {
  white-space: nowrap;
}
.card-actions {
  margin-top: $space-3;
  display: flex;
  gap: $space-2;
}
</style>