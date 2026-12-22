import { rewardMap } from './map';
import type { Stop } from './map';
import { visibleStreak } from '../store/profile';
import type { ChildProfile } from '../store/profile';

interface Props {
  profile: ChildProfile;
  today: string;
}

export function RewardMap({ profile, today }: Props) {
  const map = rewardMap(profile.starsEarned);
  const streak = visibleStreak(profile.streak, today);

  return (
    <section className="rewards adventure-rewards" aria-label="Reward island">
      <div className="reward-hero">
        <div className="reward-hero-copy">
          <span className="reward-eyebrow">YOUR TREASURE JOURNEY</span>
          <h2>Every star tells a story!</h2>
          <p>Keep learning and practising to discover new places around the island.</p>
        </div>
        <div className="reward-chest" aria-hidden="true">
          <span className="chest-sparkle sparkle-a">✦</span>
          <span className="chest-sparkle sparkle-b">✧</span>
          <span className="chest-lid">🪙</span>
          <span className="chest-body">🧰</span>
        </div>
      </div>

      <div className="reward-top card">
        <div className="reward-stat">
          <span className="reward-num">⭐ {profile.starsEarned}</span>
          <span>stars collected</span>
        </div>
        <div className="reward-stat">
          <span className="reward-num">🔥 {streak}</span>
          <span>{streak === 1 ? 'day' : 'days'} in a row</span>
        </div>
        <div className="reward-stat">
          <span className="reward-num">🏆 {profile.streak.best}</span>
          <span>best streak</span>
        </div>
      </div>

      {streak === 0 && <p className="soft-note">Practice today to start a new streak! 🌟</p>}

      {map.next && (
        <div className="next-stop card reward-next">
          <div className="reward-next-heading">
            <span className="reward-next-icon" aria-hidden="true">🧭</span>
            <div>
              <span className="reward-eyebrow">YOUR NEXT DISCOVERY</span>
              <p className="big">
                {map.starsToNext} more {map.starsToNext === 1 ? 'star' : 'stars'} to reach {map.next.icon} {map.next.name}
              </p>
            </div>
          </div>
          <div className="progress" role="progressbar" aria-label={`Progress to ${map.next.name}`} aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(map.fractionToNext * 100)}>
            <div className="progress-bar" style={{ width: `${map.fractionToNext * 100}%` }} />
          </div>
          <p className="reward-progress-caption">{map.reachedCount} of {map.stops.length} treasures discovered</p>
        </div>
      )}
      {!map.next && (
        <div className="treasure-complete" role="status">
          <span aria-hidden="true">👑</span>
          <div><strong>Treasure Island discovered!</strong><p>You found every island reward. Amazing work!</p></div>
        </div>
      )}

      <div className="reward-collection-heading">
        <div><span className="reward-eyebrow">COLLECT & CELEBRATE</span><h3>Island treasure collection</h3></div>
        <span className="collection-count">{map.reachedCount}/{map.stops.length}</span>
      </div>
      <ol className="reward-collection" aria-label="Island reward collection">
        {map.stops.map((s) => (
          <li key={s.id} className={s.reached ? 'reward-badge reached' : 'reward-badge locked'}>
            <span className="reward-badge-art" aria-hidden="true">{s.reached ? s.icon : '🔒'}</span>
            <span className="reward-badge-name">{s.reached ? s.name : 'Mystery treasure'}</span>
            <span className="reward-badge-status">{s.reached ? 'Discovered ✓' : `${s.stars} ⭐ needed`}</span>
          </li>
        ))}
      </ol>

      <div className="reward-map-legacy">
        <h3>Follow your island path</h3>
        <ol className="path" aria-label="Abacus Island map">
          {map.stops.map((s) => (
            <li key={s.id} className={s.reached ? 'stop reached' : 'stop'}>
              <span className="stop-icon" aria-hidden="true">{s.reached ? s.icon : '❔'}</span>
              <span className="stop-name">{s.reached ? s.name : 'Keep going!'}</span>
              <span className="stop-stars">{s.reached ? '✓' : `${s.stars} ⭐`}</span>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}

export function Celebration({ stops, onClose }: { stops: Stop[]; onClose: () => void }) {
  if (stops.length === 0) return null;
  const last = stops[stops.length - 1];
  return (
    <div className="celebrate adventure-celebrate" role="status">
      <div className="celebrate-confetti" aria-hidden="true">✦　✧　★　✦</div>
      <span className="celebrate-icon" aria-hidden="true">{last.icon}</span>
      <span className="reward-eyebrow">NEW TREASURE UNLOCKED</span>
      <p className="big">New stop reached: {last.name}! 🎉</p>
      <p className="celebrate-hint">Your island adventure just grew a little bigger.</p>
      <button className="btn ghost" onClick={onClose}>Yay!</button>
    </div>
  );
}
