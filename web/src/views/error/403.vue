<template>
  <div class="error-page">
    <div class="error-card">
      <div class="error-code">403</div>
      <h1 class="error-title">无权限访问</h1>
      <p class="error-desc">您没有访问该页面的权限，请联系管理员</p>
      <el-button type="primary" @click="goHome">返回首页</el-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

function goHome() {
  const role = userStore.role
  if (role === 'ADMIN') router.push('/admin/dashboard')
  else if (role === 'TEACHER') router.push('/teacher/dashboard')
  else if (role === 'STUDENT') router.push('/home')
  else router.push({ name: 'Login' })
}
</script>

<style lang="scss" scoped>
.error-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: $color-bg-page;
  padding: $space-4;
}

.error-card {
  text-align: center;
  max-width: 420px;
}

.error-code {
  font-family: $font-family-mono;
  font-size: 96px;
  font-weight: $font-weight-bold;
  color: $color-primary;
  line-height: 1;
  margin-bottom: $space-4;
}

.error-title {
  font-size: $font-size-2xl;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0 0 $space-2 0;
}

.error-desc {
  font-size: $font-size-base;
  color: $color-text-secondary;
  margin: 0 0 $space-6 0;
}
</style>
