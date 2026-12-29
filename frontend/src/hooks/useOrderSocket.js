import { useEffect, useRef } from 'react'
import { Client } from '@stomp/stompjs'

export function useOrderSocket({ topic, enabled, onMessage, onReconnect }) {
  const onMessageRef = useRef(onMessage)
  const onReconnectRef = useRef(onReconnect)
  onMessageRef.current = onMessage
  onReconnectRef.current = onReconnect

  useEffect(() => {
    const token = localStorage.getItem('cp_token')
    if (!enabled || !topic || !token) return

    let hasConnectedOnce = false
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const client = new Client({
      brokerURL: `${protocol}//${window.location.host}/ws`,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 4000,
      onConnect: () => {
        if (hasConnectedOnce && onReconnectRef.current) {
          onReconnectRef.current()
        }
        hasConnectedOnce = true
        client.subscribe(topic, (msg) => {
          try {
            const payload = JSON.parse(msg.body)
            onMessageRef.current?.(payload)
          } catch {
            onMessageRef.current?.({})
          }
        })
      },
    })

    client.activate()
    return () => {
      client.deactivate()
    }
  }, [topic, enabled])
}
