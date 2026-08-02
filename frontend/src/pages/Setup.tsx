import { useState } from "react";
import { api } from "../api/client";
import type { Draft, League } from "../api/types";

interface Props {
  onEnterDraft: (draft: Draft, league: League, sleeperUserId: string) => void;
}

export function Setup({ onEnterDraft }: Props) {
  const [username, setUsername] = useState("");
  const [season, setSeason] = useState(new Date().getFullYear());
  const [leagues, setLeagues] = useState<League[]>([]);
  const [sleeperUserId, setSleeperUserId] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [enteringLeagueId, setEnteringLeagueId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function handleSync(e: React.FormEvent) {
    e.preventDefault();
    if (!username.trim()) return;
    setLoading(true);
    setError(null);
    try {
      const [user, syncedLeagues] = await Promise.all([
        api.resolveSleeperUser(username.trim()),
        api.syncLeagues(username.trim(), season),
      ]);
      setSleeperUserId(user.userId);
      setLeagues(syncedLeagues);
      if (syncedLeagues.length === 0) {
        setError(`No leagues found for '${username}' in ${season}.`);
      }
    } catch {
      setError("Could not sync leagues. Check the username and try again.");
    } finally {
      setLoading(false);
    }
  }

  async function handleEnterLeague(league: League) {
    if (!sleeperUserId) return;
    setEnteringLeagueId(league.id);
    setError(null);
    try {
      const draft = await api.getDraftForLeague(league.id);
      onEnterDraft(draft, league, sleeperUserId);
    } catch {
      setError(`No draft found for '${league.name}' yet.`);
    } finally {
      setEnteringLeagueId(null);
    }
  }

  return (
    <div className="setup-page">
      <div className="setup-card">
        <h1>Draft Helper</h1>
        <p className="subtitle">Enter your Sleeper username to pull in your leagues.</p>

        <form onSubmit={handleSync} className="setup-form">
          <label>
            Sleeper username
            <input
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="e.g. tylerallen"
              autoFocus
            />
          </label>
          <label>
            Season
            <input
              type="number"
              value={season}
              onChange={(e) => setSeason(Number(e.target.value))}
            />
          </label>
          <button type="submit" disabled={loading || !username.trim()}>
            {loading ? "Syncing…" : "Sync Leagues"}
          </button>
        </form>

        {error && <p className="error-text">{error}</p>}

        {leagues.length > 0 && (
          <ul className="league-list">
            {leagues.map((league) => (
              <li key={league.id}>
                <div className="league-info">
                  <span className="league-name">{league.name}</span>
                  <span className="league-meta">
                    {league.scoringFormat} · {league.teamCount} teams · {league.season}
                  </span>
                </div>
                <button
                  onClick={() => handleEnterLeague(league)}
                  disabled={enteringLeagueId === league.id}
                >
                  {enteringLeagueId === league.id ? "Loading…" : "Enter Draft"}
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
