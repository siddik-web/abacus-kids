import { useEffect, useMemo, useState } from 'react';
import { allLessons } from './curriculum';
import { LessonPlayer } from './lesson/LessonPlayer';
import { orderLessons } from './lesson/engine';
import type { Lesson, Track } from './lesson/types';
import { getDrill, useActive, useProgress } from './store/progress';
import { limitReached, localDate, openLessons, visibleStreak } from './store/profile';
import { setSoundEnabled, setVoiceEnabled, setVoiceName } from './audio';
import { useSettings } from './store/settings';
import { DRILL_INFO, DrillPlayer } from './drills/DrillPlayer';
import type { DrillKind } from './drills/types';
import { MentalPlayer } from './mental/MentalPlayer';
import { stageById } from './mental/engine';
import { Celebration, RewardMap } from './rewards/RewardMap';
import { newlyReached } from './rewards/map';
import type { Stop } from './rewards/map';
import { ParentGate } from './parent/ParentGate';
import { ParentArea } from './parent/ParentArea';
import { usePlayTimer } from './usePlayTimer';

type View = 'lessons' | 'practice' | 'rewards';
type Screen = 'home' | 'gate' | 'parent';
const KINDS: DrillKind[] = ['flash', 'rhythm', 'listening'];
type PracticeActivity = DrillKind | 'mental';
const PRACTICE_ACTIVITIES: PracticeActivity[] = ['flash', 'rhythm', 'listening', 'mental'];
const PRACTICE_DETAILS: Record<PracticeActivity, { icon: string; title: string; blurb: string; tag: string }> = {
  flash: { icon: '⚡', title: 'Flash', blurb: 'Spot the number and build it on your abacus.', tag: 'Quick eyes' },
  rhythm: { icon: '🥁', title: 'Rhythm', blurb: 'Solve each sum before the beats run out.', tag: 'Beat the beat' },
  listening: { icon: '👂', title: 'Listening', blurb: 'Listen carefully and keep a running total.', tag: 'Listen close' },
  mental: { icon: '🧠', title: 'Mental', blurb: 'Picture the beads and calculate in your mind.', tag: 'Mind explorer' }
};

const starsOfActive = () => {
  const s = useProgress.getState();
  return (s.profiles.find((p) => p.id === s.activeId) ?? s.profiles[0]).starsEarned;
};

