import { Client } from '@stomp/stompjs'
import { useEffect, useRef, useState } from 'react'
import SockJS from 'sockjs-client'
import { API_BASE } from '../api/client'
import type { LeaderboardUpdatedEvent, QuestionStartedEvent, StateEvent } from '../api/types'

export interface SessionSocketHandlers {
  onQuestion?: (event: QuestionStartedEvent) => void
  onState?: (event: StateEvent) => void
  onLeaderboard?: (event: LeaderboardUpdatedEvent) => void
  /** Called after every (re)connect, so the page can re-sync anything it missed while offline. */
  onConnected?: () => void
}

export type SocketStatus = 'connecting' | 'live' | 'offline'

/**
 * Subscribes to a session's live topics over STOMP/SockJS, authenticated with the JWT.
 * Reconnects automatically; handlers may change between renders without resubscribing.
 */
export function useSessionSocket(sessionId: string | undefined, token: string | null, handlers: SessionSocketHandlers) {
  const handlersRef = useRef(handlers)
  handlersRef.current = handlers
  const [status, setStatus] = useState<SocketStatus>('connecting')

  useEffect(() => {
    if (!sessionId || !token) return
    const client = new Client({
      webSocketFactory: () => new SockJS(`${API_BASE}/ws`),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 2500,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        setStatus('live')
        const base = `/topic/sessions/${sessionId}`
        client.subscribe(`${base}/questions`, (m) => handlersRef.current.onQuestion?.(JSON.parse(m.body)))
        client.subscribe(`${base}/state`, (m) => handlersRef.current.onState?.(JSON.parse(m.body)))
        client.subscribe(`${base}/leaderboard`, (m) => handlersRef.current.onLeaderboard?.(JSON.parse(m.body)))
        handlersRef.current.onConnected?.()
      },
      onWebSocketClose: () => setStatus('offline'),
      onStompError: () => setStatus('offline'),
    })
    setStatus('connecting')
    client.activate()
    return () => {
      void client.deactivate()
    }
  }, [sessionId, token])

  return status
}
