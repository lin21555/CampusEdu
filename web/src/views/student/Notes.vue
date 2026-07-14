<template>
  <div>
    <PageHeader
      title="学习笔记"
      subtitle="回顾你的每一条学习心得"
      :breadcrumb="[{ title: '首页', to: '/home' }, { title: '我的笔记' }]"
    >
      <el-button :icon="Refresh" @click="load(true)">刷新</el-button>
    </PageHeader>

    <FilterBar>
      <el-input
        v-model="filters.courseId"
        type="number"
        placeholder="课程 ID"
        clearable
        style="width: 160px"
      />
      <el-input
        v-model="filters.videoId"
        type="number"
        placeholder="视频 ID"
        clearable
        style="width: 160px"
      />
      <el-input
        v-model="filters.keyword"
        placeholder="搜索笔记内容"
        clearable
        style="width: 240px"
        :prefix-icon="Search"
        @keyup.enter="onSearch"
        @clear="onSearch"
      />
      <template #actions>
        <el-button text @click="onReset">重置</el-button>
        <el-button type="primary" :icon="Search" @click="onSearch">搜索</el-button>
      </template>
    </FilterBar>

    <el-skeleton v-if="loading" :rows="6" animated />

    <EmptyState
      v-else-if="records.length === 0"
      title="还没有笔记"
      description="在视频播放页右边的笔记面板里开始记录吧"
    />

    <div v-else class="note-grid">
      <el-card
        v-for="n in records"
        :key="n.id"
        shadow="hover"
        class="note-card"
      >
        <div class="note-header">
          <el-tag v-if="n.videoId" size="small" type="info">
            {{ n.videoTitle || `视频 #${n.videoId}` }}
          </el-tag>
          <el-tag v-else size="small">课程笔记</el-tag>
          <span class="note-time">{{ formatDateTime(n.updateTime) }}</span>
        </div>
        <div class="note-content">{{ n.content }}</div>
        <div class="note-actions">
          <el-button size="small" text type="danger" @click="confirmDelete(n)">删除</el-button>
        </div>
      </el-card>
    </div>

    <div v-if="total > size" class="pager">
      <el-pagination
        v-model:current-page="filters.current"
        v-model:page-size="filters.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="load()"
        @size-change="load(true)"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { learnApi } from '@/api/learn'
import { formatDateTime } from '@/utils/format'

const route = useRoute()

const filters = reactive({
  current: 1,
  size: 10,
  courseId: route.query.courseId ? Number(route.query.courseId) : null,
  videoId: route.query.videoId ? Number(route.query.videoId) : null,
  keyword: ''
})

const records = ref([])
const total = ref(0)
const size = ref(10)
const loading = ref(false)

async function load(resetCurrent) {
  if (resetCurrent) filters.current = 1
  loading.value = true
  try {
    // 数值字段为 null 时不传给后端
    const params = {
      current: filters.current,
      size: filters.size
    }
    if (filters.courseId) params.courseId = filters.courseId
    if (filters.videoId) params.videoId = filters.videoId
    if (filters.keyword && filters.keyword.trim()) params.keyword = filters.keyword.trim()

    const data = await learnApi.notePage(params)
    records.value = data?.records || []
    total.value = data?.total || 0
    size.value = data?.size || filters.size
  } catch (e) { /* */ }
  finally { loading.value = false }
}

function onSearch() { load(true) }
function onReset() {
  filters.courseId = null
  filters.videoId = null
  filters.keyword = ''
  load(true)
}

async function confirmDelete(n) {
  try {
    await ElMessageBox.confirm('确定删除这条笔记？', '提示', { type: 'warning' })
  } catch (e) { return }
  try {
    await learnApi.deleteNote(n.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) { /* */ }
}

watch(() => route.query, () => {
  filters.courseId = route.query.courseId ? Number(route.query.courseId) : null
  filters.videoId = route.query.videoId ? Number(route.query.videoId) : null
  load(true)
})

onMounted(load)
</script>

<style lang="scss" scoped>
.note-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: $space-4;
}

.note-card {
  border: 1px solid $color-border-base;
}
.note-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $space-2;
}
.note-time {
  font-size: $font-size-xs;
  color: $color-text-tertiary;
}
.note-content {
  font-size: $font-size-base;
  color: $color-text-primary;
  line-height: $line-height-base;
  white-space: pre-wrap;
  word-break: break-word;
  min-height: 60px;
  max-height: 200px;
  overflow-y: auto;
}
.note-actions {
  margin-top: $space-3;
  display: flex;
  justify-content: flex-end;
}

.pager {
  margin-top: $space-4;
  display: flex;
  justify-content: flex-end;
}
</style>