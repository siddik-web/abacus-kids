import { useMemo, useRef, useState } from 'react';
import type { ChangeEvent } from 'react';
import { allLessons } from '../curriculum';
import { orderLessons } from '../lesson/engine';
import type { Track } from '../lesson/types';
import { DRILL_INFO } from '../drills/DrillPlayer';
import type { DrillKind } from '../drills/types';
import { MAX_CHILDREN, useProgress } from '../store/progress';
import { SHIPPED_VOICES, VOICE_OPTIONS, useSettings } from '../store/settings';
import type { VoiceName } from '../store/settings';
import { useInstallPrompt } from '../useInstallPrompt';
import {
  AVATARS,
  LIMIT_OPTIONS,
  avgSessionSeconds,
  lastDays,
  localDate,
  openLessons,
  todaySeconds,
  visibleStreak,
  weakSpots
} from '../store/profile';
import type { ChildProfile, WeakSpot } from '../store/profile';

interface Props {
  onClose: () => void;
}

type Pending =
  | { kind: 'reset-child' }
  | { kind: 'reset-all' }
  | { kind: 'remove-child' }
  | { kind: 'import'; text: string };

export const minutesText = (seconds: number) => (seconds < 60 ? (seconds === 0 ? '0 min' : '<1 min') : `${Math.round(seconds / 60)} min`);

const trackName = (t: string) => (t === 'senior' ? 'Senior' : 'Junior');

function practiceName(id: string): string {
  const [track, kind] = id.split(':');
  const title = kind === 'mental' ? 'Mental' : DRILL_INFO[kind as DrillKind]?.title ?? kind;
  return `${trackName(track)} · ${title}`;
}

function readFile(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result ?? ''));
    reader.onerror = () => reject(reader.error);
    reader.readAsText(file);
  });
}

