import { useEffect, useRef } from "react";
import { Client } from "@stomp/stompjs";
import { WS_URL } from "./config";

function useGameSocket(gameCode, onEvent) {
  const onEventRef = useRef(onEvent);

  useEffect(() => {
    onEventRef.current = onEvent;
  }, [onEvent]);

  useEffect(() => {
    if (!gameCode) return;

    const client = new Client({
      brokerURL: WS_URL,
      onConnect: () => {
        client.subscribe(`/topic/game/${gameCode}`, (frame) => {
          onEventRef.current(JSON.parse(frame.body));
        });
      },
    });

    client.activate();

    return () => {
      client.deactivate();
    };
  }, [gameCode]);
}

export default useGameSocket;