/**
 * Cross-platform random IDs.
 *
 * `crypto.randomUUID()` is available on modern Hermes (RN 0.78+) but we
 * still guard it for safety. The fallback uses `Math.random` which is
 * fine for client-side IDs (collisions are vanishingly unlikely at this
 * scale and the IDs are never used as security tokens).
 */
export function newId(): string {
  try {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID();
    }
  } catch {
    // fall through
  }
  // RFC4122 v4-ish without depending on crypto.
  const hex = '0123456789abcdef';
  const r = (n: number) => {
    let s = '';
    for (let i = 0; i < n; i += 1) s += hex[(Math.random() * 16) | 0];
    return s;
  };
  return `${r(8)}-${r(4)}-4${r(3)}-${'89ab'[(Math.random() * 4) | 0]}${r(3)}-${r(12)}`;
}
