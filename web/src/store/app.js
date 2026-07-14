import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 应用 Store
 * - 侧边栏折叠状态
 * - 面包屑
 */
export const useAppStore = defineStore('app', () => {
  const siderCollapsed = ref(false)
  const breadcrumb = ref([])

  function toggleSider() {
    siderCollapsed.value = !siderCollapsed.value
  }

  function setBreadcrumb(list) {
    breadcrumb.value = list
  }

  return {
    siderCollapsed,
    breadcrumb,
    toggleSider,
    setBreadcrumb
  }
})
