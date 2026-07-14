<template>
  <div class="empty-state" :class="`empty-${type}`">
    <div class="empty-icon">
      <el-icon :size="64">
        <component :is="iconComponent" />
      </el-icon>
    </div>
    <p class="empty-text">{{ displayText }}</p>
    <el-button v-if="actionText" type="primary" @click="onAction">
      {{ actionText }}
    </el-button>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import {
  DocumentRemove, Search, Lock, Warning
} from '@element-plus/icons-vue'

const props = defineProps({
  type: {
    type: String,
    default: 'no-data',
    validator: (v) => ['no-data', 'no-search', 'no-permission', 'error'].includes(v)
  },
  description: { type: String, default: '' },
  actionText: { type: String, default: '' }
})
const emit = defineEmits(['action'])

const iconMap = {
  'no-data': DocumentRemove,
  'no-search': Search,
  'no-permission': Lock,
  'error': Warning
}
const iconComponent = computed(() => iconMap[props.type] || DocumentRemove)

const textMap = {
  'no-data': '暂无数据',
  'no-search': '没有匹配的搜索结果',
  'no-permission': '您没有访问该内容的权限',
  'error': '加载失败，请重试'
}
const displayText = computed(() => props.description || textMap[props.type])

function onAction() {
  emit('action')
}
</script>

<style lang="scss" scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 64px $space-6;
  text-align: center;
}

.empty-icon {
  color: $color-text-placeholder;
  margin-bottom: $space-4;
}

.empty-error .empty-icon {
  color: $color-danger;
}

.empty-text {
  font-size: $font-size-base;
  color: $color-text-secondary;
  margin: 0 0 $space-4 0;
  max-width: 20ch;
  line-height: $line-height-normal;
}
</style>
