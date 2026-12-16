import { useMemo, useState } from 'react';
import { allLessons } from './curriculum';
import { LessonPlayer } from './lesson/LessonPlayer';
import { orderLessons, unlockedIds } from './lesson/engine';
import type { Lesson, Track } from './lesson/types';
import { drillRecord, useProgress } from './store/progress';
import { isSoundEnabled, setSoundEnabled } from './audio';
import { DRILL_INFO, DrillPlayer } from './drills/DrillPlayer';
import type { DrillKind } from './drills/types';
import { MentalPlayer } from './mental/MentalPlayer';
import { stageById } from './mental/engine';

type View = 'lessons' | 'practice';
const KINDS: DrillKind[] = ['flash', 'rhythm', 'listening'];

export default function App() {
  const { track, completed, stars, drills, setTrack, recordResult, recordDrill } = useProgress();
  const [active, setActive] = useState<Lesson | null>(null);
  const [drill, setDrill] = useState<DrillKind | null>(null);
  const [mental, setMental] = useState(false);
  const [view, setView] = useState<View>('lessons');
  const [sound, setSound] = useState(isSoundEnabled());

  const lessons = useMemo(() => orderLessons(allLessons, track), [track]);
  const open = useMemo(() => unlockedIds(lessons, completed), [lessons, completed]);

  const toggleSound = () => {
    setSoundEnabled(!sound);
    setSound(!sound);
  };

  const playing = active !== null || drill !== null || mental;

  return (
    <main className="app">
      <header className="top">
        <h1>🧮 Abacus Kids</h1>
        <button className="btn ghost" onClick={toggleSound} aria-label={sound ? 'Turn sound off' : 'Turn sound on'}>
          {sound ? '🔊' : '🔇'}
        </button>
      </header>

      {active && (
        <LessonPlayer
          key={active.id}
          lesson={active}
          onFinish={(s, mastered) => recordResult(active.id, s, mastered)}
          onExit={() => setActive(null)}
        />
      )}

      {drill && (
        <DrillPlayer
          key={`${track}-${drill}`}
          kind={drill}
          track={track}
          startLevel={drillRecord(drills, track, drill).level}
          onFinish={(summary) => recordDrill(track, summary)}
          onExit={() => setDrill(null)}
        />
      )}

      {mental && (
        <MentalPlayer
          key={`${track}-mental`}
          track={track}
          startStage={drillRecord(drills, track, 'mental').level}
          onFinish={(summary) => recordDrill(track, summary)}
          onExit={() => setMental(false)}
        />
      )}

      {!playing && (
        <>
          <div className="tabs" role="tablist" aria-label="Choose your level">
            {(['junior', 'senior'] as Track[]).map((t) => (
              <button key={t} role="tab" aria-selected={track === t} className={track === t ? 'tab on' : 'tab'} onClick={() => setTrack(t)}>
                {t === 'junior' ? '🌱 Junior' : '🚀 Senior'}
              </button>
            ))}
          </div>
          <div className="tabs small" role="tablist" aria-label="Lessons or practice">
            {(['lessons', 'practice'] as View[]).map((v) => (
              <button key={v} role="tab" aria-selected={view === v} className={view === v ? 'tab on' : 'tab'} onClick={() => setView(v)}>
                {v === 'lessons' ? '📘 Lessons' : '🎯 Practice'}
              </button>
            ))}
          </div>

          {view === 'lessons' && (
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
          )}

          {view === 'practice' && (
            <ul className="lessons">
              {KINDS.map((k) => {
                const rec = drillRecord(drills, track, k);
                return (
                  <li key={k}>
                    <button className="lesson" onClick={() => setDrill(k)}>
                      <span className="num">{DRILL_INFO[k].icon}</span>
                      <span className="name">
                        {DRILL_INFO[k].title}
                        <small className="sub">{rec.sessions > 0 ? `Best: ${rec.bestCorrect} correct · Level ${rec.level}` : DRILL_INFO[k].blurb}</small>
                      </span>
                      <span className="mini-stars" aria-label={`${rec.bestStars} stars`}>
                        {'★'.repeat(rec.bestStars)}
                        {'☆'.repeat(3 - rec.bestStars)}
                      </span>
                    </button>
                  </li>
                );
              })}
              <li>
                <button className="lesson" onClick={() => setMental(true)}>
                  <span className="num">🧠</span>
                  <span className="name">
                    Mental
                    <small className="sub">
                      {drillRecord(drills, track, 'mental').sessions > 0
                        ? `Best: ${drillRecord(drills, track, 'mental').bestCorrect} correct · ${stageById(drillRecord(drills, track, 'mental').level).name}`
                        : 'The beads fade away. See them in your mind!'}
                    </small>
                  </span>
                  <span className="mini-stars" aria-label={`${drillRecord(drills, track, 'mental').bestStars} stars`}>
                    {'★'.repeat(drillRecord(drills, track, 'mental').bestStars)}
                    {'☆'.repeat(3 - drillRecord(drills, track, 'mental').bestStars)}
                  </span>
                </button>
              </li>
            </ul>
          )}
        </>
      )}
    </main>
  );
}
