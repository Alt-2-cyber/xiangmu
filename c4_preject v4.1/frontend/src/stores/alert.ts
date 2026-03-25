import { defineStore } from 'pinia'
import type { Alert } from '@/types'
import { Client } from '@stomp/stompjs'

function getWsUrl() {
  const isHttps = window.location.protocol === 'https:'
  const wsProtocol = isHttps ? 'wss' : 'ws'
  return `${wsProtocol}://${window.location.host}/ws/alerts`
}

export const useAlertStore = defineStore('alert', {
  state: () => ({
    alerts: [] as Alert[],
    unreadCount: 0,
    client: null as Client | null,
    connected: false,
    reconnecting: false,
    subscribed: false,
    reconnectCount: 0,
    lastConnectedAt: '',
    lastDisconnectedAt: '',
    lastError: '',
  }),

  getters: {
    criticalAlerts: (state) => state.alerts.filter((a) => a.level === 'critical'),
    highAlerts: (state) => state.alerts.filter((a) => a.level === 'high'),
  },

  actions: {
    addAlert(alert: Alert) {
      const exists = this.alerts.some((a) => a.id === alert.id)
      if (exists) {
        this.updateAlert(alert.id, alert)
        return
      }
      this.alerts.unshift(alert)
      if (alert.status === 'pending') {
        this.unreadCount++
      }
    },

    updateAlert(id: string, updates: Partial<Alert>) {
      const index = this.alerts.findIndex((a) => a.id === id)
      if (index !== -1) {
        const oldStatus = this.alerts[index].status
        this.alerts[index] = { ...this.alerts[index], ...updates }
        if (oldStatus === 'pending' && updates.status && updates.status !== 'pending') {
          this.unreadCount = Math.max(0, this.unreadCount - 1)
        }
      }
    },

    clearAlerts() {
      this.alerts = []
      this.unreadCount = 0
    },

    connectWebSocket() {
      if (this.client?.active) return

      this.client = new Client({
        brokerURL: getWsUrl(),
        reconnectDelay: 5000,
        heartbeatIncoming: 10000,
        heartbeatOutgoing: 10000,
        onConnect: () => {
          this.connected = true
          this.reconnecting = false
          this.lastConnectedAt = new Date().toISOString()
          this.lastError = ''

          if (!this.client) return
          this.client.subscribe('/topic/alerts', (frame) => {
            try {
              const raw = JSON.parse(frame.body)
              const alert: Alert = {
                id: raw.id || '',
                level: raw.level || 'low',
                title: raw.title || '',
                message: raw.message || '',
                source: raw.source || '',
                status: raw.status || 'pending',
                timestamp: raw.timestamp || '',
                eventId: raw.eventId || '',
                traceId: raw.traceId || '',
                aggregated: !!raw.aggregated,
                aggregationCount: raw.aggregationCount || 1,
              }
              this.addAlert(alert)
            } catch (e) {
              console.error('Parse stomp alert failed:', e)
            }
          })

          this.subscribed = true
          console.log('STOMP connected and subscribed: /topic/alerts')
        },
        onStompError: (frame) => {
          this.lastError = frame.headers['message'] || 'stomp error'
          console.error('STOMP error:', frame.headers['message'], frame.body)
        },
        onWebSocketError: (event) => {
          this.lastError = 'websocket error'
          console.error('WebSocket error:', event)
        },
        onDisconnect: () => {
          this.connected = false
          this.subscribed = false
          this.reconnectCount++
          this.lastDisconnectedAt = new Date().toISOString()
        },
      })

      this.client.activate()
    },

    disconnectWebSocket() {
      if (this.client) {
        this.client.deactivate()
        this.client = null
      }
      this.connected = false
      this.subscribed = false
    },
  },
})
