import { act, fireEvent, render, renderHook, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App';
import { allLessons } from './curriculum';
import { Celebration } from './rewards/RewardMap';
import { STOPS } from './rewards/map';
import { useProgress } from './store/progress';
import { addTime, applyLesson, localDate } from './store/profile';
import { usePlayTimer } from './usePlayTimer';
import { buildExport } from './store/exportData';
import { newProfile } from './store/profile';

const TODAY = () => localDate(new Date());
const active = () => {
  const s = useProgress.getState();
  return s.profiles.find((p) => p.id === s.activeId)!;
};
const patchActive = (fn: (p: ReturnType<typeof active>) => ReturnType<typeof active>) =>
  useProgress.setState((s) => ({ profiles: s.profiles.map((p) => (p.id === s.activeId ? fn(p) : p)) }));

const typeOnPad = (n: number) => {
  for (const ch of String(n)) fireEvent.click(screen.getByRole('button', { name: ch }));
  fireEvent.click(screen.getByRole('button', { name: 'Check answer' }));
};

const gateAnswer = () => {
  const m = screen.getByText(/What is \d+ × \d\?/).textContent!.match(/(\d+) × (\d)/)!;
  return Number(m[1]) * Number(m[2]);
};

const openParentArea = () => {
  fireEvent.click(screen.getByRole('button', { name: 'Parents' }));
  typeOnPad(gateAnswer());
};

beforeEach(() => {
  localStorage.clear();
  useProgress.getState().resetAll();
});

afterEach(() => {
  vi.restoreAllMocks();
  vi.useRealTimers();
});

describe('home', () => {
  it('shows the Adventure Island welcome, progress summary and a working start action', () => {
    render(<App />);
    expect(screen.getByRole('heading', { name: /Ahoy, Explorer/ })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Learning progress' })).toHaveTextContent('0/12');
    fireEvent.click(screen.getByRole('button', { name: /Start your adventure/ }));
    expect(screen.getByRole('heading', { name: 'Numbers 1 to 4' })).toBeInTheDocument();
  });

  it('keeps lesson answer controls in a compact activity layout', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('button', { name: /Start your adventure/ }));
    fireEvent.click(screen.getByRole('button', { name: 'Start ▶' }));
    const activity = document.querySelector('.activity-card');
    expect(activity).toBeInTheDocument();
    expect(within(activity as HTMLElement).getByRole('button', { name: /Check/ })).toBeInTheDocument();
    expect(activity?.querySelector('.activity-actions')).toBeInTheDocument();
  });

  it('shows a track-scoped lesson count and does not restart a completed journey', () => {
    const juniorIds = allLessons.filter((lesson) => lesson.track === 'junior').map((lesson) => lesson.id);
    patchActive((p) => ({ ...p, completed: juniorIds }));
    render(<App />);
    expect(screen.getByRole('region', { name: 'Learning progress' })).toHaveTextContent('12/12');
    expect(screen.getByRole('button', { name: /Journey complete/ })).toBeDisabled();
  });

  it('shows the next unlocked destination and keeps later stops locked', () => {
    render(<App />);
    const map = screen.getByRole('region', { name: 'Adventure learning map' });
    expect(within(map).getByText('0 of 12 stops explored')).toBeInTheDocument();
    expect(within(map).getByRole('progressbar', { name: 'Learning map progress' })).toHaveAttribute('aria-valuenow', '0');
    expect(within(map).getByText(/Next stop:/)).toHaveTextContent('Numbers 1 to 4');
    expect(within(map).getByRole('button', { name: /Numbers 1 to 4/ })).toBeEnabled();
    expect(within(map).getByRole('button', { name: /Friends of 5: adding/ })).toBeDisabled();
  });

  it('updates map progress and marks completed lessons as explored', () => {
    const firstLessonId = allLessons.find((lesson) => lesson.track === 'junior' && lesson.title === 'Numbers 1 to 4')!.id;
    act(() => patchActive((p) => applyLesson(p, firstLessonId, { stars: 2, mastered: true, correct: 8, total: 10 }, TODAY())));
    render(<App />);
    const map = screen.getByRole('region', { name: 'Adventure learning map' });
    expect(within(map).getByText('1 of 12 stops explored')).toBeInTheDocument();
    expect(within(map).getByRole('progressbar', { name: 'Learning map progress' })).toHaveAttribute('aria-valuenow', '8');
    expect(within(map).getByText('Island explored')).toBeInTheDocument();
    expect(within(map).getByText(/Next stop:/)).toHaveTextContent('The heaven bead');
  });

  it('shows the lessons with the Rewards tab, and the rewards for a new child', () => {
    render(<App />);
    expect(within(screen.getByRole('region', { name: 'Adventure learning map' })).getByRole('button', { name: /Numbers 1 to 4/ })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('tab', { name: /Rewards/ }));
    expect(screen.getByText('⭐ 0')).toBeInTheDocument();
    expect(screen.getByText(/Practice today to start a new streak/)).toBeInTheDocument();
    expect(screen.getByText(/3 more stars to reach/)).toBeInTheDocument();
  });

  it('shows the adventure treasure collection and marks earned rewards', () => {
    patchActive((p) => ({ ...p, starsEarned: 8 }));
    render(<App />);
    fireEvent.click(screen.getByRole('tab', { name: /Rewards/ }));
    const collection = screen.getByRole('list', { name: 'Island reward collection' });
    expect(within(collection).getByText('Sandy Beach')).toBeInTheDocument();
    expect(within(collection).getByText('Shiny Shell')).toBeInTheDocument();
    expect(within(collection).getByText('Crabby Cove')).toBeInTheDocument();
    expect(within(collection).getAllByText('Discovered ✓')).toHaveLength(3);
    expect(within(collection).getAllByText('Mystery treasure')).toHaveLength(7);
    expect(screen.getByText(/YOUR NEXT DISCOVERY/i)).toBeInTheDocument();
  });

  it('celebrates the full treasure collection without changing reward thresholds', () => {
    patchActive((p) => ({ ...p, starsEarned: 150 }));
    render(<App />);
    fireEvent.click(screen.getByRole('tab', { name: /Rewards/ }));
    expect(screen.getByRole('status')).toHaveTextContent('Treasure Island discovered');
    expect(screen.getByText('10/10')).toBeInTheDocument();
  });

  it('presents all four practice activities as clear adventure challenges', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('tab', { name: /Practice/ }));
    const world = screen.getByRole('region', { name: 'Practice game world' });
    expect(within(world).getByRole('button', { name: /Flash\. Spot the number/ })).toBeInTheDocument();
    expect(within(world).getByRole('button', { name: /Rhythm\. Solve each sum/ })).toBeInTheDocument();
    expect(within(world).getByRole('button', { name: /Listening\. Listen carefully/ })).toBeInTheDocument();
    expect(within(world).getByRole('button', { name: /Mental\. Picture the beads/ })).toBeInTheDocument();
    expect(world).toHaveTextContent('Ready for your first round');
  });

  it('opens the existing Flash drill flow from its adventure challenge card', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('tab', { name: /Practice/ }));
    fireEvent.click(screen.getByRole('button', { name: /Flash\. Spot the number/ }));
    expect(screen.getByRole('heading', { name: /Flash/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Start ▶' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
  });

  it('shows the streak chip once the child has practised', () => {
    patchActive((p) => applyLesson(p, 'j-01', { stars: 3, mastered: true, correct: 10, total: 10 }, TODAY()));
    render(<App />);
    expect(screen.getByLabelText('1 day streak')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('tab', { name: /Rewards/ }));
    expect(screen.getByText('⭐ 3')).toBeInTheDocument();
    expect(screen.getAllByText('Shiny Shell').length).toBeGreaterThan(0); // reached at 3 stars
  });

  it('opens lessons a parent opened by hand', () => {
    patchActive((p) => ({ ...p, unlockedOverride: ['j-03-add-1-to-4'] }));
    render(<App />);
    expect(screen.getByRole('button', { name: /Adding 1 to 4/ })).toBeEnabled();
    expect(screen.getByRole('button', { name: /Friends of 5: adding/ })).toBeDisabled();
  });

  it('shows a rest screen instead of the lessons when the daily limit is used up', () => {
    patchActive((p) => addTime({ ...p, dailyLimitMin: 10 }, TODAY(), 600));
    render(<App />);
    expect(screen.getByRole('region', { name: 'Time to rest' })).toBeInTheDocument();
    expect(screen.queryByText('Numbers 1 to 4')).toBeNull();
    const rest = screen.getByRole('region', { name: 'Time to rest' });
    expect(within(rest).getByRole('button', { name: /Parents/ })).toBeInTheDocument();
  });

  it('does not rest while there is time left', () => {
    patchActive((p) => addTime({ ...p, dailyLimitMin: 15 }, TODAY(), 600));
    render(<App />);
    expect(screen.queryByRole('region', { name: 'Time to rest' })).toBeNull();
    expect(within(screen.getByRole('region', { name: 'Adventure learning map' })).getByRole('button', { name: /Numbers 1 to 4/ })).toBeInTheDocument();
  });

  it('lets children pick who is playing when there is more than one', () => {
    useProgress.getState().addProfile('Leo');
    render(<App />);
    const who = screen.getByRole('group', { name: 'Who is playing?' });
    fireEvent.click(within(who).getByRole('button', { name: /Explorer/ }));
    expect(active().name).toBe('Explorer');
    fireEvent.click(within(who).getByRole('button', { name: /Leo/ }));
    expect(active().name).toBe('Leo');
  });
});

