import axios from "axios";
import type {
  Draft,
  DraftPick,
  League,
  MonitorStatus,
  Page,
  Player,
  Recommendation,
  SleeperUser,
} from "./types";

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

const http = axios.create({ baseURL: API_BASE_URL });

export const api = {
  resolveSleeperUser: (username: string) =>
    http.get<SleeperUser>("/api/v1/leagues/resolve-user", { params: { username } }).then((r) => r.data),

  syncLeagues: (username: string, season: number) =>
    http.post<League[]>("/api/v1/leagues/sync", { username, season }).then((r) => r.data),

  getLeagues: (season?: number) =>
    http
      .get<Page<League>>("/api/v1/leagues", { params: { season, size: 50 } })
      .then((r) => r.data.content),

  getDraftForLeague: (leagueId: string) =>
    http.get<Draft>(`/api/v1/leagues/${leagueId}/draft`).then((r) => r.data),

  getDraft: (draftId: string) => http.get<Draft>(`/api/v1/drafts/${draftId}`).then((r) => r.data),

  getPicks: (draftId: string, sleeperUserId?: string) =>
    http
      .get<DraftPick[]>(`/api/v1/drafts/${draftId}/picks`, { params: { sleeperUserId } })
      .then((r) => r.data),

  getRecommendations: (draftId: string) =>
    http.get<Recommendation[]>(`/api/v1/drafts/${draftId}/recommendations`).then((r) => r.data),

  startMonitor: (draftId: string, sleeperUserId: string) =>
    http
      .post<MonitorStatus>(`/api/v1/drafts/${draftId}/start-monitor`, { sleeperUserId })
      .then((r) => r.data),

  stopMonitor: (draftId: string) =>
    http.post<MonitorStatus>(`/api/v1/drafts/${draftId}/stop-monitor`).then((r) => r.data),

  getPlayers: (params: { position?: string; team?: string; page?: number; size?: number }) =>
    http.get<Page<Player>>("/api/v1/players", { params }).then((r) => r.data),
};
