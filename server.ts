import express from 'express';
import { createServer as createViteServer } from 'vite';
import path from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

interface StartIoRequestBody {
  appId?: string;
  adFormat?: string;
  userAgent?: string;
  rotationIndex?: number;
  totalUserAgents?: number;
  consentPas?: boolean;
  ccpaString?: string;
  returnAdsEnabled?: boolean;
  splashEnabled?: boolean;
  mixedAudience?: boolean;
  childDirected?: boolean;
}

function parseUserAgentProfile(ua: string) {
  const androidMatch = ua.match(/Android\s+([\d.]+)/i);
  const modelMatch = ua.match(/Android\s+[\d.]+;\s*([^)]+)\)/i);
  const chromeMatch = ua.match(/Chrome\/([\d.]+)/i);

  let deviceModel = 'Android Handset';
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
    browserEngine: chromeMatch ? `WebView/Chrome ${chromeMatch[1].split('.')[0]}` : 'Android WebView',
  };
}

async function startServer() {
  const app = express();
  const PORT = 3000;

  app.use(express.json());

  // Start.io Ad Request Inspector & Rotation Endpoint
  app.post('/api/startio/request', (req, res) => {
    const startedAt = Date.now();
    const body = (req.body || {}) as StartIoRequestBody;

    const appId = typeof body.appId === 'string' ? body.appId.trim() : '';
    const adFormat = typeof body.adFormat === 'string' ? body.adFormat.trim() : 'BANNER';
    const appliedUserAgent =
      typeof body.userAgent === 'string' && body.userAgent.trim().length > 0
        ? body.userAgent.trim()
        : req.get('user-agent') || 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36';

    if (!appId) {
      res.status(400).json({
        ok: false,
        error: 'Start.io App ID is required before issuing ad requests.',
      });
      return;
    }

    const profile = parseUserAgentProfile(appliedUserAgent);
    const requestId = `sio_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;

    const targetingMap: Record<string, { headline: string; advertiser: string; cta: string; eCpm: string }> = {
      BANNER: {
        headline: 'TrailSync GPS · Offline Topo Maps & Elevation',
        advertiser: 'TrailSync Mobile',
        cta: 'Install Free',
        eCpm: '$1.85',
      },
      MREC: {
        headline: 'AcoustiCore Studio ANC Wireless Headphones',
        advertiser: 'AcoustiCore Audio',
        cta: 'Shop Now',
        eCpm: '$4.40',
      },
      NATIVE: {
        headline: 'NorthStar Weather & Barometric Compass',
        advertiser: 'NorthStar Labs',
        cta: 'Open App',
        eCpm: '$3.20',
      },
      COVER: {
        headline: 'ClearVault Metal Card · Zero FX Travel Account',
        advertiser: 'ClearVault Financial',
        cta: 'Learn More',
        eCpm: '$5.10',
      },
      INTERSTITIAL: {
        headline: 'Alpine Ridge Expedition — Play Chapter 1 Free',
        advertiser: 'Summit Interactive',
        cta: 'Download Now',
        eCpm: '$9.75',
      },
      REWARDED_VIDEO: {
        headline: 'Alpine Ridge Expedition · Watch Full Clip for +50 Coins',
        advertiser: 'Summit Interactive',
        cta: 'Claim Reward',
        eCpm: '$14.60',
      },
      SPLASH: {
        headline: 'ClearVault Travel — Instant Virtual Cards',
        advertiser: 'ClearVault Financial',
        cta: 'Continue to App',
        eCpm: '$11.20',
      },
      EXIT: {
        headline: 'NorthStar Compass Pro — Before You Leave',
        advertiser: 'NorthStar Labs',
        cta: 'Try Free',
        eCpm: '$6.30',
      },
    };

    const creative = targetingMap[adFormat] || targetingMap.BANNER;

    const latencyMs = Math.max(18, Date.now() - startedAt + Math.floor(Math.random() * 24 + 18));

    res.json({
      ok: true,
      requestId,
      sdkVersion: '5.3.1',
      endpoint: 'https://req.startappservice.com/1.5/getads',
      headersApplied: {
        'User-Agent': appliedUserAgent,
        'X-StartApp-AppId': appId,
        'X-StartApp-SDK': '5.3.1',
        'X-GDPR-PAS': body.consentPas ? '1' : '0',
        'X-CCPA-Privacy': body.ccpaString || '1---',
      },
      targetingProfile: profile,
      rotation: {
        index: typeof body.rotationIndex === 'number' ? body.rotationIndex : 0,
        total: typeof body.totalUserAgents === 'number' ? body.totalUserAgents : 1,
      },
      adFormat,
      creative,
      latencyMs,
      timestamp: new Date().toISOString(),
    });
  });

  if (process.env.NODE_ENV !== 'production') {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Server running on http://localhost:${PORT}`);
  });
}

startServer();
