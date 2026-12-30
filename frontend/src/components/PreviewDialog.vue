<!-- 预览弹窗：视频/音频走流式地址边下边播（大文件不用下完），图片/PDF/文本用 blob URL。 -->
<template>
  <el-dialog
    :model-value="modelValue" :title="item?.name || '预览'" width="min(900px, 94vw)"
    destroy-on-close @update:model-value="$emit('update:modelValue', $event)" @closed="cleanup"
  >
    <div v-loading="loading" class="preview-body">
      <el-result v-if="error" icon="warning" :title="error">
        <template #extra><el-button type="primary" @click="$emit('download', item)">下载文件</el-button></template>
      </el-result>
      <template v-else-if="type">
        <img v-if="type === 'image' && blobUrl" :src="blobUrl" class="preview-img" alt="" />
        <iframe v-else-if="type === 'pdf' && blobUrl" :src="blobUrl" class="preview-frame" title="PDF 预览" />
        <video v-else-if="type === 'video' && mediaUrl" :src="mediaUrl" controls preload="metadata" class="preview-media" />
        <audio v-else-if="type === 'audio' && mediaUrl" :src="mediaUrl" controls preload="metadata" class="preview-audio" />
        <pre v-else-if="type === 'text'" class="preview-text">{{ textContent }}</pre>
      </template>
      <el-result v-else icon="info" title="该文件类型不支持在线预览">
        <template #extra><el-button type="primary" @click="$emit('download', item)">下载文件</el-button></template>
      </el-result>
    </div>
    <template #footer>
      <el-button @click="$emit('update:modelValue', false)">关闭</el-button>
      <el-button type="primary" :icon="Download" @click="$emit('download', item)">下载</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { Download } from '@element-plus/icons-vue'
import { previewType } from '@/utils/file'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  item: { type: Object, default: null },
  // 加载 blob 的函数 (item) => Promise<Blob>，云盘页和公开分享页各传自己的。
  loader: { type: Function, required: true },
  // 视频/音频流式播放地址 (item) => string；不传则退回 blob 加载。
  streamUrl: { type: Function, default: null }
})
defineEmits(['update:modelValue', 'download'])

const loading = ref(false)
const error = ref('')
const type = ref(null)
const blobUrl = ref('')
const mediaUrl = ref('')
const textContent = ref('')

// 打开时加载预览内容。
watch(
  () => [props.modelValue, props.item],
  async ([open, item]) => {
    cleanup()
    if (!open || !item) return
    type.value = previewType(item)
    if (!type.value) return
    // 视频/音频直接给流式地址，浏览器边下边播、可拖进度，不等整文件下载。
    if ((type.value === 'video' || type.value === 'audio') && props.streamUrl) {
      mediaUrl.value = props.streamUrl(item)
      return
    }
    loading.value = true
    error.value = ''
    try {
      const blob = await props.loader(item)
      if (type.value === 'text') textContent.value = await blob.text()
      else blobUrl.value = URL.createObjectURL(blob)
    } catch (e) {
      error.value = e.message || '预览加载失败'
    } finally {
      loading.value = false
    }
  }
)

// 关闭时释放 blob URL，避免内存泄漏。
function cleanup() {
  if (blobUrl.value) URL.revokeObjectURL(blobUrl.value)
  blobUrl.value = ''
  mediaUrl.value = ''
  textContent.value = ''
  error.value = ''
}
</script>

<style scoped>
.preview-body { min-height: 200px; display: flex; align-items: center; justify-content: center; }
.preview-img { max-width: 100%; max-height: 70vh; object-fit: contain; }
.preview-frame { width: 100%; height: 70vh; border: none; }
.preview-media { max-width: 100%; max-height: 70vh; }
.preview-audio { width: 100%; }
.preview-text {
  width: 100%; max-height: 70vh; overflow: auto; margin: 0; padding: 14px;
  background: #f5f7fa; border-radius: 8px; font-size: 13px; white-space: pre-wrap; word-break: break-all;
}
</style>
