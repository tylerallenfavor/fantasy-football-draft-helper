import { useMemo } from "react";
import type { DraftPick, League } from "../api/types";

interface Props {
  league: League;
  picks: DraftPick[];
}

const BENCH_SLOTS = new Set(["BN", "BE", "IR"]);
const FLEX_SLOT_NAMES = new Set(["FLEX", "WRRB", "WRTE", "WRRBTE", "REC_FLEX", "SUPER_FLEX"]);
const FLEX_ELIGIBLE = new Set(["RB", "WR", "TE"]);

interface Slot {
  label: string;
  player: DraftPick | null;
}

function buildSlots(rosterPositions: string[], myPicks: DraftPick[]): Slot[] {
  const remaining = [...myPicks];
  const takeByPosition = (pos: string) => {
    const idx = remaining.findIndex((p) => p.position === pos);
    if (idx === -1) return null;
    return remaining.splice(idx, 1)[0];
  };
  const takeFlex = () => {
    const idx = remaining.findIndex((p) => p.position && FLEX_ELIGIBLE.has(p.position));
    if (idx === -1) return null;
    return remaining.splice(idx, 1)[0];
  };

  const slots: Slot[] = [];
  for (const raw of rosterPositions) {
    if (BENCH_SLOTS.has(raw)) continue;
    if (FLEX_SLOT_NAMES.has(raw)) {
      slots.push({ label: "FLEX", player: takeFlex() });
    } else {
      slots.push({ label: raw, player: takeByPosition(raw) });
    }
  }
  const benchCount = rosterPositions.filter((r) => BENCH_SLOTS.has(r)).length;
  for (let i = 0; i < Math.max(benchCount, remaining.length); i++) {
    slots.push({ label: "BN", player: remaining[i] ?? null });
  }
  return slots;
}

export function RosterPanel({ league, picks }: Props) {
  const myPicks = useMemo(
    () => picks.filter((p) => p.isUserPick).sort((a, b) => a.pickNumber - b.pickNumber),
    [picks],
  );
  const slots = useMemo(() => buildSlots(league.rosterPositions, myPicks), [league, myPicks]);

  return (
    <div className="panel roster-panel">
      <h2>My Team</h2>
      <ul className="roster-list">
        {slots.map((slot, i) => (
          <li key={i} className={slot.player ? "roster-slot filled" : "roster-slot"}>
            <span className="roster-slot-label">{slot.label}</span>
            {slot.player ? (
              <>
                <span className="roster-player-name">{slot.player.playerName}</span>
                <span className={`position-badge pos-${slot.player.position}`}>
                  {slot.player.position}
                </span>
              </>
            ) : (
              <span className="roster-empty">—</span>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
