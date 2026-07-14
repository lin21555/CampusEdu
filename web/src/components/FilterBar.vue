<template>
  <div class="filter-bar">
    <div class="filter-bar-left">
      <slot />
    </div>
    <div class="filter-bar-right">
      <slot name="actions" />
    </div>
  </div>
</template>

<script setup>
/**
 * FilterBar
 * 列表页筛选条（高度 56px、底部 1px 描边）
 *
 * 用法：
 *   <FilterBar>
 *     <el-input ... />
 *     <el-select ... />
 *     <template #actions>
 *       <el-button @click="onReset">重置</el-button>
 *     </template>
 *   </FilterBar>
 */
</script>

<style lang="scss" scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: $space-3;
  min-height: 56px;
  padding: $space-3 $space-4;
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  margin-bottom: $space-3;
}

.filter-bar-left {
  display: flex;
  align-items: center;
  gap: $space-2;
  flex: 1;
  flex-wrap: wrap;
}

.filter-bar-right {
  display: flex;
  align-items: center;
  gap: $space-2;
  flex-shrink: 0;
}
</style>
