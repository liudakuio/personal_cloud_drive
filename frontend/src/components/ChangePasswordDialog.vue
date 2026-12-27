<!-- 修改密码弹窗：校验旧密码、新密码长度与两次一致，成功后退出登录。 -->
<template>
  <el-dialog
    :model-value="modelValue" title="修改密码" width="min(420px, 94vw)"
    @update:model-value="$emit('update:modelValue', $event)" @open="reset"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="旧密码" prop="oldPassword">
        <el-input v-model="form.oldPassword" type="password" show-password autocomplete="current-password" />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input v-model="form.newPassword" type="password" show-password autocomplete="new-password" placeholder="至少 8 位" />
      </el-form-item>
      <el-form-item label="确认新密码" prop="confirmPassword">
        <el-input v-model="form.confirmPassword" type="password" show-password autocomplete="new-password" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="$emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">确认修改</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { changePassword } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

defineProps({ modelValue: { type: Boolean, default: false } })
const emit = defineEmits(['update:modelValue'])

const router = useRouter()
const auth = useAuthStore()
const formRef = ref(null)
const submitting = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

// 前端校验：必填、新密码至少 8 位、两次一致、新旧不同（后端还会再校验）。
const rules = {
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, message: '新密码至少 8 位', trigger: 'blur' },
    {
      validator: (rule, value, callback) =>
        value && value === form.oldPassword ? callback(new Error('新密码不能与旧密码相同')) : callback(),
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) =>
        value !== form.newPassword ? callback(new Error('两次输入的新密码不一致')) : callback(),
      trigger: 'blur'
    }
  ]
}

// 每次打开清空表单。
function reset() {
  form.oldPassword = ''
  form.newPassword = ''
  form.confirmPassword = ''
}

// 提交修改，成功后退出登录跳登录页。
async function submit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await changePassword(form.oldPassword, form.newPassword)
    emit('update:modelValue', false)
    ElMessage.success('密码修改成功，请用新密码重新登录')
    auth.logout()
    router.push('/login')
  } catch { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}
</script>
