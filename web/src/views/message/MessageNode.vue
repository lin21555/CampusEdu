<template>
  <div class="msg-node" :class="`msg-depth-${depth}`">
    <div class="msg-bubble" :class="isMine ? 'mine' : 'peer'">
      <div class="msg-meta">
        <span class="msg-author">{{ message.senderName || ('#' + message.senderId) }}</span>
        <span v-if="message.senderRole" class="msg-role">{{ roleLabel(message.senderRole) }}</span>
        <span class="msg-time">{{ formatTime(message.createTime) }}</span>
      </div>
      <div class="msg-content">{{ message.content }}</div>
      <div class="msg-actions">
        <el-button v-if="depth < 2" text size="small" @click="$emit('reply', message)">
          回复
        </el-button>
      </div>
    </div>
    <div v-if="message.replies && message.replies.length" class="msg-replies">
      <MessageNode
        v-for="r in message.replies"
        :key="r.id"
        :message="r"
        :current-user-id="currentUserId"
        :depth="depth + 1"
        @reply="$emit('reply', $event)"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  message: { type: Object, required: true },
  currentUserId: { type: Number, default: 0 },
  depth: { type: Number, default: 0 }
})
defineEmits(['reply'])

const isMine = computed(() => props.message.senderId === props.currentUserId)

const roleLabel = (r) => (r === 'TEACHER' ? '教师' : r === 'STUDENT' ? '学生' : '管理员')

const formatTime = (t) => {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<style lang="scss" scoped>
.msg-node {
  margin-bottom: $space-3;
}
.msg-bubble {
  display: inline-block;
  max-width: 75%;
  padding: $space-2 $space-3;
  border-radius: $radius-base;
  border: 1px solid $color-border-light;
  background: $color-bg-page;
  position: relative;

  &.mine {
    background: rgba(37, 99, 235, 0.06);
    border-color: rgba(37, 99, 235, 0.18);
    margin-left: auto;
    display: block;
  }
}
.msg-depth-0 .msg-bubble.mine { width: fit-content; margin-left: auto; }
.msg-depth-1 .msg-bubble.mine { width: fit-content; margin-left: auto; }

.msg-meta {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: 4px;
  font-size: $font-size-xs;
  color: $color-text-secondary;
}
.msg-author {
  font-weight: $font-weight-medium;
  color: $color-text-primary;
}
.msg-role {
  padding: 0 6px;
  border-radius: $radius-sm;
  background: $color-bg-card;
  border: 1px solid $color-border-light;
}
.msg-content {
  color: $color-text-primary;
  font-size: $font-size-base;
  line-height: $line-height-relaxed;
  white-space: pre-wrap;
  word-break: break-word;
}
.msg-actions {
  margin-top: 4px;
  text-align: right;
}

.msg-replies {
  margin-top: $space-2;
  margin-left: $space-6;
  padding-left: $space-3;
  border-left: 2px solid $color-border-light;
}
</style>