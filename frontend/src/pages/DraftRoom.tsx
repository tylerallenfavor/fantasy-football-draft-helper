import { useCallback, useEffect, useState } from "react";
import { api } from "../api/client";
import { useDraftSocket } from "../hooks/useDraftSocket";
import type { Draft, DraftPick, League, Recommendation } from "../api/types";
import { RecommendationsPanel } from "../components/RecommendationsPanel";
import { BigBoard } from "../components/BigBoard";
import { RosterPanel } from "../components/RosterPanel";
import { PickFeed } from "../components/PickFeed";

interface Props {
  draft: Draft;
  league: League;
  sleeperUserId: string;
  onExit: () => void;
}

export function DraftRoom({ draft: initialDraft, league, sleeperUserId, onExit }: Props) {
  const [draft, setDraft] = useState(initialDraft);
  const [picks, setPicks] = useState<DraftPick[]>([]);
  const [recommendations, setRecommendations] = useState<Recommendation[]>([]);
  const [monitoring, setMonitoring] = useState(false);
  const [busy, setBusy] = useState(false);

  const refresh = useCallback(async () => {
    const [freshDraft, freshPicks, freshRecs] = await Promise.all([
      api.getDraft(draft.id),
      api.getPicks(draft.id, sleeperUserId),
      api.getRecommendations(draft.id),
    ]);
    setDraft(freshDraft);
    setPicks(freshPicks);
    setRecommendations(freshRecs);
  }, [draft.id, sleeperUserId]);

  useEffect(() => {
    refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const { connected } = useDraftSocket(draft.id, (recs) => {
    setRecommendations(recs);
    api.getPicks(draft.id, sleeperUserId).then(setPicks);
  });

  async function handleToggleMonitor() {
    setBusy(true);
    try {
      if (monitoring) {
        await api.stopMonitor(draft.id);
        setMonitoring(false);
      } else {
        await api.startMonitor(draft.id, sleeperUserId);
        setMonitoring(true);
      }
    } finally {
      setBusy(false);
    }
  }

  const totalPicks = picks.length;
  const round = Math.floor(totalPicks / league.teamCount) + 1;

  return (
    <div className="draft-room">
      <header className="draft-header">
        <div>
          <button className="link-button" onClick={onExit}>
            ← Leagues
          </button>
          <h1>{league.name}</h1>
          <span className="draft-status">
            {draft.status} · Round {round} · Pick {totalPicks + 1} ·{" "}
            <span className={connected ? "ws-dot connected" : "ws-dot"}>
              {connected ? "live" : "offline"}
            </span>
          </span>
        </div>
        <div className="draft-header-actions">
          <button onClick={refresh}>Refresh</button>
          <button onClick={handleToggleMonitor} disabled={busy} className="primary">
            {monitoring ? "Stop Monitoring" : "Start Monitoring"}
          </button>
        </div>
      </header>

      <div className="draft-layout">
        <div className="draft-col draft-col-left">
          <RecommendationsPanel recommendations={recommendations} />
          <PickFeed picks={picks} />
        </div>
        <div className="draft-col draft-col-center">
          <BigBoard recommendations={recommendations} />
        </div>
        <div className="draft-col draft-col-right">
          <RosterPanel league={league} picks={picks} />
        </div>
      </div>
    </div>
  );
}
