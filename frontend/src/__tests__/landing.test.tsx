import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import App from '../App';
import LandingPage from '../components/LandingPage';

describe('title screen', () => {
  it('is the first screen: the landing page renders and the game shell is hidden', () => {
    const html = renderToStaticMarkup(<App />);
    expect(html).toContain('CUBE');
    expect(html).toContain('VERSE');
    expect(html).toContain('ROLL • COLLECT • CONQUER');
    expect(html).toContain('Roll through the grid. Collect all six colours. Conquer every puzzle.');
    expect(html).toContain('START GAME');
    expect(html).toMatch(/class="app-shell" hidden/);
    // The game is not created until START GAME is pressed.
    expect(html).not.toContain('Connecting to the CUBEVERSE backend');
  });

  it('shows one prominent START GAME button', () => {
    const html = renderToStaticMarkup(<LandingPage leaving={false} onStart={() => undefined} />);
    expect(html.match(/START GAME/g)?.length).toBe(1);
    expect(html).toContain('class="start-btn"');
  });

  it('disables START GAME while the page is fading out', () => {
    const html = renderToStaticMarkup(<LandingPage leaving onStart={() => undefined} />);
    expect(html).toContain('disabled');
    expect(html).toContain('landing leaving');
  });
});
