import { act, fireEvent, render, renderHook, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App';
import { ErrorBoundary } from './ErrorBoundary';
import { SETTINGS_KEY, useSettings } from './store/settings';
import { useProgress } from './store/progress';
import { useInstallPrompt } from './useInstallPrompt';
import { resetVoiceCache, setSoundEnabled, setVoiceEnabled, setVoiceName, speak } from './audio';
import { allLessons } from './curriculum';
import { STAGES } from './mental/engine';
import voicePhrases from './voice-phrases.json';

const typeOnPad = (n: number) => {
  for (const ch of String(n)) fireEvent.click(screen.getByRole('button', { name: ch }));
  fireEvent.click(screen.getByRole('button', { name: 'Check answer' }));
};

const openParentArea = () => {
  fireEvent.click(screen.getByRole('button', { name: 'Parents' }));
  const m = screen.getByText(/What is \d+ × \d\?/).textContent!.match(/(\d+) × (\d)/)!;
  typeOnPad(Number(m[1]) * Number(m[2]));
};

beforeEach(() => {
  localStorage.clear();
  useProgress.getState().resetAll();
  useSettings.setState({ sound: true, voice: true, voiceName: 'Kore', reduceMotion: false });
  resetVoiceCache();
  setVoiceName('Kore');
  delete document.documentElement.dataset.reduceMotion;
});

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
  setSoundEnabled(true);
  setVoiceEnabled(true);
});

describe('error boundary', () => {
  const Boom = () => {
    throw new Error('boom');
  };

  it('shows a friendly screen instead of a blank page', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    render(
      <ErrorBoundary>
        <Boom />
      </ErrorBoundary>
    );
    expect(screen.getByRole('alert')).toHaveTextContent('Your stars are safe');
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });

  it('renders children normally when nothing is wrong', () => {
    render(
      <ErrorBoundary>
        <p>all good</p>
      </ErrorBoundary>
    );
    expect(screen.getByText('all good')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).toBeNull();
  });
});

describe('settings', () => {
  it('are remembered on the device', () => {
    useSettings.getState().setVoice(false);
    useSettings.getState().setVoiceName('Puck');
    useSettings.getState().setReduceMotion(true);
    const saved = JSON.parse(localStorage.getItem(SETTINGS_KEY)!);
    expect(saved.state).toEqual({ sound: true, voice: false, voiceName: 'Puck', reduceMotion: true });
  });

  it('the header button turns sound off and on', () => {
    render(<App />);
    fireEvent.click(screen.getByRole('button', { name: 'Turn sound off' }));
    expect(useSettings.getState().sound).toBe(false);
    fireEvent.click(screen.getByRole('button', { name: 'Turn sound on' }));
    expect(useSettings.getState().sound).toBe(true);
  });

  it('reduce motion is applied to the page', () => {
    useSettings.setState({ reduceMotion: true });
    render(<App />);
    expect(document.documentElement.dataset.reduceMotion).toBe('on');
    act(() => useSettings.setState({ reduceMotion: false }));
    expect(document.documentElement.dataset.reduceMotion).toBe('off');
  });

  it('parents can change them in the parent area', () => {
    render(<App />);
    openParentArea();
    expect(screen.queryByLabelText('Voice')).toBeNull(); // only one voice has clips
    fireEvent.click(screen.getByLabelText('Spoken instructions'));
    expect(useSettings.getState().voice).toBe(false);
    fireEvent.click(screen.getByLabelText('Sounds'));
    expect(useSettings.getState().sound).toBe(false);
    fireEvent.click(screen.getByLabelText(/Reduce motion/));
    expect(useSettings.getState().reduceMotion).toBe(true);
  });
});

