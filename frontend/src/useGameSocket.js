import { useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";
import { WS_URL } from "./config";

function useGameSocket(gameCode, onEvent, onConnected) {
  const [connected, setConnected] = useState(false);
  const onEventRef = useRef(onEvent);
  const onConnectedRef = useRef(onConnected);

  useEffect(() => {
    onEventRef.current = onEvent;
  }, [onEvent]);

  useEffect(() => {
    onConnectedRef.current = onConnected;
  }, [onConnected]);

  useEffect(() => {
    if (!gameCode) return;

    let active = true;
    let synchronizing = false;
    const queuedEvents = [];

    const client = new Client({
      brokerURL: WS_URL,
      reconnectDelay: 3000,
      onConnect: () => {
        if (!active) return;

        setConnected(true);
        synchronizing = Boolean(onConnectedRef.current);

        client.subscribe(`/topic/game/${gameCode}`, (frame) => {
          const event = JSON.parse(frame.body);
          if (synchronizing) {
            queuedEvents.push(event);
          } else {
            onEventRef.current(event);
          }
        });

        if (!synchronizing) return;

        void (async () => {
          let retrySnapshot;
          do {
            queuedEvents.length = 0;
            try {
              await onConnectedRef.current?.();
            } catch (error) {
              console.error("Game state recovery failed:", error);
              break;
            }
            retrySnapshot = queuedEvents.length > 0;
          } while (active && retrySnapshot);

          synchronizing = false;
          for (const event of queuedEvents.splice(0)) {
            onEventRef.current(event);
          }
        })();
      },
      onWebSocketClose: () => {
        if (active) setConnected(false);
      },
    });

    client.activate();

    return () => {
      active = false;
      client.deactivate();
    };
  }, [gameCode]);

  return connected;
}

export default useGameSocket;