import { defineStore } from 'pinia'
import type { Alert } from '@/types'

export const useAlertStore = defineStore('alert', {
  state: () => ({
    alerts: [] as Alert[],
    unreadCount: 0,
    ws: null as WebSocket | null,
    connected: false,
  }),

  getters: {
    criticalAlerts: (state) =>
      state.alerts.filter((a) => a.level === 'critical'),
    highAlerts: (state) => state.alerts.filter((a) => a.level === 'high'),
  },

  actions: {
    // 添加告警
    addAlert(alert: Alert) {
      this.alerts.unshift(alert)
      if (alert.status === 'pending') {
        this.unreadCount++
      }
    },

    // 更新告警
    updateAlert(id: string, updates: Partial<Alert>) {
      const index = this.alerts.findIndex((a) => a.id === id)
      if (index !== -1) {
        const oldStatus = this.alerts[index].status
        this.alerts[index] = { ...this.alerts[index], ...updates }
        if (oldStatus === 'pending' && updates.status !== 'pending') {
          this.unreadCount = Math.max(0, this.unreadCount - 1)
        }
      }
    },

    // 清除告警
    clearAlerts() {
      this.alerts = []
      this.unreadCount = 0
    },

    // 连接 WebSocket
    connectWebSocket(url: string) {
      if (this.ws) {
        this.ws.close()
      }

      this.ws = new WebSocket(url)

      this.ws.onopen = () => {
        console.log('WebSocket connected')
        this.connected = true
      }

      this.ws.onmessage = (event) => {
        try {
          const alert = JSON.parse(event.data) as Alert
          this.addAlert(alert)
        } catch (error) {
          console.error('Parse alert failed:', error)
        }
      }

      this.ws.onerror = (error) => {
        console.error('WebSocket error:', error)
      }

      this.ws.onclose = () => {
        console.log('WebSocket disconnected')
        this.connected = false
        // 自动重连
        setTimeout(() => {
          if (!this.connected) {
            this.connectWebSocket(url)
          }
        }, 5000)
      }
    },

    // 断开 WebSocket
    disconnectWebSocket() {
      if (this.ws) {
        this.ws.close()
        this.ws = null
        this.connected = false
      }
    },
  },
})
