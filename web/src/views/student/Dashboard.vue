<template>
  <div>
    <PageHeader
      :title="`欢迎回来，${userStore.userInfo?.realName || userStore.userInfo?.username || '同学'}`"
      subtitle="继续你的学习旅程"
    />

    <el-skeleton v-if="loading" :rows="6" animated />

    <div v-else class="home-grid">
      <div class="section">
        <div class="section-header">
          <h2 class="section-title">我的学习数据</h2>
          <el-button text type="primary" @click="loadAll">
            <el-icon><Refresh /></el-icon>
          </el-button>
        </div>
        <div class="kpi-grid">
          <div v-for="k in statData.kpis || []" :key="k.label" class="kpi-card">
            <div class="kpi-label">{{ k.label }}</div>
            <div class="kpi-value">{{ k.value }}</div>
          </div>
        </div>
        <div class="chart-grid">
          <div class="chart-card">
            <div class="chart-card-title">{{ statData.lineChart?.title || '每日学习' }}</div>
            <EChartsBox :option="lineOption" height="240px" />
          </div>
          <div class="chart-card">
            <div class="chart-card-title">{{ statData.pieChart?.title || '错题分布' }}</div>
            <EChartsBox :option="pieOption" height="240px" />
          </div>
        </div>
      </div>

      <div class="section">
        <div class="section-header">
          <h2 class="section-title">推荐课程</h2>
          <el-button text type="primary" @click="router.push('/courses')">
            查看更多 <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>
        <div v-if="recommended.length === 0" class="empty-tip">
          <EmptyState icon="📖" title="暂无推荐课程" description="前往课程中心浏览全部已上架课程" />
        </div>
        <div v-else class="course-grid">
          <div
            v-for="course in recommended"
            :key="course.id"
            class="course-card"
            @click="goDetail(course)"
          >
            <div class="course-cover">
              <el-image
                :src="course.cover || `https://picsum.photos/seed/c${course.id}/400/240`"
                fit="cover"
                class="cover-img"
                lazy
              >
                <template #error>
                  <div class="cover-fallback"><span>{{ course.title?.charAt(0) || '?' }}</span></div>
                </template>
              </el-image>
              <div class="cover-mask">
                <el-tag size="small" effect="dark" type="info">{{ course.categoryName }}</el-tag>
              </div>
            </div>
            <div class="course-body">
              <h3 class="course-title">{{ course.title }}</h3>
              <p class="course-desc">{{ course.description || '暂无简介' }}</p>
              <div class="course-meta">
                <span><el-icon><User /></el-icon> {{ course.teacherName }}</span>
                <span><el-icon><Files /></el-icon> {{ course.chapterCount }} 章</span>
                <span><el-icon><UserFilled /></el-icon> {{ course.enrollCount }} 人在学</span>
              </div>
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
import { ArrowRight, Refresh, User, UserFilled, Files } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import EChartsBox from '@/components/EChartsBox.vue'
import { courseApi } from '@/api/course'
import { statApi } from '@/api/stat'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const recommended = ref([])
const statData = ref({})

const lineOption = computed(() => {
  const c = statData.value.lineChart
  if (!c) return {}
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 24, top: 24, bottom: 32 },
    xAxis: { type: 'category', data: c.xAxis || [], boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: (c.series || []).map(s => ({
      name: s.name,
      type: 'line',
      smooth: true,
      data: s.data,
      symbol: 'circle',
      symbolSize: 5,
      lineStyle: { width: 2, color: '#2563EB' },
      itemStyle: { color: '#2563EB' },
      areaStyle: { color: 'rgba(37,99,235,0.10)' }
    }))
  }
})

const pieOption = computed(() => {
  const c = statData.value.pieChart
  if (!c) return {}
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      name: c.title,
      type: 'pie',
      radius: ['40%', '65%'],
      itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      label: { formatter: '{b}\n{d}%', fontSize: 11 },
      data: c.data || []
    }]
  }
})

async function loadAll() {
  loading.value = true
  try {
    const [recs, stat] = await Promise.all([
      courseApi.page({ status: 1, current: 1, size: 6 }),
      statApi.overview(7)
    ])
    recommended.value = recs.records
    statData.value = stat
  } finally {
    loading.value = false
  }
}

function goDetail(course) {
  router.push(`/course/${course.id}`)
}

onMounted(loadAll)
</script>

<style lang="scss" scoped>
.section { margin-bottom: $space-6; }
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: $space-3;
}
.section-title {
  font-size: $font-size-lg;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0;
}

.empty-tip { padding: $space-8 $space-4; }

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: $space-3;
  margin-bottom: $space-3;
}
.kpi-card {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-4;
  display: flex;
  flex-direction: column;
  gap: $space-1;
}
.kpi-label {
  color: $color-text-secondary;
  font-size: $font-size-sm;
}
.kpi-value {
  color: $color-text-primary;
  font-size: $font-size-2xl;
  font-weight: $font-weight-semibold;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: $space-3;
}
.chart-card {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-3;
}
.chart-card-title {
  font-weight: $font-weight-medium;
  color: $color-text-primary;
  margin-bottom: $space-2;
  font-size: $font-size-sm;
}
@media (max-width: 800px) {
  .chart-grid { grid-template-columns: 1fr; }
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: $space-4;
}
.course-card {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  overflow: hidden;
  cursor: pointer;
  transition: transform $duration-base $ease-out, box-shadow $duration-base $ease-out, border-color $duration-base $ease-out;
  &:hover {
    transform: translateY(-2px);
    box-shadow: $shadow-md;
    border-color: $color-primary-light;
  }
}
.course-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 16 / 9;
  background: $color-bg-hover;
  overflow: hidden;
}
.cover-img { width: 100%; height: 100%; }
.cover-fallback {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, $color-primary, $color-primary-light);
  color: #fff; font-size: 48px; font-weight: $font-weight-semibold;
}
.cover-mask { position: absolute; top: $space-2; left: $space-2; }

.course-body { padding: $space-3 $space-4 $space-4; }
.course-title {
  font-size: $font-size-md;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0 0 $space-1 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.course-desc {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin: 0 0 $space-3 0;
  line-height: $line-height-base;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: calc($line-height-base * 1em * 2);
}
.course-meta {
  display: flex;
  flex-wrap: wrap;
  gap: $space-3;
  font-size: $font-size-xs;
  color: $color-text-secondary;
  span { display: inline-flex; align-items: center; gap: $space-1; }
}
</style>