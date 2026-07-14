<template>
  <div class="course-video">
    <!-- 视频播放器 -->
    <div class="player-area">
      <video
        ref="videoRef"
        :src="src"
        controls
        preload="metadata"
        class="video-element"
        @loadedmetadata="onLoadedMetadata"
        @timeupdate="onTimeUpdate"
        @play="onPlay"
        @pause="onPause"
        @ended="onEnded"
      />
      <div class="player-meta">
        <div class="meta-row">
          <span class="meta-label">已观看</span>
          <span class="meta-value mono">{{ formatDuration(watchedSec) }} / {{ formatDuration(durationSec) }}</span>
        </div>
        <el-progress
          :percentage="progressPercent"
          :stroke-width="6"
          :show-text="false"
          :color="progressColor"
        />
        <div class="meta-row">
          <span class="meta-hint">
            <el-icon><CircleCheck v-if="finished" /><Loading v-else-if="dirty" /></el-icon>
            {{ finished ? '本节已完成' : (dirty ? '已保存…' : '自动每 30 秒保存进度') }}
          </span>
        </div>
      </div>
    </div>

    <!-- 笔记面板 -->
    <div class="notes-panel">
      <div class="notes-header">
        <span class="notes-title">本节笔记</span>
        <el-button size="small" type="primary" :icon="Edit" @click="openEditor()">写笔记</el-button>
      </div>

      <div v-if="editorOpen" class="note-editor">
        <el-input
          v-model="editorContent"
          type="textarea"
          :rows="4"
          maxlength="5000"
          show-word-limit
          placeholder="记录你的学习心得（最多 5000 字）"
        />
        <div class="editor-actions">
          <el-button size="small" @click="cancelEditor">取消</el-button>
          <el-button size="small" type="primary" :loading="editorSaving" @click="saveNote">
            {{ editingId ? '更新' : '保存' }}
          </el-button>
        </div>
      </div>

      <div v-loading="notesLoading" class="notes-list">
        <div v-if="notes.length === 0 && !notesLoading" class="notes-empty">
          还没有笔记，开始记录吧～
        </div>
        <div v-for="n in notes" :key="n.id" class="note-item">
          <div class="note-content">{{ n.content }}</div>
          <div class="note-meta">
            <span class="meta-time">{{ formatDateTime(n.updateTime) }}</span>
            <span class="note-actions">
              <el-button size="small" text type="primary" @click="openEditor(n)">编辑</el-button>
              <el-button size="small" text type="danger" @click="deleteNote(n)">删除</el-button>
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, CircleCheck, Loading } from '@element-plus/icons-vue'
import { learnApi } from '@/api/learn'
import { formatDuration, formatDateTime } from '@/utils/format'

const props = defineProps({
  /** 视频对象，至少含 id/courseId/playUrl */
  video: { type: Object, required: true }
})
const emit = defineEmits(['progress-finished'])

const src = computed(() => props.video?.playUrl || '')
const videoRef = ref(null)
const durationSec = ref(0)
const watchedSec = ref(0)
const finished = ref(false)
const dirty = ref(false)

const progressPercent = computed(() => {
  if (!durationSec.value || durationSec.value <= 0) return 0
  return Math.min(100, Math.round((watchedSec.value * 100) / durationSec.value))
})
const progressColor = computed(() => {
  if (finished.value) return '#10B981'
  if (progressPercent.value >= 80) return '#3B82F6'
  return '#94A3B8'
})

let lastReportAt = 0
let timerId = null
let leaving = false

// ========== 笔记 ==========
const notes = ref([])
const notesLoading = ref(false)
const editorOpen = ref(false)
const editorContent = ref('')
const editingId = ref(null)
const editorSaving = ref(false)

async function loadNotes() {
  if (!props.video?.courseId) return
  notesLoading.value = true
  try {
    const data = await learnApi.notePage({
      current: 1, size: 50,
      courseId: props.video.courseId,
      videoId: props.video.id
    })
    notes.value = data?.records || []
  } catch (e) { /* 拦截器已提示 */ }
  finally { notesLoading.value = false }
}

function openEditor(note) {
  editorOpen.value = true
  if (note) {
    editingId.value = note.id
    editorContent.value = note.content
  } else {
    editingId.value = null
    editorContent.value = ''
  }
}

function cancelEditor() {
  editorOpen.value = false
  editingId.value = null
  editorContent.value = ''
}

async function saveNote() {
  const content = editorContent.value.trim()
  if (!content) {
    ElMessage.warning('笔记内容不能为空')
    return
  }
  editorSaving.value = true
  try {
    await learnApi.saveNote({
      id: editingId.value,
      courseId: props.video.courseId,
      videoId: props.video.id,
      content
    })
    ElMessage.success(editingId.value ? '笔记已更新' : '笔记已保存')
    cancelEditor()
    await loadNotes()
  } catch (e) { /* 拦截器已提示 */ }
  finally { editorSaving.value = false }
}

async function deleteNote(note) {
  try {
    await ElMessageBox.confirm('确定删除这条笔记？', '提示', { type: 'warning' })
  } catch (e) { return }
  try {
    await learnApi.deleteNote(note.id)
    ElMessage.success('已删除')
    await loadNotes()
  } catch (e) { /* */ }
}

// ========== 进度 ==========
async function loadProgress() {
  try {
    const p = await learnApi.getProgress(props.video.id)
    if (p && p.watchedSec != null) {
      watchedSec.value = p.watchedSec || 0
      finished.value = p.finished === 1
      // 跳转到上次位置（让用户看到自己学到哪了）
      setTimeout(() => {
        const v = videoRef.value
        if (v && watchedSec.value > 0 && watchedSec.value < (v.duration || durationSec.value)) {
          v.currentTime = watchedSec.value
        }
      }, 200)
    }
  } catch (e) { /* */ }
}

