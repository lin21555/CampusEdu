<template>
  <div class="page-header">
    <div v-if="breadcrumb && breadcrumb.length" class="page-breadcrumb">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item
          v-for="(item, i) in breadcrumb"
          :key="i"
          :to="item.to"
        >
          {{ item.title }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>
    <div class="page-header-row">
      <div class="page-header-text">
        <h1 class="page-title">{{ title }}</h1>
        <p v-if="subtitle" class="page-subtitle">{{ subtitle }}</p>
      </div>
      <div v-if="$slots.default" class="page-header-actions">
        <slot />
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  breadcrumb: { type: Array, default: () => [] }
})
</script>

<style lang="scss" scoped>
.page-header {
  margin-bottom: $space-6;
}

.page-breadcrumb {
  margin-bottom: $space-2;
}

.page-header-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: $space-4;
}

.page-header-text {
  flex: 1;
  min-width: 0;
}

.page-title {
  font-size: $font-size-3xl;
  font-weight: $font-weight-semibold;
  line-height: $line-height-tight;
  color: $color-text-primary;
  margin: 0 0 $space-1 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.page-subtitle {
  font-size: $font-size-base;
  color: $color-text-secondary;
  margin: 0;
  max-width: 80ch;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.page-header-actions {
  display: flex;
  align-items: center;
  gap: $space-2;
  flex-shrink: 0;
}
</style>
