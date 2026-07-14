<template>
  <div>
    <PageHeader
      :title="pageTitle"
      :subtitle="pageSubtitle"
    >
      <el-badge :value="unread || 0" :hidden="!unread" type="danger">
        <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
      </el-badge>
    </PageHeader>

    <div class="msg-wrap">
      <!-- 左侧：会话列表 -->
      <aside class="msg-side">
        <div class="msg-side-head">
          <span class="msg-side-title">会话</span>
          <el-button text :icon="Plus" size="small" @click="openNewDialog">新留言</el-button>
        </div>
        <div v-if="loading" class="msg-loading">
          <el-skeleton :rows="4" animated />
        </div>
        <div v-else-if="!conversations.length" class="msg-empty-tip">
          暂无会话，点击右上角发起
        </div>
        <ul v-else class="msg-conv-list">
          <li
            v-for="c in conversations"
            :key="convKey(c)"
            class="msg-conv-item"
            :class="{ active: isActive(c) }"
            @click="selectConversation(c)"
          >
            <el-avatar :size="36" class="msg-conv-avatar">
              {{ (c.peerName || '?').slice(0, 1) }}
            </el-avatar>
            <div class="msg-conv-body">
              <div class="msg-conv-top">
                <span class="msg-conv-name">{{ c.peerName }}</span>
                <span class="msg-conv-tag" v-if="c.peerRole">{{ roleLabel(c.peerRole) }}</span>
                <span class="msg-conv-time">{{ formatTime(c.lastTime) }}</span>
              </div>
              <div class="msg-conv-sub">
                <span v-if="c.courseTitle" class="msg-conv-course">《{{ c.courseTitle }}》</span>
                <span class="msg-conv-content">{{ c.lastContent || '(无内容)' }}</span>
              </div>
            </div>
            <el-badge
              v-if="c.unreadCount > 0"
              :value="c.unreadCount"
              type="danger"
              class="msg-conv-badge"
            />
          </li>
        </ul>
      </aside>

      <!-- 右侧：会话详情 -->
      <section class="msg-main">
        <template v-if="currentPeer">
          <div class="msg-thread-head">
            <div class="msg-thread-title">
              <span class="msg-thread-name">{{ currentPeer.peerName }}</span>
              <span class="msg-thread-role" v-if="currentPeer.peerRole">
                {{ roleLabel(currentPeer.peerRole) }}
              </span>
              <span v-if="currentPeer.courseTitle" class="msg-thread-course">
                《{{ currentPeer.courseTitle }}》
              </span>
            </div>
          </div>

          <div class="msg-thread" ref="threadRef">
            <div v-if="threadLoading" class="msg-loading">
              <el-skeleton :rows="6" animated />
            </div>
            <template v-else>
              <MessageNode
                v-for="m in thread"
                :key="m.id"
                :message="m"
                :current-user-id="currentUserId"
                :depth="0"
                @reply="onReply"
              />
              <EmptyState v-if="!thread.length" type="no-data" description="暂无留言，发起第一条吧" />
            </template>
          </div>

          <div class="msg-input">
            <div v-if="replyTo" class="msg-reply-tip">
              回复 <b>{{ replyTo.senderName }}</b>：{{ replyTo.content }}
              <el-button text size="small" @click="replyTo = null">取消</el-button>
            </div>
            <el-input
              v-model="newContent"
              type="textarea"
              :rows="3"
              placeholder="输入留言内容，Ctrl+Enter 发送"
              @keydown.ctrl.enter="onSend"
              maxlength="500"
              show-word-limit
            />
            <div class="msg-input-actions">
              <span class="msg-input-tip">最多 3 级回复</span>
              <el-button type="primary" :icon="Promotion" :disabled="!newContent.trim()" @click="onSend">
                发送
              </el-button>
            </div>
          </div>
        </template>
        <EmptyState v-else type="no-data" description="从左侧选择会话，或发起新留言" />
      </section>
    </div>

    <!-- 新留言对话框 -->
    <el-dialog v-model="newDialog" title="发起新留言" width="480px">
      <el-form label-width="80px">
        <el-form-item label="收件人">
          <el-select v-model="newForm.receiverId" placeholder="选择收件人" filterable style="width:100%">
            <el-option
              v-for="u in peers"
              :key="u.id"
              :label="(u.realName || u.username) + '（' + roleLabel(u.role) + '）'"
              :value="u.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="newForm.content" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="newDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!canSubmitNew" @click="onSendNew">发送</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { Plus, Promotion, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { messageApi } from '@/api/message'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import MessageNode from './MessageNode.vue'

