<template>
  <el-container class="app-layout">
    <!-- 侧边栏 -->
    <el-aside :width="siderWidth" class="app-sider">
      <div class="app-logo" @click="goHome">
        <span class="app-logo-mark">CE</span>
        <span v-show="!appStore.siderCollapsed" class="app-logo-text">CampusEdu</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="appStore.siderCollapsed"
        :collapse-transition="false"
        background-color="#0F172A"
        text-color="#CBD5E1"
        active-text-color="#FFFFFF"
        router
        class="app-menu"
      >
        <template v-for="item in menuItems" :key="item.path">
          <el-menu-item :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <template #title>{{ item.title }}</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶栏 -->
      <el-header class="app-header">
        <el-button
          :icon="appStore.siderCollapsed ? Expand : Fold"
          text
          @click="appStore.toggleSider()"
        />
        <div class="app-header-spacer" />
        <el-dropdown @command="onCommand">
          <span class="app-user-trigger">
            <div class="app-avatar" :style="avatarStyle" :title="userStore.userInfo?.realName || userStore.userInfo?.username">
              {{ avatarInitial }}
            </div>
            <span class="app-user-name">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <!-- 主内容 -->
      <el-main class="app-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import {
  ArrowDown, Expand, Fold,
  Odometer, User, Files, VideoCamera, ChatLineRound, ChatDotRound, DataAnalysis, House, Notebook, Setting, Menu, Document, Reading,
  Collection, EditPen, Management, TrophyBase, Warning
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { useAppStore } from '@/store/app'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

// 侧边栏宽度（折叠 64px / 展开 220px）
const siderWidth = computed(() => appStore.siderCollapsed ? '64px' : '220px')

// 头像：基于用户名首字符 + 稳定颜色，避免第三方头像服务 CORS / 网络抖动问题
const avatarInitial = computed(() => {
  const name = userStore.userInfo?.realName || userStore.userInfo?.username || '?'
  return name.trim().charAt(0).toUpperCase()
})
const avatarStyle = computed(() => {
  const seed = String(userStore.userInfo?.id ?? 0)
  let hash = 0
  for (const ch of seed) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0
  const hue = hash % 360
  return {
    background: `hsl(${hue}, 55%, 45%)`,
    color: '#fff'
  }
})

// 当前高亮菜单
const activeMenu = computed(() => route.path)

// 三角色侧边栏菜单
const menuMap = {
  ADMIN: [
    { path: '/admin/dashboard', title: '仪表盘', icon: Odometer },
    { path: '/admin/category', title: '课程分类', icon: Menu },
    { path: '/admin/courses', title: '课程审核', icon: Document }
  ],
  TEACHER: [
    { path: '/teacher/dashboard', title: '数据看板', icon: DataAnalysis },
    { path: '/teacher/courses', title: '课程管理', icon: Notebook },
    { path: '/teacher/chapter', title: '章节管理', icon: Files },
    { path: '/teacher/question', title: '题库管理', icon: Collection },
    { path: '/teacher/paper', title: '试卷管理', icon: Document },
    { path: '/teacher/exam', title: '考试管理', icon: Management },
    { path: '/teacher/messages', title: '留言中心', icon: ChatDotRound }
  ],
  STUDENT: [
    { path: '/home', title: '首页', icon: House },
    { path: '/courses', title: '课程中心', icon: Reading },
    { path: '/my-courses', title: '我的学习', icon: VideoCamera },
    { path: '/exam', title: '考试中心', icon: EditPen },
    { path: '/exam/records', title: '我的成绩', icon: TrophyBase },
    { path: '/wrong-book', title: '错题本', icon: Warning },
    { path: '/notes', title: '我的笔记', icon: Notebook },
    { path: '/messages', title: '留言中心', icon: ChatDotRound }
  ]
}
const menuItems = computed(() => menuMap[userStore.role] || [])

function goHome() {
  const home = menuItems.value[0]?.path || '/'
  router.push(home)
}

async function onCommand(cmd) {
  if (cmd === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
      userStore.clear()
      ElMessage.success('已退出登录')
      router.push({ name: 'Login' })
    } catch (e) { /* 取消 */ }
  }
}
</script>

<style lang="scss" scoped>
.app-layout {
  height: 100vh;
}

.app-sider {
  background: #0F172A;
  transition: width $duration-base $ease-out;
  overflow: hidden;
  border-right: 1px solid #1E293B;
}

.app-logo {
  height: $layout-header-height;
  display: flex;
  align-items: center;
  gap: $space-2;
  padding: 0 $space-4;
  color: #FFFFFF;
  cursor: pointer;
  border-bottom: 1px solid #1E293B;
  &-mark {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    background: $color-primary;
    border-radius: $radius-sm;
    font-weight: $font-weight-semibold;
    font-size: $font-size-sm;
    flex-shrink: 0;
  }
  &-text {
    font-weight: $font-weight-semibold;
    font-size: $font-size-md;
    white-space: nowrap;
  }
}

.app-menu {
  border-right: 0;
  --el-menu-bg-color: #0F172A;
  --el-menu-text-color: #CBD5E1;
  --el-menu-hover-bg-color: #1E293B;
  --el-menu-active-color: #FFFFFF;
}

.app-header {
  display: flex;
  align-items: center;
  background: $color-bg-card;
  border-bottom: 1px solid $color-border-base;
  padding: 0 $space-6;
  height: $layout-header-height;
}

.app-header-spacer {
  flex: 1;
}

.app-user-trigger {
  display: inline-flex;
  align-items: center;
  gap: $space-2;
  cursor: pointer;
  padding: $space-1 $space-2;
  border-radius: $radius-base;
  transition: background $duration-base $ease-out;
  &:hover {
    background: $color-bg-hover;
  }
}
.app-user-name {
  font-size: $font-size-base;
  color: $color-text-primary;
  font-weight: $font-weight-medium;
}

.app-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: $font-size-sm;
  font-weight: $font-weight-semibold;
  user-select: none;
  flex-shrink: 0;
}

.app-main {
  background: $color-bg-page;
  padding: $space-6;
  overflow-y: auto;
}
</style>
