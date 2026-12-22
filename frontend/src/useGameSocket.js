import { useEffect, useRef } from "react";
import { Client } from "@stomp/stompjs";
import { WS_URL } from "./config";

function useGameSocket(gameCode, onEvent, onConnected) {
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

    const client = new Client({
      brokerURL: WS_URL,
      onConnect: () => {
        client.subscribe(`/topic/game/${gameCode}`, (frame) => {
          onEventRef.current(JSON.parse(frame.body));
        });
        onConnectedRef.current?.();
      },
    });

    client.activate();
    return () => client.deactivate();
  }, [gameCode]);
}

export default useGameSocket;