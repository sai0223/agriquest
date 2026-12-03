import test from 'node:test';
import assert from 'node:assert/strict';
import {guideLanguage, guideText} from '../src/components/guideLanguage.js';

test('guide language follows each question and preserves the selected plot identifier', () => {
  for (const [question, expected] of [['నా మడి చూపించండి', 'te'], ['Show my plot', 'en']]) {
    const language = guideLanguage(question);
    assert.equal(language, expected);
    const title = guideText(language, 'Selected plot {plot}', 'B3');
    assert.match(title, /B3/);
    assert.equal(/[\u0c00-\u0c7f]/.test(title), expected === 'te');
  }
});
