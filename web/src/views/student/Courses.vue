<template>
  <div>
    <PageHeader title="课程中心" subtitle="浏览所有已上架课程，开启你的学习之旅" />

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
      <template #actions>
        <el-button text @click="onReset">重置</el-button>
        <el-button type="primary" :icon="Search" @click="onSearch">搜索</el-button>
      </template>
    </FilterBar>

    <el-skeleton v-if="loading" :rows="6" animated />

    <div v-else-if="courseList.length === 0" class="empty-wrap">
      <EmptyState
        icon="📚"
        title="还没有符合条件的课程"
        description="试试更换关键词或选择其他分类"
      />
    </div>

    <div v-else class="course-grid">
      <div
        v-for="course in courseList"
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
              <div class="cover-fallback">
                <span>{{ course.title?.charAt(0) || '?' }}</span>
              </div>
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
            <span class="meta-item">
              <el-icon><User /></el-icon>
              {{ course.teacherName || '未知教师' }}
            </span>
            <span class="meta-item">
              <el-icon><Files /></el-icon>
              {{ course.chapterCount }} 章节
            </span>
            <span class="meta-item">
              <el-icon><UserFilled /></el-icon>
              {{ course.enrollCount }} 人在学
            </span>
          </div>
        </div>
      </div>
    </div>

    <div v-if="total > size" class="pagination-wrap">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :current-page="current"
        :page-size="size"
        :total="total"
        @current-change="onPage"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, User, UserFilled, Files } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { courseApi, categoryApi } from '@/api/course'

const router = useRouter()

const query = reactive({ keyword: '', categoryId: null })
const categoryCascader = ref(null)
const categoryOptions = ref([])
const courseList = ref([])
const loading = ref(false)
const current = ref(1)
const size = ref(12)
const total = ref(0)

async function loadCategories() {
  // 学生只看到启用的分类
  const tree = await categoryApi.tree()
  categoryOptions.value = filterActive(tree)
}
function filterActive(nodes) {
  return nodes
    .filter((n) => n.status === 1)
    .map((n) => ({ ...n, children: n.children ? filterActive(n.children) : [] }))
}

async function loadData() {
  loading.value = true
  try {
    // 学生只看到已上架（status=1）的课程
    const res = await courseApi.page({
      keyword: query.keyword,
      categoryId: query.categoryId,
      status: 1,
      current: current.value,
      size: size.value
    })
    courseList.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.categoryId = categoryCascader.value || null
  current.value = 1
  loadData()
}

function onReset() {
  query.keyword = ''
  query.categoryId = null
  categoryCascader.value = null
  current.value = 1
  loadData()
}

function onPage(p) {
  current.value = p
  loadData()
}

function goDetail(course) {
  router.push(`/course/${course.id}`)
}

onMounted(async () => {
  await loadCategories()
  await loadData()
})
</script>

<style lang="scss" scoped>
.empty-wrap {
  padding: $space-12 $space-4;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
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
.cover-img {
  width: 100%;
  height: 100%;
}
.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, $color-primary, $color-primary-light);
  color: #fff;
  font-size: 48px;
  font-weight: $font-weight-semibold;
}
.cover-mask {
  position: absolute;
  top: $space-2;
  left: $space-2;
}

.course-body {
  padding: $space-3 $space-4 $space-4;
}
.course-title {
  font-size: $font-size-md;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0 0 $space-1 0;
  line-height: $line-height-tight;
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
}
.meta-item {
  display: inline-flex;
  align-items: center;
  gap: $space-1;
}

.pagination-wrap {
  margin-top: $space-6;
  display: flex;
  justify-content: center;
}
</style>
