<template>
  <div class="data-table">
    <el-skeleton v-if="loading" :rows="5" animated />
    <template v-else>
      <el-table
        :data="data"
        :border="false"
        :stripe="false"
        :row-height="48"
        :header-row-height="44"
        :empty-text="''"
        style="width: 100%"
        @selection-change="onSelectionChange"
      >
        <slot />
      </el-table>
      <EmptyState
        v-if="!loading && data.length === 0"
        type="no-data"
        :description="emptyText"
      />
      <div v-if="pagination && data.length > 0" class="data-table-pagination">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="pagination.total"
          :current-page="pagination.current"
          :page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="(p) => $emit('page', { current: p, size: pagination.size })"
          @size-change="(s) => $emit('page', { current: 1, size: s })"
        />
      </div>
    </template>
  </div>
</template>

<script setup>
import EmptyState from './EmptyState.vue'

defineProps({
  data: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  emptyText: { type: String, default: '暂无数据' },
  pagination: {
    type: Object,
    default: null
    // { current, size, total }
  }
})
defineEmits(['page', 'selection-change'])

function onSelectionChange(rows) {
  // 子组件需要监听的话用 @selection-change
}
</script>

<style lang="scss" scoped>
.data-table {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  overflow: hidden;
}

.data-table :deep(.el-table) {
  --el-table-header-bg-color: #{$color-bg-page};
  --el-table-header-text-color: #{$color-text-regular};
  --el-table-header-font-weight: 500;
  --el-table-row-hover-bg-color: #{$color-bg-hover};
  --el-table-border-color: #{$color-border-light};
  font-size: $font-size-base;
}

.data-table :deep(.el-table th.el-table__cell) {
  font-weight: $font-weight-medium;
  font-size: $font-size-base;
  background: $color-bg-page;
  color: $color-text-regular;
  border-bottom: 1px solid $color-border-base;
}

.data-table :deep(.el-table td.el-table__cell) {
  border-bottom: 1px solid $color-border-light;
  color: $color-text-primary;
}

.data-table :deep(.el-table .cell) {
  word-break: break-word;
}

.data-table-pagination {
  display: flex;
  justify-content: flex-end;
  padding: $space-4;
  border-top: 1px solid $color-border-light;
}
</style>
