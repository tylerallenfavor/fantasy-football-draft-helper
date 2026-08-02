import type { Recommendation } from "../api/types";

interface Props {
  recommendations: Recommendation[];
  count?: number;
}

export function RecommendationsPanel({ recommendations, count = 5 }: Props) {
  const top = recommendations.slice(0, count);

  return (
    <div className="panel recommendations-panel">
      <h2>Top Picks</h2>
      {top.length === 0 && <p className="empty-state">No recommendations yet.</p>}
      <ol className="recommendation-list">
        {top.map((rec, i) => (
          <li key={rec.playerId} className="recommendation-card">
            <div className="rec-rank">{i + 1}</div>
            <div className="rec-body">
              <div className="rec-header">
                <span className={`position-badge pos-${rec.position}`}>{rec.position}</span>
                <span className="rec-name">{rec.playerName}</span>
                <span className="rec-team">{rec.nflTeam ?? "FA"}</span>
                <span className="rec-score">{rec.score.toFixed(1)}</span>
              </div>
              <div className="rec-breakdown">
                <span>VOR {rec.vor.toFixed(1)}</span>
                <span>Scarcity {rec.scarcityBonus.toFixed(1)}</span>
                <span>Need {rec.needBonus.toFixed(1)}</span>
                <span>{rec.projectedPoints.toFixed(1)} pts</span>
              </div>
              <p className="rec-reasoning">{rec.reasoning}</p>
            </div>
          </li>
        ))}
      </ol>
    </div>
  );
}