describe('parent gate', () => {
  it('opens the parent area after the right answer', () => {
    render(<App />);
    openParentArea();
    expect(screen.getByRole('region', { name: 'Parent area' })).toBeInTheDocument();
  });

  it('stays closed after a wrong answer and asks a new question', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('button', { name: 'Parents' }));
    typeOnPad(gateAnswer() + 1);
    expect(screen.queryByRole('region', { name: 'Parent area' })).toBeNull();
    expect(screen.getByText(/Not quite/)).toBeInTheDocument();
    typeOnPad(gateAnswer()); // new question, answer it properly
    expect(screen.getByRole('region', { name: 'Parent area' })).toBeInTheDocument();
  });

  it('can be cancelled', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('button', { name: 'Parents' }));
    fireEvent.click(screen.getByRole('button', { name: 'Back' }));
    expect(within(screen.getByRole('region', { name: 'Adventure learning map' })).getByRole('button', { name: /Numbers 1 to 4/ })).toBeInTheDocument();
  });
});

describe('parent area', () => {
  it('shows a clear family overview with progress, next lesson and quick stats', () => {
    render(<App />);
    openParentArea();
    expect(screen.getByRole('heading', { name: /Parent dashboard/ })).toBeInTheDocument();
    const overview = screen.getByRole('region', { name: 'Learning overview' });
    expect(overview).toHaveTextContent("Explorer's journey");
    expect(overview).toHaveTextContent('Next up: Numbers 1 to 4');
    expect(within(overview).getByRole('img', { name: '0% of lessons completed' })).toBeInTheDocument();
    expect(overview).toHaveTextContent('Stars');
    expect(overview).toHaveTextContent('Today’s play');
    expect(screen.getByRole('heading', { name: 'Children & profiles' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Backup & data' })).toBeInTheDocument();
  });

  it('updates the parent overview when switching child profiles', () => {
    useProgress.getState().addProfile('Mia');
    render(<App />);
    openParentArea();
    const children = screen.getByRole('group', { name: 'Choose a child' });
    fireEvent.click(within(children).getByRole('button', { name: /Mia/ }));
    expect(screen.getByRole('region', { name: 'Learning overview' })).toHaveTextContent("Mia's journey");
    expect(active().name).toBe('Mia');
  });

  it('sets the daily limit', () => {
    render(<App />);
    openParentArea();
    fireEvent.change(screen.getByLabelText('Play time per day'), { target: { value: '20' } });
    expect(active().dailyLimitMin).toBe(20);
    fireEvent.change(screen.getByLabelText('Play time per day'), { target: { value: '' } });
    expect(active().dailyLimitMin).toBeNull();
  });

  it('unlocks a lesson by hand and unlocks all lessons', () => {
    render(<App />);
    openParentArea();
    fireEvent.click(screen.getByLabelText('Unlock Adding 1 to 4'));
    expect(active().unlockedOverride).toEqual(['j-03-add-1-to-4']);
    fireEvent.click(screen.getByRole('button', { name: 'Unlock all' }));
    expect(active().unlockedOverride).toHaveLength(12);
  });

  it('adds a child and switches to them', () => {
    render(<App />);
    openParentArea();
    fireEvent.change(screen.getByPlaceholderText('Name'), { target: { value: 'Leo' } });
    fireEvent.click(screen.getByRole('button', { name: 'Add' }));
    expect(useProgress.getState().profiles.map((p) => p.name)).toEqual(['Explorer', 'Leo']);
    expect(active().name).toBe('Leo');
    expect(screen.getByRole('status')).toHaveTextContent('Leo was added');
  });

  it('renames the child when the name field loses focus', () => {
    render(<App />);
    openParentArea();
    const name = screen.getByLabelText('Name');
    fireEvent.change(name, { target: { value: 'Mia' } });
    fireEvent.blur(name);
    expect(active().name).toBe('Mia');
  });

  it('shows weak spots by lesson name', () => {
    patchActive((p) => applyLesson(p, 'j-04-friends-of-5', { stars: 0, mastered: false, correct: 3, total: 10 }, TODAY()));
    render(<App />);
    openParentArea();
    const row = screen.getByText('30% correct').closest('li')!;
    expect(row).toHaveTextContent('Friends of 5: adding');
  });

  it('asks before resetting a child and does nothing when cancelled', () => {
    patchActive((p) => applyLesson(p, 'j-01', { stars: 3, mastered: true, correct: 10, total: 10 }, TODAY()));
    render(<App />);
    openParentArea();
    fireEvent.click(screen.getByRole('button', { name: /Reset Explorer/ }));
    expect(screen.getByRole('alertdialog')).toHaveTextContent('Reset all of Explorer');
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    expect(active().completed).toEqual(['j-01']);

    fireEvent.click(screen.getByRole('button', { name: /Reset Explorer/ }));
    fireEvent.click(screen.getByRole('button', { name: 'Yes, continue' }));
    expect(active().completed).toEqual([]);
    expect(active().starsEarned).toBe(0);
  });

  it('exports a backup file', () => {
    const create = vi.fn((_blob: Blob) => 'blob:fake');
    const revoke = vi.fn();
    Object.assign(URL, { createObjectURL: create, revokeObjectURL: revoke });
    render(<App />);
    openParentArea();
    fireEvent.click(screen.getByRole('button', { name: 'Export backup' }));
    expect(create).toHaveBeenCalledTimes(1);
    expect(create.mock.calls[0][0]).toBeInstanceOf(Blob);
    expect(revoke).toHaveBeenCalledWith('blob:fake');
    expect(screen.getByRole('status')).toHaveTextContent('Backup file saved');
  });

  it('imports a backup after confirmation', async () => {
    const backup = buildExport([newProfile('a', 'Mia', '🐼'), newProfile('b', 'Leo', '🦊')], 'b');
    render(<App />);
    openParentArea();
    const input = screen.getByLabelText('Backup file');
    fireEvent.change(input, { target: { files: [new File([backup], 'backup.json', { type: 'application/json' })] } });
    expect(await screen.findByRole('alertdialog')).toHaveTextContent('Replace everything');
    expect(useProgress.getState().profiles).toHaveLength(1); // nothing changed yet
    fireEvent.click(screen.getByRole('button', { name: 'Yes, continue' }));
    expect(useProgress.getState().profiles.map((p) => p.name)).toEqual(['Mia', 'Leo']);
    expect(active().name).toBe('Leo');
  });

  it('keeps the data and explains when an imported file is not a backup', async () => {
    render(<App />);
    openParentArea();
    const input = screen.getByLabelText('Backup file');
    fireEvent.change(input, { target: { files: [new File(['hello'], 'x.json')] } });
    fireEvent.click(await screen.findByRole('button', { name: 'Yes, continue' }));
    expect(screen.getByRole('status')).toHaveTextContent('not valid JSON');
    expect(useProgress.getState().profiles).toHaveLength(1);
  });

  it('goes back to the home screen with Done', () => {
    render(<App />);
    openParentArea();
    fireEvent.click(screen.getByRole('button', { name: 'Done' }));
    expect(within(screen.getByRole('region', { name: 'Adventure learning map' })).getByRole('button', { name: /Numbers 1 to 4/ })).toBeInTheDocument();
  });
});

describe('celebration', () => {
  it('announces the newest stop and can be dismissed', () => {
    const onClose = vi.fn();
    render(<Celebration stops={[STOPS[1], STOPS[2]]} onClose={onClose} />);
    expect(screen.getByRole('status')).toHaveTextContent('Crabby Cove');
    fireEvent.click(screen.getByRole('button', { name: 'Yay!' }));
    expect(onClose).toHaveBeenCalled();
  });

  it('shows nothing when there are no new stops', () => {
    const { container } = render(<Celebration stops={[]} onClose={() => {}} />);
    expect(container).toBeEmptyDOMElement();
  });
});

describe('usePlayTimer', () => {
  it('reports the seconds played when play stops', () => {
    vi.useFakeTimers();
    const flush = vi.fn();
    const { rerender } = renderHook(({ on }) => usePlayTimer(on, flush), { initialProps: { on: true } });
    act(() => {
      vi.advanceTimersByTime(7000);
    });
    expect(flush).not.toHaveBeenCalled();
    rerender({ on: false });
    expect(flush).toHaveBeenCalledWith(7);
  });

  it('does not count time while the page is hidden', () => {
    vi.useFakeTimers();
    const flush = vi.fn();
    const { rerender } = renderHook(({ on }) => usePlayTimer(on, flush), { initialProps: { on: true } });
    act(() => {
      vi.advanceTimersByTime(3000);
    });
    Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => 'hidden' });
    act(() => {
      vi.advanceTimersByTime(20000);
    });
    Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => 'visible' });
    rerender({ on: false });
    expect(flush).toHaveBeenCalledWith(3);
  });

  it('reports nothing when nothing was played', () => {
    const flush = vi.fn();
    const { rerender } = renderHook(({ on }) => usePlayTimer(on, flush), { initialProps: { on: true } });
    rerender({ on: false });
    expect(flush).not.toHaveBeenCalled();
  });
});
