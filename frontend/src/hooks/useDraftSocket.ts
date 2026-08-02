import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";
import { useEffect, useRef, useState } from "react";
import { API_BASE_URL } from "../api/client";
import type { Recommendation } from "../api/types";

export function useDraftSocket(draftId: string | null, onRecommendations: (recs: Recommendation[]) => void) {
  const [connected, setConnected] = useState(false);
  const onRecommendationsRef = useRef(onRecommendations);
  onRecommendationsRef.current = onRecommendations;

  useEffect(() => {
    if (!draftId) return;

    const client = new Client({
      webSocketFactory: () => new SockJS(`${API_BASE_URL}/ws`),
      reconnectDelay: 3000,
      onConnect: () => {
        setConnected(true);
        client.subscribe(`/topic/draft/${draftId}/recommendations`, (message) => {
          onRecommendationsRef.current(JSON.parse(message.body) as Recommendation[]);
        });
      },
      onDisconnect: () => setConnected(false),
      onStompError: () => setConnected(false),
    });

    client.activate();
    return () => {
      client.deactivate();
    };
  }, [draftId]);

  return { connected };
}