function onLoadedMetadata() {
  const v = videoRef.value
  if (!v) return
  durationSec.value = Math.floor(v.duration || 0)
}

function onTimeUpdate() {
  const v = videoRef.value
  if (!v) return
  watchedSec.value = Math.floor(v.currentTime)
  // 自动标记完成（>= 95%）
  if (durationSec.value > 0 && watchedSec.value / durationSec.value >= 0.95 && !finished.value) {
    finished.value = true
    emit('progress-finished', props.video.id)
  }
}

function onPlay() { startTimer() }
function onPause() { /* keep timer; will only fire if still running */ }
function onEnded() {
  watchedSec.value = Math.floor(videoRef.value?.duration || watchedSec.value)
  finished.value = true
  flushNow(true)
  emit('progress-finished', props.video.id)
}

function startTimer() {
  if (timerId) return
  timerId = setInterval(() => {
    flushNow(false)
  }, 30000)
}

function stopTimer() {
  if (timerId) {
    clearInterval(timerId)
    timerId = null
  }
}

async function flushNow(force) {
  if (!props.video?.id) return
  const now = Date.now()
  if (!force && now - lastReportAt < 5000) return // 节流
  lastReportAt = now
  dirty.value = true
  try {
    await learnApi.reportProgress({
      videoId: props.video.id,
      watchedSec: watchedSec.value,
      durationSec: durationSec.value
    })
    if (force) await learnApi.flushProgress(props.video.id, watchedSec.value, durationSec.value)
    dirty.value = false
  } catch (e) {
    dirty.value = false
  }
}

/** 关闭页面前的兜底上报（sendBeacon 不支持 axios，这里用 fetch + keepalive） */
function beaconFlush() {
  if (leaving) return
  leaving = true
  const token = localStorage.getItem('token') || ''
  const url = (import.meta.env.VITE_API_BASE || '/api') +
    `/learn/progress/flush?videoId=${props.video.id}&watchedSec=${watchedSec.value}&durationSec=${durationSec.value}`
  try {
    fetch(url, {
      method: 'POST',
      keepalive: true,
      headers: { 'Authorization': `Bearer ${token}` }
    })
  } catch (e) { /* */ }
}

watch(() => props.video?.id, async (newId, oldId) => {
  if (newId && newId !== oldId) {
    // 切换视频：先把上一个落库
    stopTimer()
    if (oldId) await flushNow(true)
    // 重置并加载新视频进度
    watchedSec.value = 0
    finished.value = false
    durationSec.value = props.video?.durationSec || 0
    dirty.value = false
    lastReportAt = 0
    cancelEditor()
    await loadProgress()
    await loadNotes()
  }
})

onMounted(async () => {
  // 初始进度：先取 Redis 缓存的 duration
  durationSec.value = props.video?.durationSec || 0
  await loadProgress()
  await loadNotes()
  window.addEventListener('beforeunload', beaconFlush)
  window.addEventListener('pagehide', beaconFlush)
})

onBeforeUnmount(async () => {
  stopTimer()
  window.removeEventListener('beforeunload', beaconFlush)
  window.removeEventListener('pagehide', beaconFlush)
  // 离开组件也要落库
  await flushNow(true)
})
</script>

<style lang="scss" scoped>
.course-video {
  display: grid;
  grid-template-columns: 1fr 360px;
  gap: $space-4;
  height: 100%;
}

.player-area {
  display: flex;
  flex-direction: column;
  gap: $space-3;
}
.video-element {
  width: 100%;
  max-height: 480px;
  background: #000;
  border-radius: $radius-base;
  display: block;
}
.player-meta {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-3 $space-4;
}
.meta-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $space-2;
  &:last-child { margin-bottom: 0; }
}
.meta-label {
  font-size: $font-size-sm;
  color: $color-text-secondary;
}
.meta-value {
  font-size: $font-size-base;
  color: $color-text-primary;
  font-weight: $font-weight-medium;
}
.meta-hint {
  font-size: $font-size-xs;
  color: $color-text-tertiary;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.notes-panel {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  display: flex;
  flex-direction: column;
  height: 560px;
  max-height: 100%;
  overflow: hidden;
}
.notes-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: $space-3 $space-4;
  border-bottom: 1px solid $color-border-light;
}
.notes-title {
  font-size: $font-size-base;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
}
.note-editor {
  padding: $space-3 $space-4;
  border-bottom: 1px solid $color-border-light;
  background: $color-bg-hover;
}
.editor-actions {
  margin-top: $space-2;
  display: flex;
  justify-content: flex-end;
  gap: $space-2;
}
.notes-list {
  flex: 1;
  overflow-y: auto;
  padding: $space-3 $space-4;
}
.notes-empty {
  text-align: center;
  color: $color-text-tertiary;
  padding: $space-6 0;
  font-size: $font-size-sm;
}
.note-item {
  padding: $space-3 0;
  border-bottom: 1px dashed $color-border-light;
  &:last-child { border-bottom: none; }
}
.note-content {
  font-size: $font-size-base;
  color: $color-text-primary;
  line-height: $line-height-base;
  white-space: pre-wrap;
  word-break: break-word;
}
.note-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: $space-2;
}
.meta-time {
  font-size: $font-size-xs;
  color: $color-text-tertiary;
}

@media (max-width: 900px) {
  .course-video {
    grid-template-columns: 1fr;
  }
  .notes-panel {
    height: 400px;
  }
}
</style>