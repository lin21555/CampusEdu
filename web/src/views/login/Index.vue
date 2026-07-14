<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <div class="login-logo">CE</div>
        <h1 class="login-title">在线课程学习平台</h1>
        <p class="login-subtitle">CampusEdu · 课设级单体应用</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        size="large"
        class="login-form"
        @keyup.enter="onLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="用户名"
            :prefix-icon="User"
            autocomplete="username"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            :prefix-icon="Lock"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            class="login-btn"
            @click="onLogin"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="login-footer">
        <span>还没有账号？</span>
        <router-link :to="{ name: 'Register' }" class="login-link">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 按角色跳默认首页
function defaultPathByRole(role) {
  if (role === 'ADMIN') return '/admin/dashboard'
  if (role === 'TEACHER') return '/teacher/dashboard'
  return '/home'
}

async function onLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await userStore.login(form)
    ElMessage.success(`欢迎回来，${data.userInfo.realName || data.userInfo.username}`)
    // 跳到 redirect 指定的页面（如果对当前角色合法），否则按角色跳默认页
    const redirect = route.query.redirect
    if (redirect) {
      router.push(redirect)
    } else {
      router.push(defaultPathByRole(data.userInfo.role))
    }
  } catch (e) {
    // 错误已由 request 拦截器弹 ElMessage
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(ellipse at top left, $color-primary-50 0%, transparent 50%),
    $color-bg-page;
  padding: $space-4;
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-lg;
  box-shadow: $shadow-md;
  padding: $space-8;
}

.login-header {
  text-align: center;
  margin-bottom: $space-8;
}

.login-logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  background: $color-primary;
  border-radius: $radius-base;
  color: $color-text-on-primary;
  font-weight: $font-weight-semibold;
  font-size: $font-size-lg;
  margin-bottom: $space-4;
}

.login-title {
  font-size: $font-size-2xl;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0 0 $space-1 0;
  line-height: $line-height-tight;
}

.login-subtitle {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin: 0;
}

.login-form {
  margin-bottom: $space-2;
}

.login-btn {
  width: 100%;
  height: 40px;
  font-size: $font-size-base;
  font-weight: $font-weight-medium;
}

.login-footer {
  text-align: center;
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin-top: $space-4;
}

.login-link {
  color: $color-primary;
  text-decoration: none;
  margin-left: $space-1;
  &:hover {
    color: $color-primary-hover;
  }
}
</style>