export function ParentArea({ onClose }: Props) {
  const store = useProgress();
  const settings = useSettings();
  const install = useInstallPrompt();
  const { profiles, activeId } = store;
  const child = profiles.find((p) => p.id === activeId) ?? profiles[0];
  const today = localDate(new Date());

  const [newName, setNewName] = useState('');
  const [editName, setEditName] = useState(child.name);
  const [pending, setPending] = useState<Pending | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const fileInput = useRef<HTMLInputElement>(null);

  const lessonTitle = useMemo(() => new Map(allLessons.map((l) => [l.id, l.title])), []);
  const trackLessons = useMemo(() => orderLessons(allLessons, child.track), [child.track]);
  const open = openLessons(trackLessons, child);
  const spots = weakSpots(child);
  const days = lastDays(child, today, 7);
  const maxDay = Math.max(60, ...days.map((d) => d.seconds));

  const switchChild = (p: ChildProfile) => {
    store.setActive(p.id);
    setEditName(p.name);
    setMessage(null);
    setPending(null);
  };

  const download = () => {
    const blob = new Blob([store.exportJson()], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `abacus-kids-backup-${today}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    setMessage('Backup file saved.');
  };

  const onPickFile = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      setPending({ kind: 'import', text: await readFile(file) });
      setMessage(null);
    } catch {
      setMessage('Could not read that file.');
    }
  };

  const confirm = () => {
    if (!pending) return;
    if (pending.kind === 'reset-child') {
      store.resetProfile(child.id);
      setMessage(`${child.name}'s progress was reset.`);
    } else if (pending.kind === 'reset-all') {
      store.resetAll();
      setEditName('Explorer');
      setMessage('Everything was reset.');
    } else if (pending.kind === 'remove-child') {
      store.removeProfile(child.id);
      setMessage(`${child.name} was removed.`);
    } else {
      const r = store.importJson(pending.text);
      setMessage(r.ok ? `Imported ${r.profiles.length} ${r.profiles.length === 1 ? 'child' : 'children'}.` : r.error);
    }
    setPending(null);
  };

  const pendingText: Record<Pending['kind'], string> = {
    'reset-child': `Reset all of ${child.name}'s progress? Stars, streak and lessons will be cleared.`,
    'reset-all': 'Reset everything? All children and all progress will be deleted.',
    'remove-child': `Remove ${child.name} and all of their progress?`,
    import: 'Replace everything with this backup? Current children and progress will be overwritten.'
  };

  const spotLabel = (s: WeakSpot) => (s.kind === 'lesson' ? lessonTitle.get(s.id) ?? s.id : practiceName(s.id));
  const trackCounts = (t: Track) => {
    const ids = allLessons.filter((l) => l.track === t).map((l) => l.id);
    return { completed: ids.filter((id) => child.completed.includes(id)).length, total: ids.length };
  };
  const junior = trackCounts('junior');
  const senior = trackCounts('senior');
  const totalLessons = junior.total + senior.total;
  const completedLessons = junior.completed + senior.completed;
  const overallProgress = totalLessons ? Math.round((completedLessons / totalLessons) * 100) : 0;
  const nextLesson = trackLessons.find((lesson) => open.has(lesson.id) && !child.completed.includes(lesson.id));

  return (
    <section className="parent adventure-parent" aria-label="Parent area">
      <div className="parent-header row between">
        <div>
          <span className="parent-eyebrow">FAMILY CONTROL CENTRE</span>
          <h1 className="page-title">👨‍👩‍👧 Parent dashboard</h1>
          <p className="parent-subtitle">A calm place to follow progress and manage your child’s learning island.</p>
        </div>
        <button className="btn ghost" onClick={onClose}>Done</button>
      </div>
      <section className="parent-overview" aria-label="Learning overview">
        <div className="parent-overview-copy">
          <span className="parent-eyebrow">LEARNING AT A GLANCE</span>
          <h2>{child.avatar} {child.name}'s journey</h2>
          <p>{nextLesson ? `Next up: ${nextLesson.title}` : 'Every available lesson has been explored.'}</p>
        </div>
        <div className="parent-overview-progress" role="img" aria-label={`${overallProgress}% of lessons completed`}>
          <strong>{overallProgress}%</strong><span>completed</span>
        </div>
        <div className="parent-overview-stats">
          <span><strong>{child.starsEarned}</strong><small>⭐ Stars</small></span>
          <span><strong>{visibleStreak(child.streak, today)}</strong><small>🔥 Day streak</small></span>
          <span><strong>{minutesText(todaySeconds(child, today))}</strong><small>Today’s play</small></span>
        </div>
      </section>

      {message && (
        <p className="soft-note" role="status">
          {message}
        </p>
      )}

      {pending && (
        <div className="card confirm" role="alertdialog" aria-label="Please confirm">
          <p className="big">{pendingText[pending.kind]}</p>
          <div className="row">
            <button className="btn danger" onClick={confirm}>
              Yes, continue
            </button>
            <button className="btn ghost" onClick={() => setPending(null)}>
              Cancel
            </button>
          </div>
        </div>
      )}

      <div className="card parent-card parent-children">
        <div className="parent-section-heading"><span aria-hidden="true">🧒</span><div><h2>Children & profiles</h2><p>Switch profiles, choose an avatar, or add a child.</p></div></div>
        <div className="kids" role="group" aria-label="Choose a child">
          {profiles.map((p) => (
            <button key={p.id} className={p.id === child.id ? 'kid on' : 'kid'} aria-pressed={p.id === child.id} onClick={() => switchChild(p)}>
              <span aria-hidden="true">{p.avatar}</span> {p.name}
            </button>
          ))}
        </div>
        <div className="field-row">
          <label>
            Name
            <input value={editName} maxLength={20} onChange={(e) => setEditName(e.target.value)} onBlur={() => store.renameProfile(child.id, editName, child.avatar)} />
          </label>
        </div>
        <div className="kids" role="group" aria-label="Picture">
          {AVATARS.map((a) => (
            <button key={a} className={a === child.avatar ? 'kid on' : 'kid'} aria-pressed={a === child.avatar} aria-label={`Picture ${a}`} onClick={() => store.renameProfile(child.id, editName, a)}>
              {a}
            </button>
          ))}
        </div>
        <div className="field-row">
          <label>
            Add a child
            <input value={newName} maxLength={20} placeholder="Name" onChange={(e) => setNewName(e.target.value)} />
          </label>
          <button
            className="btn"
            disabled={newName.trim() === '' || profiles.length >= MAX_CHILDREN}
            onClick={() => {
              const id = store.addProfile(newName);
              if (id) {
                setNewName('');
                setEditName(newName.trim().slice(0, 20));
                setMessage(`${newName.trim()} was added.`);
              }
            }}
          >
            Add
          </button>
        </div>
        {profiles.length >= MAX_CHILDREN && <p className="soft-note">You can have up to {MAX_CHILDREN} children.</p>}
      </div>

      <div className="card parent-card parent-progress">
        <h2>
          {child.avatar} {child.name}'s progress
        </h2>
        <dl className="stats">
          <div>
            <dt>Junior lessons</dt>
            <dd>{junior.completed}/{junior.total}</dd>
          </div>
          <div>
            <dt>Senior lessons</dt>
            <dd>{senior.completed}/{senior.total}</dd>
          </div>
          <div>
            <dt>Stars earned</dt>
            <dd>{child.starsEarned}</dd>
          </div>
          <div>
            <dt>Streak</dt>
            <dd>
              {visibleStreak(child.streak, today)} <small>(best {child.streak.best})</small>
            </dd>
          </div>
          <div>
            <dt>Today</dt>
            <dd>{minutesText(todaySeconds(child, today))}</dd>
          </div>
          <div>
            <dt>Average session</dt>
            <dd>{minutesText(avgSessionSeconds(child))}</dd>
          </div>
        </dl>

        <h3>Last 7 days</h3>
        <div className="bars" role="img" aria-label={`Play time, last 7 days: ${days.map((d) => `${d.date} ${minutesText(d.seconds)}`).join(', ')}`}>
          {days.map((d) => (
            <div key={d.date} className="bar-col">
              <div className="bar" style={{ height: `${Math.max(3, (d.seconds / maxDay) * 100)}%` }} title={`${d.date}: ${minutesText(d.seconds)}`} />
              <small>{d.date.slice(8)}</small>
            </div>
          ))}
        </div>

        <h3>Needs more practice</h3>
        {spots.length === 0 ? (
          <p className="soft-note">Nothing stands out yet. Weak spots show up after a few sessions.</p>
        ) : (
          <ul className="spots">
            {spots.map((s) => (
              <li key={`${s.kind}-${s.id}`}>
                <span>{spotLabel(s)}</span>
                <strong>{Math.round(s.accuracy * 100)}% correct</strong>
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="card parent-card parent-time">
        <div className="parent-section-heading"><span aria-hidden="true">⏱️</span><div><h2>Daily time limit</h2><p>Set a healthy daily play window.</p></div></div>
        <label className="field-row">
          <span>Play time per day</span>
          <select
            value={child.dailyLimitMin ?? ''}
            onChange={(e) => store.setDailyLimit(child.id, e.target.value === '' ? null : Number(e.target.value))}
          >
            <option value="">No limit</option>
            {LIMIT_OPTIONS.map((m) => (
              <option key={m} value={m}>
                {m} minutes
              </option>
            ))}
          </select>
        </label>
        <p className="soft-note">When the time is up, a friendly rest screen appears. It never cuts off a question in progress.</p>
      </div>

      <div className="card parent-card parent-lessons">
        <div className="parent-section-heading"><span aria-hidden="true">🗺️</span><div><h2>Lesson access</h2><p>Manage which {trackName(child.track)} lessons are available.</p></div></div>
        <div className="row between">
          <p className="soft-note">Unlock a lesson to let {child.name} skip ahead.</p>
          <button className="btn ghost" onClick={() => store.openAll(child.id, trackLessons.map((l) => l.id))}>
            Unlock all
          </button>
        </div>
        <ul className="spots">
          {trackLessons.map((l) => {
            const finished = child.completed.includes(l.id);
            const byParent = child.unlockedOverride.includes(l.id);
            return (
              <li key={l.id}>
                <span>
                  {l.title} <small>{finished ? '✓ done' : open.has(l.id) ? 'open' : 'locked'}</small>
                </span>
                <label className="switch">
                  <input type="checkbox" checked={byParent} onChange={() => store.toggleOverride(child.id, l.id)} aria-label={`Unlock ${l.title}`} />
                  <span>Unlock</span>
                </label>
              </li>
            );
          })}
        </ul>
      </div>

      <div className="card parent-card parent-settings">
        <div className="parent-section-heading"><span aria-hidden="true">🎧</span><div><h2>Sound & accessibility</h2><p>Adjust the learning experience for this device.</p></div></div>
        <label className="switch">
          <input type="checkbox" checked={settings.sound} onChange={(e) => settings.setSound(e.target.checked)} />
          <span>Sounds</span>
        </label>
        <label className="switch">
          <input type="checkbox" checked={settings.voice} onChange={(e) => settings.setVoice(e.target.checked)} />
          <span>Spoken instructions</span>
        </label>
        {SHIPPED_VOICES.length > 1 && (
        <label className="switch">
          <span>Voice</span>
          <select
            aria-label="Voice"
            value={settings.voiceName}
            onChange={(e) => settings.setVoiceName(e.target.value as VoiceName)}
            disabled={!settings.voice || !settings.sound}
          >
            {VOICE_OPTIONS.filter((v) => SHIPPED_VOICES.includes(v.id)).map((v) => (
              <option key={v.id} value={v.id}>
                {v.label}
              </option>
            ))}
          </select>
        </label>
        )}
        <label className="switch">
          <input type="checkbox" checked={settings.reduceMotion} onChange={(e) => settings.setReduceMotion(e.target.checked)} />
          <span>Reduce motion (no automatic animations)</span>
        </label>
        <p className="soft-note">These settings are for this device. Devices that ask for reduced motion are respected automatically.</p>
      </div>

      <div className="card parent-card parent-install">
        <div className="parent-section-heading"><span aria-hidden="true">📲</span><div><h2>Install the app</h2><p>Keep Abacus Island close and ready offline.</p></div></div>
        {install.installed ? (
          <p className="soft-note">✓ Installed on this device. It works offline.</p>
        ) : install.canInstall ? (
          <button className="btn" onClick={() => void install.install()}>
            Install on this device
          </button>
        ) : (
          <p className="soft-note">
            To install: on iPhone or iPad, tap Share, then Add to Home Screen. On Android, open the browser menu and tap Install app. Once installed it works offline.
          </p>
        )}
      </div>

      <div className="card parent-card parent-data">
        <div className="parent-section-heading"><span aria-hidden="true">💾</span><div><h2>Backup & data</h2><p>Your family’s learning stays on this device.</p></div></div>
        <p className="soft-note">Everything is stored only on this device. Make a backup to move it to another device.</p>
        <div className="row">
          <button className="btn" onClick={download}>
            Export backup
          </button>
          <button className="btn" onClick={() => fileInput.current?.click()}>
            Import backup
          </button>
          <input ref={fileInput} type="file" accept="application/json,.json" hidden onChange={onPickFile} aria-label="Backup file" />
        </div>
        <div className="row">
          <button className="btn ghost" onClick={() => setPending({ kind: 'reset-child' })}>
            Reset {child.name}
          </button>
          {profiles.length > 1 && (
            <button className="btn ghost" onClick={() => setPending({ kind: 'remove-child' })}>
              Remove {child.name}
            </button>
          )}
          <button className="btn ghost" onClick={() => setPending({ kind: 'reset-all' })}>
            Reset everything
          </button>
        </div>
      </div>
    </section>
  );
}
