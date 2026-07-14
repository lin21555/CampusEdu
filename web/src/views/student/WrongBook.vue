<template>
  <div>
    <PageHeader title="错题本" subtitle="汇总所有答错的题目，便于复习" />

    <FilterBar>
      <el-input v-model="query.keyword" placeholder="按题干/试卷名搜索" clearable style="width: 240px"
        :prefix-icon="Search" @input="onSearch" />
      <el-select v-model="query.type" placeholder="题型" clearable style="width: 140px" @change="onSearch">
        <el-option value="SINGLE" label="单选" />
        <el-option value="MULTI" label="多选" />
        <el-option value="JUDGE" label="判断" />
        <el-option value="ESSAY" label="简答" />
      </el-select>
      <template #actions>
        <el-button text @click="onReset">重置</el-button>
        <el-button type="primary" :icon="Search" @click="onSearch">搜索</el-button>
      </template>
    </FilterBar>

    <div v-loading="loading">
      <el-empty v-if="!loading && filtered.length === 0" description="还没有错题，继续保持！" :image-size="100" />

      <div v-for="(item, idx) in filtered" :key="idx" class="wrong-item">
        <div class="item-head">
          <span class="item-source">
            <el-tag size="small">{{ item.examType === 'FORMAL' ? '正式' : '章节' }}</el-tag>
            <span>{{ item.examTitle }}</span>
          </span>
          <span class="item-time">{{ fmt(item.submitTime) }}</span>
        </div>
        <div class="item-body">
          <div class="q-meta">
            <el-tag size="small" :type="typeColor(item.type)">{{ typeLabel(item.type) }}</el-tag>
            <span class="q-score">{{ item.score || 0 }} / {{ item.fullScore || 0 }} 分</span>
          </div>
          <div class="q-stem">{{ item.stem }}</div>
          <div v-if="item.options" class="q-options">
            <div v-for="(v, k) in parseOptions(item.options)" :key="k" class="opt">
              <span class="opt-key">{{ k }}.</span>{{ v }}
            </div>
          </div>
          <div class="answer-line">
            <span class="lbl">我的答案：</span>
            <span class="bad">{{ item.userAnswer || '(空)' }}</span>
          </div>
          <div class="answer-line">
            <span class="lbl">正确答案：</span>
            <span class="good">{{ item.correctAnswer }}</span>
          </div>
          <div v-if="item.analysis" class="q-analysis">解析：{{ item.analysis }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import { studentExamApi } from '@/api/exam'

const list = ref([])
const loading = ref(false)
const query = reactive({ keyword: '', type: null })

const filtered = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  return list.value.filter((it) => {
    if (query.type && it.type !== query.type) return false
    if (kw && !(it.stem || '').toLowerCase().includes(kw) && !(it.examTitle || '').toLowerCase().includes(kw)) return false
    return true
  })
})

function typeLabel(t) { return { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', ESSAY: '简答' }[t] || t }
function typeColor(t) { return { SINGLE: 'primary', MULTI: 'success', JUDGE: 'warning', ESSAY: 'info' }[t] || '' }
function parseOptions(json) { try { return JSON.parse(json) } catch (e) { return {} } }

function fmt(t) {
  if (!t) return '-'
  const d = new Date(t)
  if (isNaN(d.getTime())) return '-'
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function onSearch() { /* computed */ }
function onReset() { query.keyword = ''; query.type = null }

async function load() {
  loading.value = true
  try {
    list.value = await studentExamApi.wrongBook() || []
  } catch (e) { /* */ }
  finally { loading.value = false }
}

onMounted(load)
</script>

<style lang="scss" scoped>
.wrong-item {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  margin-bottom: $space-3;
  overflow: hidden;
}
.item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: $space-2 $space-4;
  background: $color-bg-page;
  border-bottom: 1px solid $color-border-base;
  font-size: $font-size-sm;
  color: $color-text-secondary;
}
.item-source {
  display: inline-flex;
  align-items: center;
  gap: $space-2;
}
.item-time {
  color: $color-text-tertiary;
  font-family: $font-family-mono;
}
.item-body {
  padding: $space-3 $space-4;
}
.q-meta {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-2;
}
.q-score {
  font-family: $font-family-mono;
  font-size: $font-size-sm;
  color: $color-danger;
}
.q-stem {
  font-size: $font-size-base;
  color: $color-text-primary;
  line-height: 1.7;
  margin-bottom: $space-2;
  white-space: pre-wrap;
}
.q-options {
  margin-bottom: $space-2;
  padding-left: $space-3;
}
.opt {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  line-height: 1.8;
}
.opt-key {
  display: inline-block;
  width: 24px;
  color: $color-text-tertiary;
}
.answer-line {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin-bottom: $space-1;
  .lbl {
    color: $color-text-tertiary;
    margin-right: $space-1;
  }
  .good { color: $color-success; font-weight: $font-weight-medium; }
  .bad { color: $color-danger; font-weight: $font-weight-medium; }
}
.q-analysis {
  margin-top: $space-2;
  padding: $space-2;
  background: $color-bg-page;
  border-radius: $radius-sm;
  font-size: $font-size-sm;
  color: $color-text-secondary;
}
</style>