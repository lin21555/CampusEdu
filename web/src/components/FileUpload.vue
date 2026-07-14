<template>
  <div class="file-upload">
    <el-upload
      :action="action"
      :headers="headers"
      :data="formData"
      :accept="accept"
      :before-upload="beforeUpload"
      :on-success="onSuccess"
      :on-error="onError"
      :on-progress="onProgress"
      :show-file-list="false"
      :drag="drag"
    >
      <div v-if="drag" class="drag-area">
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          拖拽文件到此处或<em>点击上传</em>
        </div>
        <div v-if="tipText" class="el-upload__tip">{{ tipText }}</div>
      </div>
      <div v-else class="button-area">
        <slot>
          <el-button type="primary" :icon="Upload">选择文件</el-button>
        </slot>
        <div v-if="tipText" class="upload-tip">{{ tipText }}</div>
      </div>
    </el-upload>

    <div v-if="showProgress && progress > 0 && progress < 100" class="upload-progress">
      <el-progress :percentage="progress" :stroke-width="8" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Upload, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const props = defineProps({
  /** 'video' | 'file' */
  type: { type: String, default: 'file' },
  courseId: { type: Number, required: true },
  chapterId: { type: Number, default: null },
  title: { type: String, default: '' },
  drag: { type: Boolean, default: false }
})
const emit = defineEmits(['success', 'error'])

const userStore = useUserStore()
const progress = ref(0)
const showProgress = ref(true)
const pendingDurationSec = ref(null)

const apiBase = import.meta.env.VITE_API_BASE || '/api'
const action = computed(() => props.type === 'video'
  ? `${apiBase}/course/video/upload`
  : `${apiBase}/course/file/upload`)

const headers = computed(() => ({
  Authorization: `Bearer ${userStore.token}`
}))

const formData = computed(() => {
  const fd = {}
  fd.courseId = props.courseId
  if (props.chapterId) fd.chapterId = props.chapterId
  if (props.title) fd.title = props.title
  if (props.type === 'video' && pendingDurationSec.value != null) {
    fd.durationSec = pendingDurationSec.value
  }
  return fd
})

const accept = computed(() => props.type === 'video'
  ? 'video/mp4,video/webm,video/ogg'
  : '.pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt')

const tipText = computed(() => props.type === 'video'
  ? '支持 mp4 / webm / ogg，单个文件不超过 500MB'
  : '支持 pdf / doc / ppt / xls / txt')

function readVideoDuration(file) {
  return new Promise((resolve) => {
    if (props.type !== 'video') return resolve(0)
    const url = URL.createObjectURL(file)
    const v = document.createElement('video')
    v.preload = 'metadata'
    v.muted = true
    const cleanup = () => { URL.revokeObjectURL(url); v.removeAttribute('src') }
    v.onloadedmetadata = () => {
      const d = Math.round(v.duration)
      cleanup()
      resolve(Number.isFinite(d) && d > 0 ? d : 0)
    }
    v.onerror = () => { cleanup(); resolve(0) }
    v.src = url
  })
}

async function beforeUpload(file) {
  const max = props.type === 'video' ? 500 * 1024 * 1024 : 50 * 1024 * 1024
  if (file.size > max) {
    ElMessage.error('文件超过限制大小')
    return false
  }
  pendingDurationSec.value = await readVideoDuration(file)
  progress.value = 0
  showProgress.value = true
  return true
}

function onProgress(e) {
  progress.value = Math.round((e.loaded / e.total) * 100)
}

function onSuccess(res, file) {
  progress.value = 100
  pendingDurationSec.value = null
  setTimeout(() => { showProgress.value = false; progress.value = 0 }, 500)
  if (res.code === 200) {
    ElMessage.success('上传成功')
    emit('success', res.data, file)
  } else {
    ElMessage.error(res.message || '上传失败')
    emit('error', res)
  }
}

function onError(err) {
  showProgress.value = false
  progress.value = 0
  pendingDurationSec.value = null
  ElMessage.error('上传失败')
  emit('error', err)
}
</script>

<style lang="scss" scoped>
.file-upload {
  display: inline-block;
}
.drag-area {
  text-align: center;
}
.button-area {
  display: inline-flex;
  align-items: center;
  gap: $space-2;
}
.upload-tip {
  color: $color-text-secondary;
  font-size: $font-size-xs;
}

.upload-progress {
  margin-top: $space-2;
}
</style>
