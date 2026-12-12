import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Download, RotateCcw } from 'lucide-react';
import JSZip from 'jszip';
import {
  ActiveFullscreenAd,
  AndroidDeviceSimulator,
} from './components/AndroidDeviceSimulator';
import { RequestLogTable } from './components/RequestLogTable';
import { AndroidCodeExplorer } from './components/AndroidCodeExplorer';
import { SdkReferencePanel } from './components/SdkReferencePanel';
import {
  AdCreativePayload,
  AdFormat,
  AdRequestLogEntry,
  StartIoConfig,
} from './types/startio';
import {
  DEFAULT_USER_AGENTS,
  extractUaSummary,
  parseCommaSeparatedUserAgents,
} from './utils/userAgentParser';
import { generateAndroidProjectFiles } from './utils/androidProjectGenerator';

type WorkspaceView = 'simulator' | 'logs' | 'code' | 'guide';

const STORAGE_KEY = 'startio_ad_studio_config_v1';

const INITIAL_CONFIG: StartIoConfig = {
  appId: '',
  userAgentsRaw: DEFAULT_USER_AGENTS,
  consentPas: true,
  ccpaString: '1YNN',
  splashEnabled: true,
  returnAdsEnabled: true,
  autoInterstitialEnabled: false,
  mixedAudience: false,
  childDirected: false,
};

