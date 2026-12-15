import { useMemo, useState } from 'react';
import { allLessons } from './curriculum';
import { LessonPlayer } from './lesson/LessonPlayer';
import { orderLessons, unlockedIds } from './lesson/engine';
import type { Lesson, Track } from './lesson/types';
import { useProgress } from './store/progress';
import { isSoundEnabled, setSoundEnabled } from './audio';

export default function App() {
  const { track, completed, stars, setTrack, recordResult } = useProgress();
  const [active, setActive] = useState<Lesson | null>(null);
  const [sound, setSound] = useState(isSoundEnabled());

  const lessons = useMemo(() => orderLessons(allLessons, track), [track]);
  const open = useMemo(() => unlockedIds(lessons, completed), [lessons, completed]);

  const toggleSound = () => {
    setSoundEnabled(!sound);
    setSound(!sound);
  };

  return (
    <main className="app">
      <header className="top">
        <h1>🧮 Abacus Kids</h1>
        <button className="btn ghost" onClick={toggleSound} aria-label={sound ? 'Turn sound off' : 'Turn sound on'}>
          {sound ? '🔊' : '🔇'}
        </button>
      </header>

      {active ? (
        <LessonPlayer
          key={active.id}
          lesson={active}
          onFinish={(s, mastered) => recordResult(active.id, s, mastered)}
          onExit={() => setActive(null)}
        />
      ) : (
        <>
          <div className="tabs" role="tablist" aria-label="Choose your level">
            {(['junior', 'senior'] as Track[]).map((t) => (
              <button key={t} role="tab" aria-selected={track === t} className={track === t ? 'tab on' : 'tab'} onClick={() => setTrack(t)}>
                {t === 'junior' ? '🌱 Junior' : '🚀 Senior'}
              </button>
            ))}
          </div>
          <ol className="lessons">
            {lessons.map((l, i) => {
              const isOpen = open.has(l.id);
              const s = stars[l.id] ?? 0;
              return (
                <li key={l.id}>
                  <button className="lesson" disabled={!isOpen} onClick={() => setActive(l)}>
                    <span className="num">{isOpen ? i + 1 : '🔒'}</span>
                    <span className="name">{l.title}</span>
                    <span className="mini-stars" aria-label={`${s} stars`}>
                      {'★'.repeat(s)}
                      {'☆'.repeat(3 - s)}
                    </span>
                  </button>
                </li>
              );
            })}
          </ol>
        </>
      )}
    </main>
  );
}
