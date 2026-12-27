<!-- 登录页：账号密码登录，成功后跳回原页面或云盘主页。 -->
<template>
  <div class="login-page">
    <el-card class="login-card">
      <div class="login-head">
        <el-icon :size="40" color="#409eff"><Cloudy /></el-icon>
        <h1>私人云盘</h1>
        <p>登录后管理你的文件</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="onLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" size="large" autocomplete="username" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock"
            size="large" show-password autocomplete="current-password" @keyup.enter="onLogin"
          />
        </el-form-item>
        <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="onLogin">
          登录
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Cloudy, Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 提交登录。
async function onLogin() {
  try { await formRef.value.validate() } catch { return }
  loading.value = true
  try {
    await auth.login(form.username.trim(), form.password)
    router.push(route.query.redirect || '/drive')
  } catch { /* 拦截器已提示错误 */ } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100%; display: flex; align-items: center; justify-content: center; padding: 20px;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 55%, #2b6cb0 100%);
}
.login-card { width: 380px; max-width: 100%; border-radius: 14px; padding: 10px 8px; }
.login-head { text-align: center; margin-bottom: 24px; }
.login-head h1 { margin: 10px 0 4px; font-size: 24px; }
.login-head p { margin: 0; color: #909399; font-size: 14px; }
.login-btn { width: 100%; }
</style>
