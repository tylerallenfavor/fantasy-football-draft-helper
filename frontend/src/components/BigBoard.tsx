import { useMemo, useState } from "react";
import type { Recommendation } from "../api/types";

interface Props {
  recommendations: Recommendation[];
}

const POSITIONS = ["ALL", "QB", "RB", "WR", "TE", "K", "DEF"];

export function BigBoard({ recommendations }: Props) {
  const [position, setPosition] = useState("ALL");
  const [search, setSearch] = useState("");

  const filtered = useMemo(() => {
    return recommendations.filter((r) => {
      if (position !== "ALL" && r.position !== position) return false;
      if (search && !r.playerName.toLowerCase().includes(search.toLowerCase())) return false;
      return true;
    });
  }, [recommendations, position, search]);

  return (
    <div className="panel big-board">
      <div className="big-board-header">
        <h2>Available Players</h2>
        <div className="big-board-controls">
          <input
            className="search-input"
            placeholder="Search player…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <div className="position-filters">
            {POSITIONS.map((p) => (
              <button
                key={p}
                className={p === position ? "chip chip-active" : "chip"}
                onClick={() => setPosition(p)}
              >
                {p}
              </button>
            ))}
          </div>
        </div>
      </div>
      <div className="big-board-table-wrap">
        <table className="big-board-table">
          <thead>
            <tr>
              <th>#</th>
              <th>Player</th>
              <th>Pos</th>
              <th>Team</th>
              <th>Proj</th>
              <th>Score</th>
            </tr>
          </thead>
          <tbody>
            {filtered.map((r, i) => (
              <tr key={r.playerId}>
                <td>{i + 1}</td>
                <td>{r.playerName}</td>
                <td>
                  <span className={`position-badge pos-${r.position}`}>{r.position}</span>
                </td>
                <td>{r.nflTeam ?? "FA"}</td>
                <td>{r.projectedPoints.toFixed(1)}</td>
                <td>{r.score.toFixed(1)}</td>
              </tr>
            ))}
            {filtered.length === 0 && (
              <tr>
                <td colSpan={6} className="empty-state">
                  No players match.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
