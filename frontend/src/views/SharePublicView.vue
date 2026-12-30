<!-- 公开分享页（免登录）：有提取码先输提取码，文件夹可浏览子目录，文件可预览/下载。 -->
<template>
  <div class="public-page">
    <header class="public-head">
      <el-icon :size="24" color="#409eff"><Cloudy /></el-icon>
      <span>私人云盘 · 文件分享</span>
    </header>

    <main class="public-main">
      <!-- 加载失败（链接不存在/已过期） -->
      <el-card v-if="fatalError" class="center-card">
        <el-result icon="error" title="分享不可用" :sub-title="fatalError" />
      </el-card>

      <!-- 输入提取码 -->
      <el-card v-else-if="needCode" class="center-card">
        <div class="code-box">
          <el-icon :size="44" color="#e6a23c"><Lock /></el-icon>
          <h2>{{ info?.itemName || '分享文件' }}</h2>
          <p>该分享设置了提取码，请输入后查看</p>
          <el-input
            v-model="codeInput" placeholder="请输入提取码" size="large" class="code-input"
            @keyup.enter="verifyCode"
          />
          <el-button type="primary" size="large" class="code-btn" :loading="verifying" @click="verifyCode">
            查看文件
          </el-button>
        </div>
      </el-card>

      <!-- 分享内容 -->
      <el-card v-else-if="info" v-loading="loading">
        <div class="share-head">
          <div>
            <h2>{{ info.itemName }}</h2>
            <p class="share-meta">
              {{ info.isFolder ? '文件夹' : formatSize(info.size) }}
              · {{ info.expireAt ? formatTime(info.expireAt) + ' 前有效' : '永久有效' }}
            </p>
          </div>
          <el-button v-if="!info.isFolder" type="primary" :icon="Download" @click="downloadRootFile">
            下载文件
          </el-button>
        </div>

        <!-- 单文件分享 -->
        <div v-if="!info.isFolder" class="single-file">
          <el-icon :size="72" color="#409eff"><Document /></el-icon>
          <div class="single-name">{{ info.itemName }}</div>
          <div class="single-size">{{ formatSize(info.size) }}</div>
          <div>
            <el-button @click="previewRootFile">在线预览</el-button>
            <el-button type="primary" :icon="Download" @click="downloadRootFile">下载</el-button>
          </div>
        </div>

        <!-- 文件夹分享：面包屑 + 文件列表 -->
        <template v-else>
          <el-breadcrumb class="breadcrumb" separator="/">
            <el-breadcrumb-item><a @click="goToCrumb('')">{{ info.itemName }}</a></el-breadcrumb-item>
            <el-breadcrumb-item v-for="crumb in breadcrumb" :key="crumb.id">
              <a @click="goToCrumb(crumb.id)">{{ crumb.name }}</a>
            </el-breadcrumb-item>
          </el-breadcrumb>
          <FileBrowser
            :items="items" view-mode="list" :loading="loading"
            :actions="['preview', 'download']"
            @open="onOpen" @action="onAction"
          />
        </template>
      </el-card>
    </main>

    <PreviewDialog
      v-model="previewVisible" :item="currentItem"
      :loader="(item) => downloadPublicShare(token, item.id, extractCode, true)"
      :stream-url="(item) => streamPublicShareUrl(token, item.id, extractCode)"
      @download="onDownload"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Cloudy, Document, Download, Lock } from '@element-plus/icons-vue'
import FileBrowser from '@/components/FileBrowser.vue'
import PreviewDialog from '@/components/PreviewDialog.vue'
import { downloadPublicShare, getPublicShare, listPublicShare, streamPublicShareUrl } from '@/api/share'
import { formatSize, formatTime } from '@/utils/format'
import { saveBlob } from '@/utils/file'

const route = useRoute()
const token = route.params.token

const info = ref(null) // 分享信息 {itemName, isFolder, size, hasExtractCode, expireAt}
const items = ref([])
const breadcrumb = ref([])
const loading = ref(false)
const fatalError = ref('')
const needCode = ref(false)
const codeInput = ref('')
const verifying = ref(false)
// 提取码记在 sessionStorage，刷新页面不用重输。
const extractCode = ref(sessionStorage.getItem(`share-code-${token}`) || '')
const currentItem = ref(null)
const previewVisible = ref(false)