export default function App() {
  const child = useActive();
  const profiles = useProgress((s) => s.profiles);
  const { setActive, setTrack, recordResult, recordDrill, logTime } = useProgress.getState();

  const [active, setActiveLesson] = useState<Lesson | null>(null);
  const [drill, setDrill] = useState<DrillKind | null>(null);
  const [mental, setMental] = useState(false);
  const [view, setView] = useState<View>('lessons');
  const [screen, setScreen] = useState<Screen>('home');
  const { sound, voice, voiceName, reduceMotion, setSound } = useSettings();
  const [won, setWon] = useState<Stop[]>([]);

  const track = child.track;
  const today = localDate(new Date());
  const lessons = useMemo(() => orderLessons(allLessons, track), [track]);
  const open = useMemo(() => openLessons(lessons, child), [lessons, child]);
  const streak = visibleStreak(child.streak, today);
  const completedCount = lessons.filter((lesson) => child.completed.includes(lesson.id)).length;
  const progressPercent = lessons.length > 0 ? Math.round((completedCount / lessons.length) * 100) : 0;
  const nextLesson = lessons.find((lesson) => open.has(lesson.id) && !child.completed.includes(lesson.id));

  const playing = active !== null || drill !== null || mental;
  usePlayTimer(playing, logTime);

  // keep the audio helpers and the page in step with the saved settings
  useEffect(() => {
    setSoundEnabled(sound);
    setVoiceEnabled(voice);
    setVoiceName(voiceName);
  }, [sound, voice, voiceName]);
  useEffect(() => {
    document.documentElement.dataset.reduceMotion = reduceMotion ? 'on' : 'off';
  }, [reduceMotion]);

  /** Run a result-recording action and celebrate any new stops on the reward map. */
  const celebrate = (record: () => void) => {
    const before = starsOfActive();
    record();
    const reached = newlyReached(before, starsOfActive());
    if (reached.length > 0) setWon(reached);
  };

  if (screen === 'gate') {
    return (
      <main className="app adventure-app">
        <ParentGate onPass={() => setScreen('parent')} onCancel={() => setScreen('home')} />
      </main>
    );
  }

  if (screen === 'parent') {
    return (
      <main className="app adventure-app">
        <ParentArea onClose={() => setScreen('home')} />
      </main>
    );
  }

  const resting = !playing && limitReached(child, today);

  return (
    <main className="app adventure-app">
      <header className="top adventure-header">
        <h1><span className="brand-mark" aria-hidden="true">🧮</span><span>Abacus <em>Island</em></span></h1>
        <div className="top-actions">
          {streak > 0 && (
            <span className="chip" role="img" aria-label={`${streak} day streak`}>
              🔥 {streak}
            </span>
          )}
          {!playing && (
            <button className="btn ghost parent-shortcut" onClick={() => setScreen('gate')} aria-label="Parents">
              <span aria-hidden="true">🔒</span><span className="parent-shortcut-label">Parents</span>
            </button>
          )}
          <button className="btn ghost" onClick={() => setSound(!sound)} aria-label={sound ? 'Turn sound off' : 'Turn sound on'}>
            {sound ? '🔊' : '🔇'}
          </button>
        </div>
      </header>

      {!playing && !resting && (
        <section className="adventure-hero" aria-labelledby="welcome-title">
          <div className="hero-copy">
            <span className="eyebrow">YOUR LITTLE LEARNING WORLD</span>
            <h2 id="welcome-title">Ahoy, {child.name}! <span aria-hidden="true">👋</span></h2>
            <p>Your next big adventure starts with one little number.</p>
            <button className="hero-cta" onClick={() => setActiveLesson(lessons.find((l) => open.has(l.id)) ?? lessons[0])}>
              {child.completed.length > 0 ? 'Continue adventure' : 'Start your adventure'} <span aria-hidden="true">→</span>
            </button>
          </div>
          <div className="hero-art" aria-hidden="true">
            <span className="hero-sun">☀️</span><span className="hero-island">🏝️</span>
            <span className="hero-character">{child.avatar}</span>
            <span className="hero-cloud cloud-one">☁️</span><span className="hero-cloud cloud-two">☁️</span>
            <span className="hero-sparkle sparkle-one">✦</span><span className="hero-sparkle sparkle-two">✧</span>
          </div>
          <div className="hero-wave" aria-hidden="true" />
        </section>
      )}

      {!playing && !resting && (
        <section className="journey-summary" aria-label="Learning progress">
          <div className="journey-stat"><span className="journey-icon lessons-icon" aria-hidden="true">📚</span><span><strong>{child.completed.length}/{lessons.length}</strong><small>Lessons done</small></span></div>
          <div className="journey-stat"><span className="journey-icon stars-icon" aria-hidden="true">⭐</span><span><strong>{child.starsEarned}</strong><small>Stars earned</small></span></div>
          <div className="journey-stat"><span className="journey-icon streak-icon" aria-hidden="true">🔥</span><span><strong>{streak}</strong><small>Day streak</small></span></div>
        </section>
      )}

      {active && (
        <LessonPlayer
          key={active.id}
          lesson={active}
          onFinish={(result) => celebrate(() => recordResult(active.id, result))}
          onExit={() => setActiveLesson(null)}
        />
      )}

      {drill && (
        <DrillPlayer
          key={`${child.id}-${track}-${drill}`}
          kind={drill}
          track={track}
          startLevel={getDrill(child, track, drill).level}
          onFinish={(summary) => celebrate(() => recordDrill(track, summary))}
          onExit={() => setDrill(null)}
        />
      )}

      {mental && (
        <MentalPlayer
          key={`${child.id}-${track}-mental`}
          track={track}
          startStage={getDrill(child, track, 'mental').level}
          onFinish={(summary) => celebrate(() => recordDrill(track, summary))}
          onExit={() => setMental(false)}
        />
      )}

      {resting && (
        <section className="card center rest" aria-label="Time to rest">
          <span className="rest-icon" aria-hidden="true">
            🌙
          </span>
          <h2>Great practice today, {child.name}!</h2>
          <p className="big">Time to rest your brain. Come back tomorrow for more fun!</p>
          {streak > 0 && <p>🔥 {streak} {streak === 1 ? 'day' : 'days'} in a row</p>}
          <button className="btn ghost" onClick={() => setScreen('gate')}>
            🔒 Parents
          </button>
        </section>
      )}

      {!playing && !resting && (
        <>
          <Celebration stops={won} onClose={() => setWon([])} />

          {profiles.length > 1 && (
            <div className="kids" role="group" aria-label="Who is playing?">
              {profiles.map((p) => (
                <button key={p.id} className={p.id === child.id ? 'kid on' : 'kid'} aria-pressed={p.id === child.id} onClick={() => setActive(p.id)}>
                  <span aria-hidden="true">{p.avatar}</span> {p.name}
                </button>
              ))}
            </div>
          )}

          <section className="track-picker" aria-label="Choose your learning journey">
            <div className="section-heading"><div><span className="eyebrow">PICK YOUR PATH</span><h2>Choose your journey</h2></div><span className="heading-deco" aria-hidden="true">🌈</span></div>
          <div className="tabs" role="tablist" aria-label="Choose your level">
            {(['junior', 'senior'] as Track[]).map((t) => (
              <button key={t} role="tab" aria-selected={track === t} className={track === t ? 'tab on' : 'tab'} onClick={() => setTrack(t)}>
                {t === 'junior' ? '🌱 Junior' : '🚀 Senior'}
              </button>
            ))}
          </div>
          </section>
          <div className="adventure-nav-wrap">
          <div className="tabs small adventure-nav" role="tablist" aria-label="Lessons, practice or rewards">
            {(['lessons', 'practice', 'rewards'] as View[]).map((v) => (
              <button key={v} role="tab" aria-selected={view === v} className={view === v ? 'tab on' : 'tab'} onClick={() => setView(v)}>
                {v === 'lessons' ? '📘 Lessons' : v === 'practice' ? '🎯 Practice' : '🗺️ Rewards'}
              </button>
            ))}
          </div>

          {view === 'lessons' && (
            <>
            <div className="section-heading lesson-heading"><div><span className="eyebrow">EXPLORE & LEARN</span><h2>Your learning trail</h2></div><span className="heading-deco" aria-hidden="true">🗺️</span></div>
            <section className="learning-map" aria-label="Adventure learning map">
              <div className="map-overview">
                <div>
                  <span className="map-kicker">YOUR ISLAND PROGRESS</span>
                  <strong>{completedCount} of {lessons.length} stops explored</strong>
                </div>
                <span className="map-percent">{progressPercent}%</span>
              </div>
              <div className="map-progress" role="progressbar" aria-label="Learning map progress" aria-valuemin={0} aria-valuemax={100} aria-valuenow={progressPercent}>
                <span style={{ width: `${progressPercent}%` }} />
              </div>
              {nextLesson && (
                <p className="map-next"><span aria-hidden="true">🧭</span> Next stop: <strong>{nextLesson.title}</strong></p>
              )}
              <ol className="lessons adventure-lessons map-stops">
                {lessons.map((l, i) => {
                  const isOpen = open.has(l.id);
                  const isComplete = child.completed.includes(l.id);
                  const isNext = nextLesson?.id === l.id;
                  const s = child.stars[l.id] ?? 0;
                  const stateClass = isComplete ? 'completed' : isNext ? 'current' : 'locked';
                  return (
                    <li key={l.id} className={`map-stop ${stateClass}`}>
                      <button className="lesson" disabled={!isOpen} onClick={() => setActiveLesson(l)} aria-current={isNext ? 'step' : undefined}>
                        <span className="num" aria-hidden="true">{isComplete ? '✓' : isOpen ? i + 1 : '🔒'}</span>
                        <span className="name">
                          {l.title}
                          <small className="map-status">{isComplete ? 'Island explored' : isNext ? 'Ready to explore' : 'Unlock the previous stop first'}</small>
                        </span>
                        <span className="mini-stars" role="img" aria-label={`${s} stars`}>
                          {'★'.repeat(s)}
                          {'☆'.repeat(3 - s)}
                        </span>
                      </button>
                    </li>
                  );
                })}
              </ol>
            </section>
            </>
          )}

          {view === 'practice' && (
            <>
              <div className="section-heading lesson-heading">
                <div><span className="eyebrow">PLAY & PRACTISE</span><h2>Practice game world</h2></div>
                <span className="heading-deco" aria-hidden="true">🎮</span>
              </div>
              <section className="practice-world" aria-label="Practice game world">
                <div className="practice-intro">
                  <span aria-hidden="true">🧭</span>
                  <p>Choose a challenge, collect stars, and grow your number skills. Your best results are saved on this device.</p>
                </div>
                <div className="practice-grid">
                  {PRACTICE_ACTIVITIES.map((kind) => {
                    const detail = PRACTICE_DETAILS[kind];
                    const rec = getDrill(child, track, kind);
                    const isMental = kind === 'mental';
                    const subtitle = isMental
                      ? (rec.sessions > 0 ? `Best: ${rec.bestCorrect} correct · ${stageById(rec.level).name}` : 'The beads fade away. See them in your mind!')
                      : (rec.sessions > 0 ? `Best: ${rec.bestCorrect} correct · Level ${rec.level}` : DRILL_INFO[kind].blurb);
                    return (
                      <button
                        key={kind}
                        className={`practice-card practice-${kind}`}
                        onClick={() => isMental ? setMental(true) : setDrill(kind)}
                        aria-label={`${detail.title}. ${detail.blurb}`}
                      >
                        <span className="practice-card-top">
                          <span className="practice-icon" aria-hidden="true">{detail.icon}</span>
                          <span className="practice-tag">{detail.tag}</span>
                        </span>
                        <span className="practice-card-title">{detail.title}</span>
                        <span className="practice-card-description">{detail.blurb}</span>
                        <span className="practice-card-footer">
                          <span className="practice-record">
                            {rec.sessions > 0 ? subtitle : 'Ready for your first round'}
                          </span>
                          <span className="practice-stars" role="img" aria-label={`${rec.bestStars} stars`}>
                            {'★'.repeat(rec.bestStars)}{'☆'.repeat(3 - rec.bestStars)}
                          </span>
                        </span>
                        <span className="practice-play">Play challenge <span aria-hidden="true">→</span></span>
                      </button>
                    );
                  })}
                </div>
              </section>
            </>
          )}

          {view === 'rewards' && <RewardMap profile={child} today={today} />}
          </div>
        </>
      )}
    </main>
  );
}
