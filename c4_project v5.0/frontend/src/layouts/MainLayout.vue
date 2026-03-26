<template>
  <el-container class="main-layout">
    <!-- 侧边栏 -->
    <el-aside width="220px" class="sidebar">
      <div class="logo">
        <el-icon :size="32"><Aim /></el-icon>
        <span>OmniTrust</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#001529"
        text-color="#fff"
        active-text-color="#1890ff"
      >
        <el-sub-menu v-for="group in menuGroups" :key="group.key" :index="group.key">
          <template #title>
            <el-icon><component :is="group.icon" /></el-icon>
            <span>{{ group.title }}</span>
          </template>
          <el-menu-item
            v-for="item in group.items"
            :key="item.path"
            :index="item.path"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <!-- 主内容区 -->
    <el-container>
      <!-- 顶部栏 -->
      <el-header class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-popover placement="bottom" :width="520" trigger="click">
            <template #reference>
              <el-button text>Trace</el-button>
            </template>
            <el-table :data="traceTable" size="small" max-height="260">
              <el-table-column prop="at" label="Time" width="160" />
              <el-table-column prop="method" label="Method" width="80" />
              <el-table-column prop="status" label="Status" width="80" />
              <el-table-column prop="url" label="URL" show-overflow-tooltip />
              <el-table-column prop="traceId" label="TraceId" show-overflow-tooltip />
            </el-table>
          </el-popover>
          <!-- 告警通知 -->
          <el-badge :value="alertStore.unreadCount" :max="99" class="badge-item">
            <el-button :icon="Bell" circle @click="handleAlertClick" />
          </el-badge>
          <!-- 用户菜单 -->
          <el-dropdown @command="handleCommand">
            <span class="user-dropdown">
              <el-avatar :size="32" :icon="UserFilled" />
              <span class="username">{{ userStore.username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="settings">系统设置</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useAlertStore } from '@/stores/alert'
import { Aim, Bell, UserFilled } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'
import { getTraceRecords, type TraceRecord } from '@/utils/request'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const alertStore = useAlertStore()

// 菜单路由分组
const menuGroups = computed(() => {
  const mainRoute = router.options.routes.find((r) => r.path === '/')
  const children = (mainRoute?.children || []) as any[]
  const toItem = (r: any) => ({ path: `/${r.path}`, title: r.meta?.title || r.name, icon: r.meta?.icon || 'Menu' })

  const pick = (names: string[]) => children.filter((c) => names.includes(c.path)).map(toItem)

  return [
    { key: 'g1', title: '总览与监控', icon: 'Monitor', items: pick(['dashboard', 'alerts', 'siem', 'health-checks']) },
    { key: 'g2', title: '策略与防护', icon: 'Setting', items: pick(['policies', 'playbooks', 'risk-center', 'compliance']) },
    { key: 'g3', title: '攻防与取证', icon: 'Aim', items: pick(['attacks', 'ai-pentest', 'forensics', 'incident-center']) },
    { key: 'g4', title: '资产与情报', icon: 'DataLine', items: pick(['asset-inventory', 'threat-intel', 'evidences']) },
    { key: 'g5', title: '运维与管理', icon: 'Tools', items: pick(['audit-center', 'reports', 'users', 'api-keys', 'integrations', 'system-settings']) },
  ]
})

// 当前激活菜单
const activeMenu = computed(() => route.path)

// 当前页面标题
const currentTitle = computed(() => route.meta?.title || '')
const traceTable = ref<TraceRecord[]>([])
setInterval(() => {
  traceTable.value = getTraceRecords()
}, 1200)

// 处理告警点击
const handleAlertClick = () => {
  router.push('/alerts')
}

// 处理下拉菜单命令
const handleCommand = async (command: string) => {
  switch (command) {
    case 'profile':
      router.push('/users')
      break
    case 'settings':
      router.push('/system-settings')
      break
    case 'logout':
      try {
        await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning',
        })
        await userStore.logout()
        router.push('/login')
      } catch (error) {
        // 取消退出
      }
      break
  }
}

// 连接 WebSocket
onMounted(() => {
  // alertStore.connectWebSocket('ws://localhost:8080/ws/alerts')
})

// 断开 WebSocket
onUnmounted(() => {
  alertStore.disconnectWebSocket()
})
</script>

<style scoped lang="scss">
.main-layout {
  height: 100vh;
}

.sidebar {
  background-color: #001529;
  display: flex;
  flex-direction: column;
  height: 100vh;

  .logo {
    height: 64px;
    min-height: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    color: #fff;
    font-size: 20px;
    font-weight: bold;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  }

  .el-menu {
    border-right: none;
    flex: 1;
    overflow-y: auto;
    overflow-x: hidden;
    min-height: 0;
  }
}

.header {
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;

  .header-left {
    display: flex;
    align-items: center;
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 20px;

    .badge-item {
      cursor: pointer;
    }

    .user-dropdown {
      display: flex;
      align-items: center;
      gap: 8px;
      cursor: pointer;

      .username {
        font-size: 14px;
      }
    }
  }
}

.main-content {
  background: #f0f2f5;
  padding: 20px;
  overflow-y: auto;
}

// 过渡动画
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