// 页面初始化：先拿分享信息，有提取码且没输过就停在提取码页。
async function init() {
  loading.value = true
  try {
    info.value = await getPublicShare(token, extractCode.value)
    if (info.value.hasExtractCode && !extractCode.value) {
      needCode.value = true
      return
    }
    await enterShare()
  } catch (e) {
    // 带了旧提取码但不对时，回到提取码输入页；其他错误显示不可用。
    if (extractCode.value) {
      extractCode.value = ''
      sessionStorage.removeItem(`share-code-${token}`)
      needCode.value = true
      try { info.value = await getPublicShare(token, '') } catch { /* 忽略 */ }
    } else {
      fatalError.value = e.message || '链接不存在或已过期'
    }
  } finally {
    loading.value = false
  }
}

// 校验提取码：文件夹用列表接口验，单文件用信息接口验。
async function verifyCode() {
  const code = codeInput.value.trim()
  if (!code) return
  verifying.value = true
  try {
    if (info.value?.isFolder) {
      const data = await listPublicShare(token, '', code)
      items.value = data.items || []
      breadcrumb.value = data.breadcrumb || []
    } else {
      info.value = await getPublicShare(token, code)
    }
    extractCode.value = code
    sessionStorage.setItem(`share-code-${token}`, code)
    needCode.value = false
  } catch { /* 拦截器已提示提取码错误 */ } finally {
    verifying.value = false
  }
}

// 进入分享：文件夹加载根目录列表。
async function enterShare() {
  if (info.value?.isFolder) await loadList('')
}
// 加载分享文件夹的某一层。
async function loadList(parentId) {
  loading.value = true
  try {
    const data = await listPublicShare(token, parentId, extractCode.value)
    items.value = data.items || []
    breadcrumb.value = data.breadcrumb || []
  } catch (e) {
    if (info.value?.hasExtractCode) needCode.value = true
    else fatalError.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}
function goToCrumb(id) {
  loadList(id)
}
// 打开：文件夹进子目录，文件预览。
function onOpen(item) {
  if (item.isFolder) loadList(item.id)
  else {
    currentItem.value = item
    previewVisible.value = true
  }
}
function onAction(cmd, item) {
  if (cmd === 'preview') onOpen(item)
  else if (cmd === 'download') onDownload(item)
}
// 下载分享文件（带提取码头）。
async function onDownload(item) {
  if (!item || item.isFolder) return
  try {
    saveBlob(await downloadPublicShare(token, item.id, extractCode.value, false), item.name)
  } catch { /* 拦截器已提示 */ }
}
// 单文件分享没有 itemId 字段约定，下载时 itemId 传空字符串由后端按分享根文件处理？
// 契约下载路径需要 itemId，这里优先用 info.itemId（若后端返回），否则传 0。
function rootFileItem() {
  return {
    id: info.value.itemId ?? 0,
    name: info.value.itemName,
    isFolder: false,
    size: info.value.size,
    mimeType: info.value.mimeType || '',
    category: info.value.category || 'other'
  }
}
function downloadRootFile() {
  onDownload(rootFileItem())
}
function previewRootFile() {
  currentItem.value = rootFileItem()
  previewVisible.value = true
}

onMounted(init)
</script>

<style scoped>
.public-page { min-height: 100%; background: #f5f7fa; }
.public-head {
  display: flex; align-items: center; gap: 10px; padding: 16px 24px;
  background: #fff; border-bottom: 1px solid #e4e7ed; font-size: 17px; font-weight: 600;
}
.public-main { max-width: 960px; margin: 28px auto; padding: 0 16px 40px; }
.center-card { max-width: 460px; margin: 60px auto 0; }
.code-box { text-align: center; padding: 16px 8px; }
.code-box h2 { margin: 14px 0 6px; word-break: break-all; }
.code-box p { color: #909399; margin: 0 0 20px; }
.code-input { margin-bottom: 14px; text-align: center; }
.code-btn { width: 100%; }
.share-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; margin-bottom: 16px; }
.share-head h2 { margin: 0 0 6px; word-break: break-all; }
.share-meta { margin: 0; color: #909399; font-size: 13px; }
.single-file { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 36px 0; }
.single-name { font-size: 16px; font-weight: 500; word-break: break-all; text-align: center; }
.single-size { color: #909399; }
.breadcrumb { margin-bottom: 16px; }
.breadcrumb a { cursor: pointer; }
.breadcrumb a:hover { color: #409eff; }
</style>