describe('voice', () => {
  const stubSpeech = () => {
    const speakFn = vi.fn();
    vi.stubGlobal('speechSynthesis', { speak: speakFn, cancel: vi.fn() });
    vi.stubGlobal('SpeechSynthesisUtterance', class { constructor(public text: string) {} });
    return speakFn;
  };

  it('speaks when sound and voice are on', () => {
    const speakFn = stubSpeech();
    vi.stubGlobal('Audio', undefined); // no clips: browser voice
    speak('hello');
    expect(speakFn).toHaveBeenCalledTimes(1);
  });

  it('is silent when voice is off, even with sound on', () => {
    const speakFn = stubSpeech();
    setVoiceEnabled(false);
    speak('hello');
    expect(speakFn).not.toHaveBeenCalled();
  });

  it('is silent when sound is muted, even with voice on', () => {
    const speakFn = stubSpeech();
    setSoundEnabled(false);
    speak('hello');
    expect(speakFn).not.toHaveBeenCalled();
  });

  it('plays pre-generated clip for fixed phrases and falls back on error', async () => {
    const speakFn = stubSpeech();
    const instances: { src: string; play: ReturnType<typeof vi.fn>; pause: ReturnType<typeof vi.fn>; currentTime: number; onerror?: () => void }[] = [];
    vi.stubGlobal(
      'Audio',
      class {
        src: string;
        preload = '';
        currentTime = 0;
        onerror?: () => void;
        play = vi.fn(() => Promise.resolve());
        pause = vi.fn();
        constructor(src: string) {
          this.src = src;
          instances.push(this);
        }
      }
    );

    setVoiceName('Puck');
    speak('Great job!');
    expect(instances).toHaveLength(1);
    expect(instances[0].src).toBe('/voice/Puck/great-job.mp3');
    expect(instances[0].play).toHaveBeenCalledTimes(1);
    expect(speakFn).not.toHaveBeenCalled();

    // Simulate missing clip -> falls back to Web Speech
    instances[0].onerror?.();
    expect(speakFn).toHaveBeenCalledTimes(1);
  });

  it('includes all lesson intros and mental stages in voice-phrases.json', () => {
    const phraseValues = new Set(Object.values(voicePhrases));
    for (const lesson of allLessons) {
      expect(phraseValues.has(lesson.intro.voice)).toBe(true);
    }
    for (const stage of STAGES) {
      expect(phraseValues.has(stage.voice)).toBe(true);
    }
  });
});

describe('install prompt', () => {
  const fireInstallEvent = (outcome: 'accepted' | 'dismissed') => {
    const prompt = vi.fn().mockResolvedValue(undefined);
    const event = Object.assign(new Event('beforeinstallprompt', { cancelable: true }), {
      prompt,
      userChoice: Promise.resolve({ outcome })
    });
    act(() => {
      window.dispatchEvent(event);
    });
    return { prompt, event };
  };

  it('offers installing once the browser allows it, and only once', async () => {
    const { result } = renderHook(() => useInstallPrompt());
    expect(result.current.canInstall).toBe(false);
    const { prompt, event } = fireInstallEvent('accepted');
    expect(event.defaultPrevented).toBe(true); // we show our own button instead of the mini bar
    expect(result.current.canInstall).toBe(true);
    let outcome: string | null = null;
    await act(async () => {
      outcome = await result.current.install();
    });
    expect(prompt).toHaveBeenCalledTimes(1);
    expect(outcome).toBe('accepted');
    expect(result.current.canInstall).toBe(false);
  });

  it('reports installed after the app is installed', () => {
    const { result } = renderHook(() => useInstallPrompt());
    fireInstallEvent('accepted');
    act(() => {
      window.dispatchEvent(new Event('appinstalled'));
    });
    expect(result.current.installed).toBe(true);
    expect(result.current.canInstall).toBe(false);
  });

  it('does nothing when installing is not available', async () => {
    const { result } = renderHook(() => useInstallPrompt());
    await act(async () => {
      expect(await result.current.install()).toBeNull();
    });
  });

  it('the parent area shows an install button when available and manual steps otherwise', () => {
    render(<App />);
    openParentArea();
    expect(screen.getByText(/Add to Home Screen/)).toBeInTheDocument();
    fireInstallEvent('dismissed');
    expect(screen.getByRole('button', { name: 'Install on this device' })).toBeInTheDocument();
  });
});
