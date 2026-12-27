<!-- 分享弹窗：设置提取码和有效期，生成后显示完整链接并可一键复制。 -->
<template>
  <el-dialog
    :model-value="modelValue" title="分享文件" width="min(480px, 94vw)"
    @update:model-value="$emit('update:modelValue', $event)" @open="reset"
  >
    <div v-if="item" class="share-target">
      <el-icon :size="22" color="#e6a23c"><Folder v-if="item.isFolder" /><Document v-else /></el-icon>
      <span>{{ item.name }}</span>
    </div>

    <template v-if="!result">
      <el-form label-width="80px">
        <el-form-item label="提取码">
          <el-input v-model="extractCode" placeholder="留空表示无需提取码" maxlength="16" clearable>
            <template #append><el-button @click="randomCode">随机生成</el-button></template>
          </el-input>
        </el-form-item>
        <el-form-item label="有效期">
          <el-radio-group v-model="expireDays">
            <el-radio :value="0">永久</el-radio>
            <el-radio :value="1">1 天</el-radio>
            <el-radio :value="7">7 天</el-radio>
            <el-radio :value="30">30 天</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </template>

    <template v-else>
      <el-alert type="success" :closable="false" title="分享链接已生成" class="result-alert" />
      <el-input :model-value="shareLink" readonly>
        <template #append><el-button :icon="CopyDocument" @click="copyLink">复制链接</el-button></template>
      </el-input>
      <div v-if="result.hasExtractCode" class="result-code">提取码：<strong>{{ extractCode }}</strong>（请一并告知对方）</div>
      <div class="result-expire">有效期：{{ result.expireAt ? formatTime(result.expireAt) + ' 前有效' : '永久有效' }}</div>
    </template>

    <template #footer>
      <el-button @click="$emit('update:modelValue', false)">关闭</el-button>
      <el-button v-if="!result" type="primary" :loading="creating" @click="create">生成分享链接</el-button>
      <el-button v-else type="primary" @click="copyLink">复制链接</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { CopyDocument, Document, Folder } from '@element-plus/icons-vue'
import { createShare } from '@/api/share'
import { copyText } from '@/utils/file'
import { formatTime } from '@/utils/format'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  item: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'created'])

const extractCode = ref('')
const expireDays = ref(0) // 0 表示永久
const creating = ref(false)
const result = ref(null)

// 完整分享链接。
const shareLink = computed(() =>
  result.value ? `${location.origin}/share/${result.value.token}` : ''
)

// 每次打开重置表单。
function reset() {
  extractCode.value = ''
  expireDays.value = 0
  result.value = null
}
// 生成 4 位随机提取码。
function randomCode() {
  extractCode.value = Math.random().toString(36).slice(2, 6)
}
// 调用接口创建分享。
async function create() {
  if (!props.item) return
  creating.value = true
  try {
    result.value = await createShare(props.item.id, extractCode.value.trim(), expireDays.value)
    emit('created', result.value)
  } catch { /* 拦截器已提示 */ } finally {
    creating.value = false
  }
}
// 复制链接（含提取码时一并复制，方便直接发给对方）。
async function copyLink() {
  const text = result.value?.hasExtractCode
    ? `链接：${shareLink.value} 提取码：${extractCode.value}`
    : shareLink.value
  const ok = await copyText(text)
  ElMessage[ok ? 'success' : 'error'](ok ? '已复制到剪贴板' : '复制失败，请手动复制')
}
</script>

<style scoped>
.share-target { display: flex; align-items: center; gap: 10px; margin-bottom: 18px; font-weight: 500; word-break: break-all; }
.result-alert { margin-bottom: 14px; }
.result-code, .result-expire { margin-top: 12px; font-size: 14px; color: #606266; }
</style>