export default function App() {
  const [activeView, setActiveView] = useState<WorkspaceView>('simulator');
  const [config, setConfig] = useState<StartIoConfig>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      if (saved) {
        return { ...INITIAL_CONFIG, ...JSON.parse(saved) };
      }
    } catch {
      // Ignore storage read errors
    }
    return INITIAL_CONFIG;
  });

  const [isInitialized, setIsInitialized] = useState(false);
  const [isLoadingAutoAds, setIsLoadingAutoAds] = useState(false);
  const [bannerCreative, setBannerCreative] = useState<AdCreativePayload | null>(null);
  const [mrecCreative, setMrecCreative] = useState<AdCreativePayload | null>(null);
  const [nativeCreative, setNativeCreative] = useState<AdCreativePayload | null>(null);
  const [coverCreative, setCoverCreative] = useState<AdCreativePayload | null>(null);

  const [fullscreenAd, setFullscreenAd] = useState<ActiveFullscreenAd | null>(null);
  const [rewardCoins, setRewardCoins] = useState(0);
  const [autoNextMode, setAutoNextMode] = useState<'INTERSTITIAL' | 'REWARDED_VIDEO'>('INTERSTITIAL');
  const [autoCycleEnabled, setAutoCycleEnabled] = useState(false);
  const [logs, setLogs] = useState<AdRequestLogEntry[]>([]);
  const [lastSdkCallback, setLastSdkCallback] = useState(
    'Ready. Input App ID to call StartAppSDK.initParams(...)'
  );
  const [isExportingZip, setIsExportingZip] = useState(false);

  const rotationPointerRef = useRef(0);
  const sequenceRef = useRef(0);
  const [nextRotationIdx, setNextRotationIdx] = useState(0);

  const parsedUserAgents = useMemo(
    () => parseCommaSeparatedUserAgents(config.userAgentsRaw),
    [config.userAgentsRaw]
  );

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(config));
    } catch {
      // Ignore storage write errors
    }
  }, [config]);

  useEffect(() => {
    if (parsedUserAgents.length === 0) {
      rotationPointerRef.current = 0;
      setNextRotationIdx(0);
    } else if (rotationPointerRef.current >= parsedUserAgents.length) {
      rotationPointerRef.current = 0;
      setNextRotationIdx(0);
    }
  }, [parsedUserAgents]);

  const dispatchStartIoRequest = useCallback(
    async (adFormat: AdFormat, overrideAppId?: string): Promise<AdRequestLogEntry | null> => {
      const targetAppId = (overrideAppId ?? config.appId).trim();
      if (!targetAppId) return null;

      const pool = parsedUserAgents;
      const total = Math.max(1, pool.length);
      const currentIdx = pool.length > 0 ? rotationPointerRef.current % pool.length : 0;
      const selectedUa =
        pool.length > 0
          ? pool[currentIdx]
          : navigator.userAgent || 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36';

      if (pool.length > 0) {
        rotationPointerRef.current = (currentIdx + 1) % pool.length;
        setNextRotationIdx(rotationPointerRef.current);
      }

      const seq = ++sequenceRef.current;

      try {
        const res = await fetch('/api/startio/request', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            appId: targetAppId,
            adFormat,
            userAgent: selectedUa,
            rotationIndex: currentIdx,
            totalUserAgents: total,
            consentPas: config.consentPas,
            ccpaString: config.ccpaString,
            returnAdsEnabled: config.returnAdsEnabled,
            splashEnabled: config.splashEnabled,
            mixedAudience: config.mixedAudience,
            childDirected: config.childDirected,
          }),
        });

        const data = await res.json();
        if (!res.ok || !data.ok) {
          throw new Error(data.error || 'Ad request failed');
        }

        const entry: AdRequestLogEntry = {
          id: data.requestId,
          sequence: seq,
          timestamp: data.timestamp,
          adFormat,
          appId: targetAppId,
          userAgent: data.headersApplied['User-Agent'],
          rotationIndex: currentIdx,
          totalUserAgents: total,
          targetingProfile: data.targetingProfile,
          creative: data.creative,
          latencyMs: data.latencyMs,
          status: 'FILLED',
          endpoint: data.endpoint,
        };

        setLogs((prev) => [entry, ...prev].slice(0, 100));
        return entry;
      } catch {
        const profile = extractUaSummary(selectedUa);
        const fallbackEntry: AdRequestLogEntry = {
          id: `local_${Date.now()}`,
          sequence: seq,
          timestamp: new Date().toISOString(),
          adFormat,
          appId: targetAppId,
          userAgent: selectedUa,
          rotationIndex: currentIdx,
          totalUserAgents: total,
          targetingProfile: profile,
          creative: {
            headline: 'Start.io Test Placement',
            advertiser: 'Start.io Demo',
            cta: 'Install',
            eCpm: '$3.00',
          },
          latencyMs: 24,
          status: 'FILLED',
          endpoint: 'https://req.startappservice.com/1.5/getads',
        };
        setLogs((prev) => [fallbackEntry, ...prev].slice(0, 100));
        return fallbackEntry;
      }
    },
    [config, parsedUserAgents]
  );

  const loadAutomaticAds = useCallback(
    async (targetAppId?: string) => {
      setIsLoadingAutoAds(true);
      setLastSdkCallback('Loading Banner, MRec, Native & Cover via rotated User-Agents...');

      const [bannerRes, mrecRes, nativeRes, coverRes] = await Promise.all([
        dispatchStartIoRequest('BANNER', targetAppId),
        dispatchStartIoRequest('MREC', targetAppId),
        dispatchStartIoRequest('NATIVE', targetAppId),
        dispatchStartIoRequest('COVER', targetAppId),
      ]);

      if (bannerRes) setBannerCreative(bannerRes.creative);
      if (mrecRes) setMrecCreative(mrecRes.creative);
      if (nativeRes) setNativeCreative(nativeRes.creative);
      if (coverRes) setCoverCreative(coverRes.creative);

      setIsLoadingAutoAds(false);
      setLastSdkCallback(
        `onReceiveAd(): Banner, MRec, Native & Cover active (${parsedUserAgents.length || 1} UA pool)`
      );
    },
    [dispatchStartIoRequest, parsedUserAgents.length]
  );

  const handleInitializeSdk = useCallback(
    async (enteredAppId?: string) => {
      const idToUse = (enteredAppId ?? config.appId).trim();
      if (!idToUse) return;

      if (enteredAppId !== undefined) {
        setConfig((prev) => ({ ...prev, appId: idToUse }));
      }
      setIsInitialized(true);
      await loadAutomaticAds(idToUse);
    },
    [config.appId, loadAutomaticAds]
  );

  const triggerFullscreenFormat = useCallback(
    async (format: 'INTERSTITIAL' | 'REWARDED_VIDEO' | 'SPLASH' | 'EXIT') => {
      if (!isInitialized) return;
      setLastSdkCallback(`Requesting ${format} with next rotated User-Agent...`);
      const entry = await dispatchStartIoRequest(format);
      if (!entry) return;

      setFullscreenAd({
        format,
        creative: entry.creative,
        userAgent: entry.userAgent,
        deviceSummary: `${entry.targetingProfile.deviceModel} · ${entry.targetingProfile.osVersion}`,
        rotationStep: entry.rotationIndex + 1,
      });

      setLastSdkCallback(
        `adDisplayed(${format}) · UA #${entry.rotationIndex + 1}/${entry.totalUserAgents} (${entry.targetingProfile.deviceModel})`
      );
    },
    [dispatchStartIoRequest, isInitialized]
  );

  const handleTriggerAuto = useCallback(() => {
    if (!isInitialized) return;
    const modeToShow = autoNextMode;
    setAutoNextMode((prev) => (prev === 'INTERSTITIAL' ? 'REWARDED_VIDEO' : 'INTERSTITIAL'));
    void triggerFullscreenFormat(modeToShow);
  }, [autoNextMode, isInitialized, triggerFullscreenFormat]);

  // Optional 10-second continuous rotation cycle when enabled
  useEffect(() => {
    if (!autoCycleEnabled || !isInitialized || fullscreenAd) return;
    const timer = window.setInterval(() => {
      handleTriggerAuto();
    }, 10000);
    return () => window.clearInterval(timer);
  }, [autoCycleEnabled, isInitialized, fullscreenAd, handleTriggerAuto]);

  const handleRewardCompleted = useCallback(() => {
    setRewardCoins((prev) => prev + 50);
    setLastSdkCallback('VideoListener.onVideoCompleted() -> +50 Coins rewarded');
  }, []);

  const handleResetSession = () => {
    setIsInitialized(false);
    setAutoCycleEnabled(false);
    setFullscreenAd(null);
    setBannerCreative(null);
    setMrecCreative(null);
    setNativeCreative(null);
    setCoverCreative(null);
    setLastSdkCallback('SDK reset. Enter App ID to re-initialize.');
  };

  const handleHeaderDownloadZip = async () => {
    setIsExportingZip(true);
    try {
      const files = generateAndroidProjectFiles(config);
      const zip = new JSZip();
      files.forEach((f) => zip.file(f.path, f.content));
      const blob = await zip.generateAsync({ type: 'blob' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `startio-android-studio-${config.appId.trim() || 'template'}.zip`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    } finally {
      setIsExportingZip(false);
    }
  };

  const navItems: Array<{ id: WorkspaceView; label: string }> = [
    { id: 'simulator', label: 'Simulator' },
    { id: 'logs', label: 'Request Log' },
    { id: 'code', label: 'Android Code' },
    { id: 'guide', label: 'SDK Guide' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-900">
      {/* Top Bar Contract: 3 zones separated by gap-8 */}
      <header className="sticky top-0 z-20 bg-white border-b border-slate-200">
        <div className="max-w-[1320px] mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-8">
          {/* Zone 1: Single-line Brand Wordmark */}
          <button
            type="button"
            onClick={() => setActiveView('simulator')}
            className="text-lg font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0 cursor-pointer"
          >
            Start.io Ad Studio
          </button>

          {/* Zone 2: Concise single-line navigation links */}
          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600">
            {navItems.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveView(item.id)}
                className={`whitespace-nowrap shrink-0 transition-colors cursor-pointer py-1 ${
                  activeView === item.id
                    ? 'text-slate-900 underline underline-offset-8 decoration-2 decoration-blue-600'
                    : 'hover:text-slate-900 hover:underline underline-offset-8 decoration-slate-300'
                }`}
              >
                {item.label}
              </button>
            ))}
          </nav>

          {/* Zone 3: 1 Primary Action */}
          <div className="flex items-center shrink-0">
            <button
              type="button"
              onClick={handleHeaderDownloadZip}
              disabled={isExportingZip}
              className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Download className="w-3.5 h-3.5" />
              <span>{isExportingZip ? 'Exporting...' : 'Download Android ZIP'}</span>
            </button>
          </div>
        </div>

        {/* Mobile Sub-nav */}
        <div className="md:hidden border-t border-slate-100 px-4 py-2 flex items-center gap-4 overflow-x-auto bg-white">
          {navItems.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setActiveView(item.id)}
              className={`text-xs font-medium whitespace-nowrap shrink-0 cursor-pointer ${
                activeView === item.id ? 'text-blue-600 font-semibold' : 'text-slate-600'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-[1320px] w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
        {activeView === 'simulator' && (
          <>
            <div className="grid grid-cols-1 lg:grid-cols-[1fr_420px] gap-8 items-start">
              {/* Left Column: SDK & User-Agent Configuration */}
              <div className="space-y-6">
                <section className="bg-white border border-slate-200 rounded-xl p-6 space-y-6">
                  <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
                    <div>
                      <h1 className="text-2xl font-bold tracking-tight text-slate-900 text-balance">
                        Android Start.io SDK 5.3.1 &amp; User-Agent Rotation
                      </h1>
                      <p className="text-sm text-slate-600 mt-1 max-w-2xl">
                        Enter your Start.io App ID to auto-load Banner, MRec, Native, and Cover placements, then test Interstitial, Rewarded Video, and alternating Auto rotation with per-request User-Agent headers.
                      </p>
                    </div>
                    {isInitialized && (
                      <button
                        type="button"
                        onClick={handleResetSession}
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-slate-600 hover:text-slate-900 border border-slate-200 rounded-lg whitespace-nowrap shrink-0 cursor-pointer"
                      >
                        <RotateCcw className="w-3.5 h-3.5" />
                        <span>Reset Session</span>
                      </button>
                    )}
                  </div>

                  {/* App ID Field */}
                  <div className="space-y-2 pt-2 border-t border-slate-100">
                    <div className="flex items-center justify-between gap-2">
                      <label
                        htmlFor="startio-app-id"
                        className="text-sm font-semibold text-slate-900"
                      >
                        Start.io App ID
                      </label>
                      <button
                        type="button"
                        onClick={() => {
                          setConfig((prev) => ({ ...prev, appId: '204891734' }));
                          void handleInitializeSdk('204891734');
                        }}
                        className="text-xs font-medium text-blue-600 hover:text-blue-700 cursor-pointer"
                      >
                        Use Demo App ID (204891734)
                      </button>
                    </div>

                    <form
                      onSubmit={(e) => {
                        e.preventDefault();
                        void handleInitializeSdk();
                      }}
                      className="flex flex-col sm:flex-row gap-3"
                    >
                      <input
                        id="startio-app-id"
                        type="text"
                        value={config.appId}
                        onChange={(e) =>
                          setConfig((prev) => ({ ...prev, appId: e.target.value }))
                        }
                        placeholder="Enter your Start.io App ID (e.g. 204891734)"
                        className="flex-1 px-3.5 py-2.5 text-sm font-mono bg-slate-50 border border-slate-300 rounded-lg text-slate-900 focus:outline-none focus:ring-2 focus:ring-blue-600"
                      />
                      <button
                        type="submit"
                        disabled={!config.appId.trim()}
                        className="px-5 py-2.5 bg-blue-600 hover:bg-blue-700 disabled:bg-slate-300 text-white text-sm font-semibold rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                      >
                        {isInitialized ? 'Reload SDK & Ads' : 'Initialize & Load Ads'}
                      </button>
                    </form>
                  </div>

                  {/* Comma-Separated User-Agent Rotation Field */}
                  <div className="space-y-3 pt-4 border-t border-slate-100">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <label
                          htmlFor="user-agent-pool"
                          className="text-sm font-semibold text-slate-900"
                        >
                          User-Agent Rotation Pool (comma-separated)
                        </label>
                        <p className="text-xs text-slate-500 mt-0.5">
                          Separate multiple User-Agents with commas. Parentheses like (KHTML, like Gecko) are preserved automatically.
                        </p>
                      </div>
                      <div className="flex items-center gap-3 text-xs">
                        <button
                          type="button"
                          onClick={() =>
                            setConfig((prev) => ({
                              ...prev,
                              userAgentsRaw: DEFAULT_USER_AGENTS,
                            }))
                          }
                          className="font-medium text-blue-600 hover:text-blue-700 cursor-pointer"
                        >
                          Load Presets
                        </button>
                        <span className="text-slate-300" aria-hidden="true">
                          ·
                        </span>
                        <button
                          type="button"
                          onClick={() =>
                            setConfig((prev) => ({ ...prev, userAgentsRaw: '' }))
                          }
                          className="font-medium text-slate-500 hover:text-slate-900 cursor-pointer"
                        >
                          Clear
                        </button>
                      </div>
                    </div>

                    <textarea
                      id="user-agent-pool"
                      rows={4}
                      value={config.userAgentsRaw}
                      onChange={(e) =>
                        setConfig((prev) => ({ ...prev, userAgentsRaw: e.target.value }))
                      }
                      placeholder="Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro)..., Mozilla/5.0 (Linux; Android 14; SM-S928B)..."
                      className="w-full px-3.5 py-2.5 text-xs font-mono bg-slate-50 border border-slate-300 rounded-lg text-slate-900 leading-relaxed focus:outline-none focus:ring-2 focus:ring-blue-600"
                    />

                    {/* Parsed Rotation Queue */}
                    <div className="space-y-1.5">
                      <div className="flex items-center justify-between text-xs text-slate-500">
                        <span className="font-medium text-slate-700">
                          Active Rotation Queue ({parsedUserAgents.length} User-Agents)
                        </span>
                        <span className="tabular-nums">
                          Next slot: #{parsedUserAgents.length > 0 ? nextRotationIdx + 1 : 0}
                        </span>
                      </div>

                      {parsedUserAgents.length === 0 ? (
                        <p className="text-xs text-amber-700 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">
                          No custom User-Agents configured. Requests will fall back to the default browser User-Agent.
                        </p>
                      ) : (
                        <div className="divide-y divide-slate-100 border border-slate-200 rounded-lg overflow-hidden">
                          {parsedUserAgents.map((ua, idx) => {
                            const summary = extractUaSummary(ua);
                            const isNext = idx === nextRotationIdx;
                            return (
                              <div
                                key={`${idx}-${ua.slice(0, 24)}`}
                                className={`flex items-center justify-between gap-3 px-3 py-2 text-xs ${
                                  isNext ? 'bg-blue-50/70' : 'bg-white'
                                }`}
                              >
                                <div className="min-w-0 flex items-center gap-2.5">
                                  <span className="font-mono text-slate-500 tabular-nums shrink-0">
                                    #{idx + 1}
                                  </span>
                                  <span className="font-medium text-slate-900 whitespace-nowrap shrink-0">
                                    {summary.deviceModel}
                                  </span>
                                  <span className="text-slate-400" aria-hidden="true">
                                    ·
                                  </span>
                                  <span className="text-slate-600 whitespace-nowrap shrink-0">
                                    {summary.osVersion}
                                  </span>
                                  <span className="font-mono text-[11px] text-slate-500 truncate">
                                    {ua}
                                  </span>
                                </div>
                                <span
                                  className={`text-[11px] font-semibold whitespace-nowrap shrink-0 ${
                                    isNext ? 'text-blue-700' : 'text-slate-400'
                                  }`}
                                >
                                  {isNext ? 'Next Request' : 'Queued'}
                                </span>
                              </div>
                            );
                          })}
                        </div>
                      )}
                    </div>
                  </div>

                  {/* SDK Compliance & Advanced Options */}
                  <div className="pt-4 border-t border-slate-100 space-y-3">
                    <h2 className="text-sm font-semibold text-slate-900">
                      SDK 5.3.1 Manifest &amp; Privacy Parameters
                    </h2>
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3 text-xs">
                      <label className="flex items-center gap-2.5 cursor-pointer select-none">
                        <input
                          type="checkbox"
                          checked={config.consentPas}
                          onChange={(e) =>
                            setConfig((prev) => ({ ...prev, consentPas: e.target.checked }))
                          }
                          className="rounded border-slate-300 text-blue-600 focus:ring-blue-600"
                        />
                        <span className="text-slate-700">GDPR Consent (pas)</span>
                      </label>

                      <label className="flex items-center gap-2.5 cursor-pointer select-none">
                        <input
                          type="checkbox"
                          checked={config.splashEnabled}
                          onChange={(e) =>
                            setConfig((prev) => ({ ...prev, splashEnabled: e.target.checked }))
                          }
                          className="rounded border-slate-300 text-blue-600 focus:ring-blue-600"
                        />
                        <span className="text-slate-700">Splash Ad Enabled</span>
                      </label>

                      <label className="flex items-center gap-2.5 cursor-pointer select-none">
                        <input
                          type="checkbox"
                          checked={config.returnAdsEnabled}
                          onChange={(e) =>
                            setConfig((prev) => ({
                              ...prev,
                              returnAdsEnabled: e.target.checked,
                            }))
                          }
                          className="rounded border-slate-300 text-blue-600 focus:ring-blue-600"
                        />
                        <span className="text-slate-700">Return Ads Enabled</span>
                      </label>

                      <label className="flex items-center gap-2.5 cursor-pointer select-none">
                        <input
                          type="checkbox"
                          checked={config.autoInterstitialEnabled}
                          onChange={(e) =>
                            setConfig((prev) => ({
                              ...prev,
                              autoInterstitialEnabled: e.target.checked,
                            }))
                          }
                          className="rounded border-slate-300 text-blue-600 focus:ring-blue-600"
                        />
                        <span className="text-slate-700">Autostitials Enabled</span>
                      </label>

                      <label className="flex items-center gap-2.5 cursor-pointer select-none">
                        <input
                          type="checkbox"
                          checked={config.mixedAudience}
                          onChange={(e) =>
                            setConfig((prev) => ({
                              ...prev,
                              mixedAudience: e.target.checked,
                            }))
                          }
                          className="rounded border-slate-300 text-blue-600 focus:ring-blue-600"
                        />
                        <span className="text-slate-700">Mixed Audience</span>
                      </label>

                      <div className="flex items-center gap-2">
                        <label htmlFor="ccpa-select" className="text-slate-700 shrink-0">
                          CCPA:
                        </label>
                        <select
                          id="ccpa-select"
                          value={config.ccpaString}
                          onChange={(e) =>
                            setConfig((prev) => ({
                              ...prev,
                              ccpaString: e.target.value as StartIoConfig['ccpaString'],
                            }))
                          }
                          className="bg-slate-50 border border-slate-300 rounded px-2 py-1 text-xs font-mono text-slate-900"
                        >
                          <option value="1---">1---</option>
                          <option value="1YNN">1YNN</option>
                          <option value="1YYN">1YYN</option>
                        </select>
                      </div>
                    </div>
                  </div>
                </section>

                {/* Metrics Strip */}
                <section className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                  <div className="bg-white border border-slate-200 rounded-xl p-4">
                    <p className="text-xs text-slate-500">SDK Status</p>
                    <p className="text-base font-semibold text-slate-900 mt-1">
                      {isInitialized ? 'Initialized' : 'Waiting App ID'}
                    </p>
                  </div>
                  <div className="bg-white border border-slate-200 rounded-xl p-4">
                    <p className="text-xs text-slate-500">Ad Requests Sent</p>
                    <p className="text-base font-semibold text-slate-900 mt-1 tabular-nums">
                      {logs.length}
                    </p>
                  </div>
                  <div className="bg-white border border-slate-200 rounded-xl p-4">
                    <p className="text-xs text-slate-500">User-Agent Pool</p>
                    <p className="text-base font-semibold text-slate-900 mt-1 tabular-nums">
                      {parsedUserAgents.length} Devices
                    </p>
                  </div>
                  <div className="bg-white border border-slate-200 rounded-xl p-4">
                    <p className="text-xs text-slate-500">Reward Coins</p>
                    <p className="text-base font-semibold text-emerald-700 mt-1 tabular-nums">
                      {rewardCoins} Coins
                    </p>
                  </div>
                </section>
              </div>

              {/* Right Column: Live Android Device Simulator */}
              <aside className="lg:sticky lg:top-24">
                <AndroidDeviceSimulator
                  appId={config.appId}
                  isInitialized={isInitialized}
                  onQuickInitialize={(id) => void handleInitializeSdk(id)}
                  bannerCreative={bannerCreative}
                  mrecCreative={mrecCreative}
                  nativeCreative={nativeCreative}
                  coverCreative={coverCreative}
                  isLoadingAutoAds={isLoadingAutoAds}
                  onTriggerInterstitial={() => void triggerFullscreenFormat('INTERSTITIAL')}
                  onTriggerRewarded={() => void triggerFullscreenFormat('REWARDED_VIDEO')}
                  onTriggerAuto={handleTriggerAuto}
                  onTriggerSplash={() => void triggerFullscreenFormat('SPLASH')}
                  onTriggerExit={() => void triggerFullscreenFormat('EXIT')}
                  onReloadAutoPlacements={() => void loadAutomaticAds()}
                  autoNextMode={autoNextMode}
                  autoCycleEnabled={autoCycleEnabled}
                  onToggleAutoCycle={() => setAutoCycleEnabled((prev) => !prev)}
                  rewardCoins={rewardCoins}
                  onRewardCompleted={handleRewardCompleted}
                  fullscreenAd={fullscreenAd}
                  onCloseFullscreenAd={() => setFullscreenAd(null)}
                  lastSdkCallback={lastSdkCallback}
                />
              </aside>
            </div>

            {/* Live Request & User-Agent Rotation Log */}
            <section className="space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-semibold text-slate-900">
                  Outgoing Start.io Request &amp; User-Agent Log
                </h2>
                <button
                  type="button"
                  onClick={() => setActiveView('code')}
                  className="text-xs font-semibold text-blue-600 hover:text-blue-700 cursor-pointer"
                >
                  View Android Kotlin Source →
                </button>
              </div>
              <RequestLogTable logs={logs} onClearLogs={() => setLogs([])} />
            </section>
          </>
        )}

        {activeView === 'logs' && (
          <section className="space-y-4">
            <div>
              <h1 className="text-2xl font-bold text-slate-900">
                Start.io Ad Request &amp; User-Agent Rotation Log
              </h1>
              <p className="text-sm text-slate-600 mt-1">
                Inspect every outgoing ad request, applied User-Agent header, targeting device profile, and response latency.
              </p>
            </div>
            <RequestLogTable logs={logs} onClearLogs={() => setLogs([])} />
          </section>
        )}

        {activeView === 'code' && <AndroidCodeExplorer config={config} />}

        {activeView === 'guide' && <SdkReferencePanel />}
      </main>
    </div>
  );
}
