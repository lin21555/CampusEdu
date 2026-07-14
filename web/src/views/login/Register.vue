<template>
  <div class="register-page">
    <div class="register-card">
      <div class="register-header">
        <h1 class="register-title">学生注册</h1>
        <p class="register-subtitle">注册成功后默认拥有「学生」角色</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        size="large"
        class="register-form"
        @keyup.enter="onRegister"
      >
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名（3-20 字符）" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码（6-30 字符）" show-password />
        </el-form-item>
        <el-form-item prop="confirm">
          <el-input v-model="form.confirm" type="password" placeholder="确认密码" show-password />
        </el-form-item>
        <el-form-item prop="realName">
          <el-input v-model="form.realName" placeholder="真实姓名（选填）" />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            class="register-btn"
            @click="onRegister"
          >
            注册
          </el-button>
        </el-form-item>
      </el-form>

      <div class="register-footer">
        <span>已有账号？</span>
        <router-link :to="{ name: 'Login' }" class="register-link">去登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  confirm: '',
  realName: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度 3-20', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度 6-30', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        if (value !== form.password) cb(new Error('两次输入的密码不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}

async function onRegister() {
  await formRef.value.validate()
  loading.value = true
  try {
    await userStore.register({
      username: form.username,
      password: form.password,
      realName: form.realName || null
    })
    ElMessage.success('注册成功，请登录')
    router.push({ name: 'Login' })
  } catch (e) {
    // 错误已由 request 拦截器弹 ElMessage
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.register-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(ellipse at top right, $color-primary-50 0%, transparent 50%),
    $color-bg-page;
  padding: $space-4;
}

.register-card {
  width: 100%;
  max-width: 420px;
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-lg;
  box-shadow: $shadow-md;
  padding: $space-8;
}

.register-header {
  text-align: center;
  margin-bottom: $space-6;
}

.register-title {
  font-size: $font-size-2xl;
  font-weight: $font-weight-semibold;
  color: $color-text-primary;
  margin: 0 0 $space-1 0;
  line-height: $line-height-tight;
}

.register-subtitle {
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin: 0;
}

.register-form {
  margin-bottom: $space-2;
}

.register-btn {
  width: 100%;
  height: 40px;
  font-size: $font-size-base;
  font-weight: $font-weight-medium;
}

.register-footer {
  text-align: center;
  font-size: $font-size-sm;
  color: $color-text-secondary;
  margin-top: $space-4;
}

.register-link {
  color: $color-primary;
  text-decoration: none;
  margin-left: $space-1;
  &:hover { color: $color-primary-hover; }
}
</style>
