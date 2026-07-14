<template>
  <div>
    <PageHeader title="考试中心" subtitle="参加章节测试与正式考试" />

    <div v-loading="loading" class="exam-grid">
      <el-empty v-if="!loading && list.length === 0" description="暂无可参加的考试" :image-size="100" />

      <div v-for="g in grouped" :key="g.courseId" class="course-group">
        <div class="group-title">
          <el-icon><Reading /></el-icon>
          <span>{{ g.courseTitle || `课程 #${g.courseId}` }}</span>
          <span class="count">共 {{ g.items.length }} 场</span>
        </div>
        <div class="exam-cards">
          <div v-for="item in g.items" :key="item.examType + item.id" class="exam-card" :class="`type-${item.examType}`">
            <div class="card-head">
              <el-tag :type="item.examType === 'FORMAL' ? 'danger' : 'primary'" size="small">
                {{ item.examType === 'FORMAL' ? '正式考试' : '章节测试' }}
              </el-tag>
              <span v-if="item.latestRecordId" class="latest-state">
                <el-tag v-if="item.latestStatus === 'GRADED'" :type="(item.latestScore || 0) >= (item.passScore || 60) ? 'success' : 'danger'" size="small">
                  已考 {{ item.latestScore }} 分
                </el-tag>
                <el-tag v-else-if="item.latestStatus === 'SUBMITTED'" type="warning" size="small">待批改</el-tag>
                <el-tag v-else-if="item.latestStatus === 'ONGOING'" type="info" size="small">进行中</el-tag>
              </span>
            </div>
            <div class="card-title" :title="item.title">{{ item.title }}</div>
            <div class="card-meta">
              <span><el-icon><Clock /></el-icon> {{ item.durationMin || '-' }} 分钟</span>
              <span><el-icon><Trophy /></el-icon> 总分 {{ item.totalScore || 0 }}</span>
              <span><el-icon><Aim /></el-icon> 及格 {{ item.passScore || 60 }}</span>
            </div>
            <div v-if="item.examType === 'FORMAL' && (item.startTime || item.endTime)" class="card-window">
              考试时间：{{ fmt(item.startTime) }} ~ {{ fmt(item.endTime) }}
            </div>
            <div class="card-actions">
              <el-button v-if="!item.latestRecordId || item.latestStatus === 'GRADED'"
                type="primary" size="small" @click="onStart(item)">
                {{ item.latestStatus === 'GRADED' ? '重新考试' : '开始考试' }}
              </el-button>
              <el-button v-else-if="item.latestStatus === 'ONGOING'" type="warning" size="small" @click="onStart(item)">
                继续答题
              </el-button>
              <el-button v-else size="small" disabled>待批改</el-button>
              <el-button v-if="item.latestRecordId" size="small" text @click="onViewRecord(item)">
                查看成绩
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Reading, Clock, Trophy, Aim } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { studentExamApi } from '@/api/exam'

const router = useRouter()
const list = ref([])
const loading = ref(false)

const grouped = computed(() => {
  const map = new Map()
  for (const it of list.value) {
    if (!map.has(it.courseId)) map.set(it.courseId, { courseId: it.courseId, courseTitle: it.courseTitle, items: [] })
    map.get(it.courseId).items.push(it)
  }
  return [...map.values()]
})

function fmt(t) {
  if (!t) return '-'
  const d = new Date(t)
  if (isNaN(d.getTime())) return '-'
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function load() {
  loading.value = true
  try {
    list.value = await studentExamApi.available() || []
  } catch (e) { /* */ }
  finally { loading.value = false }
}

async function onStart(item) {
  try {
    if (item.latestStatus === 'ONGOING') {
      // 继续答题
      router.push({ name: 'StudentExamTake', params: { recordId: item.latestRecordId } })
      return
    }
    if (item.latestStatus === 'GRADED') {
      await ElMessageBox.confirm(`已参加过该考试，确认重新作答？`, '提示', { type: 'warning' })
    }
    const r = await studentExamApi.start(item.examType, item.id)
    ElMessage.success('已开始考试')
    router.push({ name: 'StudentExamTake', params: { recordId: r.id } })
  } catch (e) { /* 用户取消或接口错误 */ }
}

function onViewRecord(item) {
  router.push({ name: 'StudentExamRecords', query: { highlight: item.latestRecordId } })
}

onMounted(load)
</script>

<style lang="scss" scoped>
.exam-grid {
  display: flex;
  flex-direction: column;
  gap: $space-5;
}

.course-group {
  background: $color-bg-card;
  border-radius: $radius-base;
  padding: $space-4 $space-5;
  border: 1px solid $color-border-base;
}
.group-title {
  display: flex;
  align-items: center;
  gap: $space-2;
  font-size: $font-size-md;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin-bottom: $space-4;
  .count {
    margin-left: auto;
    font-size: $font-size-xs;
    font-weight: $font-weight-normal;
    color: $color-text-tertiary;
  }
}

.exam-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: $space-3;
}

.exam-card {
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-4;
  background: $color-bg-page;
  transition: all $duration-base $ease-out;
  display: flex;
  flex-direction: column;
  &:hover {
    border-color: $color-primary-light;
    box-shadow: 0 4px 12px rgba(64, 158, 255, 0.08);
    transform: translateY(-2px);
  }
  &.type-FORMAL {
    border-left: 3px solid $color-danger;
  }
  &.type-CHAPTER {
    border-left: 3px solid $color-primary;
  }
}

.card-head {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-2;
  .latest-state {
    margin-left: auto;
  }
}
.card-title {
  font-size: $font-size-base;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: $space-2;
}
.card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: $space-2;
  font-size: $font-size-xs;
  color: $color-text-tertiary;
  margin-bottom: $space-2;
  span {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }
}
.card-window {
  font-size: $font-size-xs;
  color: $color-warning;
  margin-bottom: $space-3;
}
.card-actions {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-top: auto;
  padding-top: $space-2;
}
</style>