import { wsTicketApi } from './api';

export interface WsEnvelope {
  type: string;
  payload?: Record<string, unknown>;
}

export function subscribeChannel(
  subscribeType: 'subscribe.event' | 'subscribe.playlist' | 'subscribe.device',
  payload: Record<string, string>,
  onMessage: (msg: WsEnvelope) => void,
): () => void {
  let socket: WebSocket | null = null;
  let closed = false;

  (async () => {
    try {
      const { ticket } = await wsTicketApi.create();
      if (closed) return;
      const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
      socket = new WebSocket(`${proto}//${window.location.host}/ws?ticket=${encodeURIComponent(ticket)}`);
      socket.onopen = () => {
        socket?.send(JSON.stringify({ type: subscribeType, payload }));
      };
      socket.onmessage = (ev) => {
        try {
          const data = JSON.parse(ev.data) as WsEnvelope;
          onMessage(data);
        } catch {
          // ignore malformed frames
        }
      };
    } catch {
      // ignore initial connection failure
    }
  })();

  return () => {
    closed = true;
    socket?.close();
  };
}