const userStore = useUserStore()
const currentUserId = computed(() => userStore.userInfo?.id)

const pageTitle = computed(() => '留言中心')
const pageSubtitle = computed(() => '学生 ↔ 教师 沟通 · 多级回复 · 未读提醒')

const conversations = ref([])
const peers = ref([])
const thread = ref([])
const loading = ref(false)
const threadLoading = ref(false)
const unread = ref(0)

const currentPeer = ref(null)
const newContent = ref('')
const replyTo = ref(null)
const threadRef = ref(null)

const newDialog = ref(false)
const newForm = ref({ receiverId: null, content: '' })

const canSubmitNew = computed(() => newForm.value.receiverId && newForm.value.content.trim())

const convKey = (c) => `${c.peerId}:${c.courseId || 0}`
const isActive = (c) =>
  currentPeer.value &&
  currentPeer.value.peerId === c.peerId &&
  (currentPeer.value.courseId || 0) === (c.courseId || 0)

const roleLabel = (r) => (r === 'TEACHER' ? '教师' : r === 'STUDENT' ? '学生' : '管理员')

const formatTime = (t) => {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n) => String(n).padStart(2, '0')
  const today = new Date()
  if (d.toDateString() === today.toDateString()) {
    return `${pad(d.getHours())}:${pad(d.getMinutes())}`
  }
  return `${d.getMonth() + 1}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function loadConversations() {
  loading.value = true
  try {
    conversations.value = await messageApi.conversations()
  } finally {
    loading.value = false
  }
}

async function loadUnread() {
  try {
    unread.value = await messageApi.unreadCount()
  } catch (_) { unread.value = 0 }
}

async function loadPeers() {
  try { peers.value = await messageApi.peers() } catch (_) { peers.value = [] }
}

async function loadThread() {
  if (!currentPeer.value) return
  threadLoading.value = true
  try {
    thread.value = await messageApi.thread(currentPeer.value.peerId, currentPeer.value.courseId)
    await nextTick()
    if (threadRef.value) threadRef.value.scrollTop = threadRef.value.scrollHeight
  } finally {
    threadLoading.value = false
  }
}

async function loadAll() {
  await Promise.all([loadConversations(), loadUnread()])
  if (currentPeer.value) await loadThread()
}

function selectConversation(c) {
  currentPeer.value = c
  replyTo.value = null
  newContent.value = ''
  loadThread()
  // 标记已读
  messageApi.markRead(c.peerId, c.courseId).then(() => {
    c.unreadCount = 0
    loadUnread()
  })
}

function onReply(msg) {
  replyTo.value = msg
}

async function onSend() {
  if (!newContent.value.trim() || !currentPeer.value) return
  const payload = {
    receiverId: currentPeer.value.peerId,
    courseId: currentPeer.value.courseId,
    parentId: replyTo.value?.id || null,
    content: newContent.value.trim()
  }
  try {
    await messageApi.send(payload)
    newContent.value = ''
    replyTo.value = null
    ElMessage.success('已发送')
    await loadThread()
    loadConversations()
  } catch (e) {
    // request.js 已经弹过
  }
}

function openNewDialog() {
  newForm.value = { receiverId: null, content: '' }
  newDialog.value = true
  if (!peers.value.length) loadPeers()
}

async function onSendNew() {
  if (!canSubmitNew.value) return
  try {
    await messageApi.send({
      receiverId: newForm.value.receiverId,
      content: newForm.value.content.trim()
    })
    ElMessage.success('已发送')
    newDialog.value = false
    await loadAll()
  } catch (e) { /* ignore */ }
}

onMounted(loadAll)

// 当 store 还没有 userInfo 时（例如刷新页面）需要等待
watch(() => userStore.userInfo, (u) => {
  if (u?.id && !conversations.value.length) loadAll()
})
</script>

<style lang="scss" scoped>
.msg-wrap {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: $space-4;
  height: calc(100vh - #{$layout-header-height} - 48px - 80px);
  min-height: 520px;
}

.msg-side {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.msg-side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: $space-3 $space-4;
  border-bottom: 1px solid $color-border-light;
}
.msg-side-title {
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
}
.msg-empty-tip {
  padding: $space-6;
  color: $color-text-secondary;
  text-align: center;
  font-size: $font-size-sm;
}
.msg-loading {
  padding: $space-4;
}

.msg-conv-list {
  list-style: none;
  margin: 0;
  padding: 0;
  overflow-y: auto;
  flex: 1;
}
.msg-conv-item {
  display: flex;
  align-items: flex-start;
  gap: $space-3;
  padding: $space-3 $space-4;
  cursor: pointer;
  border-bottom: 1px solid $color-border-light;
  transition: background $duration-base $ease-out;
  position: relative;
  &:hover { background: $color-bg-hover; }
  &.active { background: rgba(37, 99, 235, 0.08); }
}
.msg-conv-avatar {
  flex-shrink: 0;
  background: $color-primary;
  color: #fff;
  font-weight: $font-weight-medium;
}
.msg-conv-body {
  flex: 1;
  min-width: 0;
}
.msg-conv-top {
  display: flex;
  align-items: center;
  gap: $space-2;
  font-size: $font-size-sm;
  margin-bottom: 2px;
}
.msg-conv-name {
  font-weight: $font-weight-medium;
  color: $color-text-primary;
}
.msg-conv-tag {
  font-size: $font-size-xs;
  padding: 0 6px;
  border-radius: $radius-sm;
  background: $color-bg-page;
  color: $color-text-secondary;
  border: 1px solid $color-border-light;
}
.msg-conv-time {
  margin-left: auto;
  color: $color-text-placeholder;
  font-size: $font-size-xs;
  flex-shrink: 0;
}
.msg-conv-sub {
  display: flex;
  gap: $space-2;
  align-items: baseline;
  font-size: $font-size-sm;
  color: $color-text-secondary;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.msg-conv-course {
  color: $color-primary;
  flex-shrink: 0;
}
.msg-conv-content {
  overflow: hidden;
  text-overflow: ellipsis;
}
.msg-conv-badge {
  position: absolute;
  right: $space-3;
  top: $space-3;
}

.msg-main {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.msg-thread-head {
  padding: $space-3 $space-4;
  border-bottom: 1px solid $color-border-light;
  background: $color-bg-page;
}
.msg-thread-title {
  display: flex;
  gap: $space-2;
  align-items: center;
}
.msg-thread-name {
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
}
.msg-thread-role {
  font-size: $font-size-xs;
  padding: 0 6px;
  border-radius: $radius-sm;
  background: $color-primary;
  color: #fff;
}
.msg-thread-course {
  color: $color-text-secondary;
  font-size: $font-size-sm;
}

.msg-thread {
  flex: 1;
  overflow-y: auto;
  padding: $space-4 $space-5;
}

.msg-input {
  border-top: 1px solid $color-border-light;
  padding: $space-3 $space-4;
  background: $color-bg-page;
}
.msg-reply-tip {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  background: $color-bg-card;
  border-left: 3px solid $color-primary;
  padding: $space-2 $space-3;
  margin-bottom: $space-2;
  border-radius: 0 $radius-sm $radius-sm 0;
}
.msg-input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: $space-2;
}
.msg-input-tip {
  color: $color-text-placeholder;
  font-size: $font-size-xs;
}
</style>