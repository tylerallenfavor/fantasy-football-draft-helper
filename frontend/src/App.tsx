import { useState } from "react";
import "./App.css";
import { Setup } from "./pages/Setup";
import { DraftRoom } from "./pages/DraftRoom";
import type { Draft, League } from "./api/types";

interface Session {
  draft: Draft;
  league: League;
  sleeperUserId: string;
}

function App() {
  const [session, setSession] = useState<Session | null>(null);

  if (!session) {
    return (
      <Setup
        onEnterDraft={(draft, league, sleeperUserId) =>
          setSession({ draft, league, sleeperUserId })
        }
      />
    );
  }

  return (
    <DraftRoom
      draft={session.draft}
      league={session.league}
      sleeperUserId={session.sleeperUserId}
      onExit={() => setSession(null)}
    />
  );
}

export default App;
