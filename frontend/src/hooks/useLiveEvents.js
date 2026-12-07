import { useEffect } from 'react';
import { Client } from '@stomp/stompjs';
import toast from 'react-hot-toast';

export default function useLiveEvents(userId) {
  useEffect(() => {
    if (!userId) return undefined;
    const client = new Client({
      brokerURL: import.meta.env.VITE_WS_URL || 'ws://localhost:8080/ws',
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      debug: () => {},
      onConnect: () => {
        client.subscribe('/topic/drives', (message) => {
          try {
            const event = JSON.parse(message.body);
            if (event.message) toast(event.message, { icon: '📢' });
          } catch { /* ignore malformed event payloads */ }
        });
        client.subscribe(`/topic/student/${userId}`, (message) => {
          try {
            const event = JSON.parse(message.body);
            if (event.message) toast.success(event.message);
          } catch { /* ignore malformed event payloads */ }
        });
      },
    });
    client.activate();
    return () => { client.deactivate(); };
  }, [userId]);
}
