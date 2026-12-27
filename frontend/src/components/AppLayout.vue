<!-- 主布局：左侧分类菜单 + 底部存储用量，顶部用户信息，中间放页面内容。 -->
<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="logo">
        <el-icon :size="26" color="#409eff"><Cloudy /></el-icon>
        <span>私人云盘</span>
      </div>
      <el-menu :default-active="activeMenu" class="menu" @select="onSelect">
        <el-menu-item v-for="c in categories" :key="c.value" :index="`category:${c.value}`">
          <el-icon><component :is="c.icon" /></el-icon>
          <span>{{ c.label }}</span>
        </el-menu-item>
        <el-divider class="menu-divider" />
        <el-menu-item index="shares">
          <el-icon><Share /></el-icon><span>我的分享</span>
        </el-menu-item>
        <el-menu-item index="trash">
          <el-icon><Delete /></el-icon><span>回收站</span>
        </el-menu-item>
      </el-menu>
      <div class="usage">
        <div class="usage-text">
          <span>存储空间</span>
          <span>{{ formatSize(usage.usedBytes) }} / {{ formatSize(usage.totalBytes) }}</span>
        </div>
        <el-progress :percentage="usagePercent" :stroke-width="8" :show-text="false" />
        <div class="usage-sub">{{ usage.fileCount }} 个文件 · {{ usage.folderCount }} 个文件夹</div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-title">{{ title }}</div>
        <el-dropdown @command="onUserCommand">
          <span class="user">
            <el-avatar :size="30">{{ (auth.username || '?').slice(0, 1).toUpperCase() }}</el-avatar>
            <span>{{ auth.username }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="changePassword">修改密码</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <main class="content">
        <slot />
      </main>
      <ChangePasswordDialog v-model="showChangePassword" />
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown, Cloudy, Delete, Document, Files, Headset, Picture, Share, VideoPlay, Grid
} from '@element-plus/icons-vue'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import { fetchUsage } from '@/api/drive'
import { useAuthStore } from '@/stores/auth'
import { formatSize } from '@/utils/format'

defineProps({ title: { type: String, default: '' } })

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

// 左侧分类菜单（全部/图片/文档/视频/音频/其他）。
const categories = [
  { value: 'all', label: '全部文件', icon: Files },
  { value: 'image', label: '图片', icon: Picture },
  { value: 'document', label: '文档', icon: Document },
  { value: 'video', label: '视频', icon: VideoPlay },
  { value: 'audio', label: '音频', icon: Headset },
  { value: 'other', label: '其他', icon: Grid }
]

// 当前高亮菜单项。
const activeMenu = computed(() => {
  if (route.path === '/trash') return 'trash'
  if (route.path === '/shares') return 'shares'
  return `category:${route.query.category || 'all'}`
})

// 菜单点击跳转。
function onSelect(index) {
  if (index === 'trash') router.push('/trash')
  else if (index === 'shares') router.push('/shares')
  else router.push({ path: '/drive', query: { category: index.slice('category:'.length) } })
}

// 存储用量，上传/删除后通过 usage-refresh 事件刷新。
const usage = ref({ usedBytes: 0, fileCount: 0, folderCount: 0, trashBytes: 0, totalBytes: 0 })
const usagePercent = computed(() =>
  usage.value.totalBytes ? Math.min(100, Math.round((usage.value.usedBytes / usage.value.totalBytes) * 100)) : 0
)
async function loadUsage() {
  try { usage.value = await fetchUsage() } catch { /* 拦截器已提示 */ }
}

// 修改密码弹窗开关。
const showChangePassword = ref(false)

// 用户菜单：修改密码 / 退出登录。
function onUserCommand(command) {
  if (command === 'changePassword') {
    showChangePassword.value = true
  } else if (command === 'logout') {
    auth.logout()
    router.push('/login')
  }
}

onMounted(() => {
  loadUsage()
  window.addEventListener('usage-refresh', loadUsage)
})
onBeforeUnmount(() => window.removeEventListener('usage-refresh', loadUsage))
</script>

<style scoped>
.layout { display: flex; height: 100%; }
.sidebar {
  width: 220px; flex-shrink: 0; display: flex; flex-direction: column;
  background: #fff; border-right: 1px solid #e4e7ed;
}
.logo { display: flex; align-items: center; gap: 10px; padding: 18px 20px; font-size: 18px; font-weight: 600; }
.menu { flex: 1; border-right: none; overflow-y: auto; }
.menu-divider { margin: 8px 16px; width: auto; }
.usage { padding: 16px 20px; border-top: 1px solid #e4e7ed; font-size: 13px; }
.usage-text { display: flex; justify-content: space-between; margin-bottom: 8px; color: #606266; }
.usage-sub { margin-top: 6px; color: #909399; font-size: 12px; }
.main { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.topbar {
  height: 56px; flex-shrink: 0; display: flex; align-items: center; justify-content: space-between;
  padding: 0 20px; background: #fff; border-bottom: 1px solid #e4e7ed;
}
.topbar-title { font-size: 16px; font-weight: 600; }
.user { display: flex; align-items: center; gap: 8px; cursor: pointer; outline: none; }
.content { flex: 1; overflow-y: auto; padding: 16px 20px; }
@media (max-width: 720px) {
  .sidebar { width: 64px; }
  .logo span, .menu :deep(.el-menu-item span), .usage { display: none; }
  .logo { justify-content: center; padding: 18px 0; }
}
</style>
