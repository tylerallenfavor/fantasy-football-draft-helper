export interface Player {
  id: string;
  sleeperId: string;
  name: string;
  position: string;
  nflTeam: string | null;
  status: string | null;
  injuryStatus: string | null;
  age: number | null;
  yearsExp: number | null;
  adp: number | null;
  updatedAt: string;
}

export interface League {
  id: string;
  platform: string;
  externalId: string;
  name: string;
  scoringFormat: string;
  rosterPositions: string[];
  teamCount: number;
  season: number;
}

export interface Draft {
  id: string;
  leagueId: string;
  externalDraftId: string;
  status: string;
  startedAt: string | null;
}

export interface DraftPick {
  id: string;
  draftId: string;
  playerId: string | null;
  sleeperPlayerId: string | null;
  playerName: string | null;
  position: string | null;
  pickNumber: number;
  round: number;
  rosterSlot: number | null;
  pickedBy: string | null;
  isUserPick: boolean;
  pickedAt: string;
}

export interface Recommendation {
  playerId: string;
  sleeperPlayerId: string;
  playerName: string;
  position: string;
  nflTeam: string | null;
  projectedPoints: number;
  score: number;
  vor: number;
  scarcityBonus: number;
  needBonus: number;
  reasoning: string;
}

export interface SleeperUser {
  userId: string;
  username: string | null;
  displayName: string | null;
}

export interface MonitorStatus {
  draftId: string;
  monitoring: boolean;
  sleeperUserId: string | null;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
