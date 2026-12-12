import { TargetingProfile } from '../types/startio';

export const DEFAULT_USER_AGENTS = [
  'Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36',
  'Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36',
  'Mozilla/5.0 (Linux; Android 14; 23116PN5BC) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36',
  'Mozilla/5.0 (Linux; Android 13; CPH2449) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.6613.146 Mobile Safari/537.36',
].join(',\n');

/**
 * Splits comma-separated User-Agent strings while respecting parentheses
 * such as "(KHTML, like Gecko)" so standard UA strings stay intact.
 */
export function parseCommaSeparatedUserAgents(raw: string): string[] {
  if (!raw || !raw.trim()) return [];

  const results: string[] = [];
  let current = '';
  let depth = 0;

  for (let i = 0; i < raw.length; i++) {
    const ch = raw[i];
    if (ch === '(') {
      depth++;
      current += ch;
    } else if (ch === ')') {
      depth = Math.max(0, depth - 1);
      current += ch;
    } else if ((ch === ',' || ch === '\n') && depth === 0) {
      const trimmed = current.trim();
      if (trimmed.length > 0) {
        results.push(trimmed);
      }
      current = '';
    } else {
      current += ch;
    }
  }

  const tail = current.trim();
  if (tail.length > 0) {
    results.push(tail);
  }

  return results;
}

export function extractUaSummary(ua: string): TargetingProfile {
  const androidMatch = ua.match(/Android\s+([\d.]+)/i);
  const modelMatch = ua.match(/Android\s+[\d.]+;\s*([^)]+)\)/i);
  const chromeMatch = ua.match(/Chrome\/([\d.]+)/i);

  let deviceModel = 'Generic Android';
  if (modelMatch && modelMatch[1]) {
    const parts = modelMatch[1]
      .split(';')
      .map((s) => s.trim())
      .filter((s) => s && !/^Build\//i.test(s) && s !== 'wv' && s !== 'K');
    if (parts.length > 0) {
      deviceModel = parts[parts.length - 1].replace(/\s+Build\/.*$/i, '');
    }
  }

  return {
    osVersion: androidMatch ? `Android ${androidMatch[1]}` : 'Android OS',
    deviceModel,
    browserEngine: chromeMatch ? `Chrome ${chromeMatch[1].split('.')[0]}` : 'WebView',
  };
}
