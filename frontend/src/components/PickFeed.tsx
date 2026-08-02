import type { DraftPick } from "../api/types";

interface Props {
  picks: DraftPick[];
}

export function PickFeed({ picks }: Props) {
  const recent = [...picks].sort((a, b) => b.pickNumber - a.pickNumber).slice(0, 15);

  return (
    <div className="panel pick-feed">
      <h2>Recent Picks</h2>
      {recent.length === 0 && <p className="empty-state">No picks yet.</p>}
      <ul>
        {recent.map((pick) => (
          <li key={pick.id} className={pick.isUserPick ? "pick-row you" : "pick-row"}>
            <span className="pick-number">{pick.pickNumber}</span>
            <span className="pick-name">{pick.playerName ?? "—"}</span>
            {pick.position && (
              <span className={`position-badge pos-${pick.position}`}>{pick.position}</span>
            )}
            {pick.isUserPick && <span className="pick-you-tag">YOU</span>}
          </li>
        ))}
      </ul>
    </div>
  );
}
