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
    <section className="rewards">
      <div className="reward-top card">
        <div className="reward-stat">
          <span className="reward-num">⭐ {profile.starsEarned}</span>
          <span>stars</span>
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
        <div className="next-stop card" aria-label={`${map.starsToNext} stars to ${map.next.name}`}>
          <p className="big">
            {map.starsToNext} more {map.starsToNext === 1 ? 'star' : 'stars'} to reach {map.next.icon} {map.next.name}
          </p>
          <div className="progress" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(map.fractionToNext * 100)}>
            <div className="progress-bar" style={{ width: `${map.fractionToNext * 100}%` }} />
          </div>
        </div>
      )}
      {!map.next && <p className="big center-text">You reached Treasure Island! 👑 Amazing!</p>}

      <ol className="path" aria-label="Abacus Island map">
        {map.stops.map((s) => (
          <li key={s.id} className={s.reached ? 'stop reached' : 'stop'}>
            <span className="stop-icon" aria-hidden="true">
              {s.reached ? s.icon : '❔'}
            </span>
            <span className="stop-name">{s.reached ? s.name : 'Keep going!'}</span>
            <span className="stop-stars">{s.reached ? '✓' : `${s.stars} ⭐`}</span>
          </li>
        ))}
      </ol>
    </section>
  );
}

export function Celebration({ stops, onClose }: { stops: Stop[]; onClose: () => void }) {
  if (stops.length === 0) return null;
  const last = stops[stops.length - 1];
  return (
    <div className="celebrate" role="status">
      <span className="celebrate-icon" aria-hidden="true">
        {last.icon}
      </span>
      <p className="big">
        New stop reached: {last.name}! 🎉
      </p>
      <button className="btn ghost" onClick={onClose}>
        Yay!
      </button>
    </div>
  );
}
