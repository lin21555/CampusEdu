import { defineStore } from 'pinia'
import { ref } from 'vue'
import { learnApi } from '@/api/learn'

/**
 * 学习域 Store
 * - 我的选课列表缓存
 * - 视频进度（按 videoId 缓存最新一次上报）
 */
export const useLearnStore = defineStore('learn', () => {
  const myCourses = ref([])
  const myCoursesLoaded = ref(false)

  /** 加载我的选课（带缓存） */
  async function loadMyCourses(force = false) {
    if (myCoursesLoaded.value && !force) return myCourses.value
    const list = await learnApi.myCourses()
    myCourses.value = list || []
    myCoursesLoaded.value = true
    return myCourses.value
  }

  /** 清空缓存（取消选课 / 重新登录时调用） */
  function reset() {
    myCourses.value = []
    myCoursesLoaded.value = false
  }

  return {
    myCourses,
    myCoursesLoaded,
    loadMyCourses,
    reset
  }
})