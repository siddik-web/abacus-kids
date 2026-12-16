import { Component } from 'react';
import type { ErrorInfo, ReactNode } from 'react';

interface Props {
  children: ReactNode;
}

/** If something unexpected breaks, show a friendly screen instead of a blank page. Progress is saved on the device and is not lost. */
export class ErrorBoundary extends Component<Props, { failed: boolean }> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Abacus Kids hit a problem', error, info.componentStack);
  }

  render() {
    if (!this.state.failed) return this.props.children;
    return (
      <main className="app">
        <section className="card center" role="alert">
          <span className="rest-icon" aria-hidden="true">
            🙈
          </span>
          <h1 className="page-title">Oops, something went wrong</h1>
          <p className="big">Your stars are safe. Let's try again!</p>
          <button className="btn big-btn" onClick={() => window.location.reload()}>
            Try again
          </button>
        </section>
      </main>
    );
  }
}
