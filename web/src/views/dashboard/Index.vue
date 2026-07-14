<template>
  <div>
    <PageHeader :title="title" :subtitle="subtitle">
      <el-select v-model="days" size="default" style="width:120px" @change="load">
        <el-option :value="7" label="最近 7 天" />
        <el-option :value="14" label="最近 14 天" />
        <el-option :value="30" label="最近 30 天" />
      </el-select>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </PageHeader>

    <!-- 顶部 KPI 卡片 -->
    <div v-loading="loading" class="kpi-grid">
      <div v-for="k in data.kpis || []" :key="k.label" class="kpi-card">
        <div class="kpi-label">{{ k.label }}</div>
        <div class="kpi-value">{{ k.value }}</div>
        <div v-if="k.extra" class="kpi-extra">{{ k.extra }}</div>
      </div>
    </div>

    <!-- 图表区 -->
    <div class="chart-grid">
      <div class="chart-card">
        <div class="chart-card-title">{{ data.lineChart?.title || '折线图' }}</div>
        <EChartsBox :option="lineOption" height="280px" />
      </div>
      <div class="chart-card">
        <div class="chart-card-title">{{ data.pieChart?.title || '饼图' }}</div>
        <EChartsBox :option="pieOption" height="280px" />
      </div>
      <div class="chart-card chart-card-wide">
        <div class="chart-card-title">{{ data.barChart?.title || '柱状图' }}</div>
        <EChartsBox :option="barOption" height="320px" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import EChartsBox from '@/components/EChartsBox.vue'
import { statApi } from '@/api/stat'

const props = defineProps({
  title: { type: String, default: '数据看板' },
  subtitle: { type: String, default: '' }
})

const days = ref(7)
const loading = ref(false)
const data = ref({})

async function load() {
  loading.value = true
  try {
    data.value = await statApi.overview(days.value)
  } catch (e) {
    ElMessage.error('数据加载失败')
  } finally {
    loading.value = false
  }
}

const lineOption = computed(() => {
  const c = data.value.lineChart
  if (!c) return {}
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 24, top: 32, bottom: 32 },
    xAxis: { type: 'category', data: c.xAxis || [], boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: (c.series || []).map(s => ({
      name: s.name,
      type: 'line',
      smooth: true,
      data: s.data,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { width: 2, color: '#2563EB' },
      itemStyle: { color: '#2563EB' },
      areaStyle: { color: 'rgba(37,99,235,0.10)' }
    }))
  }
})

const barOption = computed(() => {
  const c = data.value.barChart
  if (!c) return {}
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 24, top: 32, bottom: 64 },
    xAxis: {
      type: 'category',
      data: c.xAxis || [],
      axisLabel: { rotate: 30, fontSize: 11 }
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: (c.series || []).map(s => ({
      name: s.name,
      type: 'bar',
      data: s.data,
      barMaxWidth: 28,
      itemStyle: { color: '#60A5FA', borderRadius: [4, 4, 0, 0] }
    }))
  }
})

const pieOption = computed(() => {
  const c = data.value.pieChart
  if (!c) return {}
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        name: c.title,
        type: 'pie',
        radius: ['40%', '65%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{d}%', fontSize: 12 },
        data: c.data || []
      }
    ]
  }
})

onMounted(load)
</script>

<style lang="scss" scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: $space-4;
  margin-bottom: $space-5;
}
.kpi-card {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-5;
  display: flex;
  flex-direction: column;
  gap: $space-1;
  position: relative;
  overflow: hidden;
  &::before {
    content: '';
    position: absolute;
    inset: 0 auto 0 0;
    width: 3px;
    background: $color-primary;
    opacity: 0.7;
  }
}
.kpi-label {
  color: $color-text-secondary;
  font-size: $font-size-sm;
}
.kpi-value {
  color: $color-text-primary;
  font-size: $font-size-3xl;
  font-weight: $font-weight-semibold;
  line-height: 1.2;
}
.kpi-extra {
  color: $color-text-placeholder;
  font-size: $font-size-xs;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: $space-4;
}
.chart-card {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-4;
}
.chart-card-wide {
  grid-column: 1 / -1;
}
.chart-card-title {
  font-weight: $font-weight-medium;
  color: $color-text-primary;
  margin-bottom: $space-3;
}

@media (max-width: 900px) {
  .chart-grid { grid-template-columns: 1fr; }
  .chart-card-wide { grid-column: auto; }
}
</style>