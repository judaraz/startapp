import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Coins,
  ExternalLink,
  Play,
  RefreshCw,
  Repeat,
  ShieldCheck,
  Smartphone,
  Star,
  Volume2,
  X,
} from 'lucide-react';
import { AdCreativePayload, AdFormat } from '../types/startio';

export interface ActiveFullscreenAd {
  format: 'INTERSTITIAL' | 'REWARDED_VIDEO' | 'SPLASH' | 'EXIT';
  creative: AdCreativePayload;
  userAgent: string;
  deviceSummary: string;
  rotationStep: number;
}

interface AndroidDeviceSimulatorProps {
  appId: string;
  isInitialized: boolean;
  onQuickInitialize: (enteredAppId: string) => void;
  bannerCreative: AdCreativePayload | null;
  mrecCreative: AdCreativePayload | null;
  nativeCreative: AdCreativePayload | null;
  coverCreative: AdCreativePayload | null;
  isLoadingAutoAds: boolean;
  onTriggerInterstitial: () => void;
  onTriggerRewarded: () => void;
  onTriggerAuto: () => void;
  onTriggerSplash: () => void;
  onTriggerExit: () => void;
  onReloadAutoPlacements: () => void;
  autoNextMode: 'INTERSTITIAL' | 'REWARDED_VIDEO';
  autoCycleEnabled: boolean;
  onToggleAutoCycle: () => void;
  rewardCoins: number;
  onRewardCompleted: () => void;
  fullscreenAd: ActiveFullscreenAd | null;
  onCloseFullscreenAd: () => void;
  lastSdkCallback: string;
}

function ResilientImage({
  src,
  alt,
  className,
  fallbackLabel,
}: {
  src: string;
  alt: string;
  className: string;
  fallbackLabel: string;
}) {
  const [failed, setFailed] = useState(false);

  if (failed) {
    return (
      <div
        className={`${className} flex flex-col items-center justify-center bg-gradient-to-br from-slate-800 to-slate-900 text-slate-300 p-3 text-center`}
      >
        <Smartphone className="w-6 h-6 mb-1 opacity-70" />
        <span className="text-xs font-medium">{fallbackLabel}</span>
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className={className}
    />
  );
}

export const AndroidDeviceSimulator: React.FC<AndroidDeviceSimulatorProps> = ({
  appId,
  isInitialized,
  onQuickInitialize,
  bannerCreative,
  mrecCreative,
  nativeCreative,
  coverCreative,
  isLoadingAutoAds,
  onTriggerInterstitial,
  onTriggerRewarded,
  onTriggerAuto,
  onTriggerSplash,
  onTriggerExit,
  onReloadAutoPlacements,
  autoNextMode,
  autoCycleEnabled,
  onToggleAutoCycle,
  rewardCoins,
  onRewardCompleted,
  fullscreenAd,
  onCloseFullscreenAd,
  lastSdkCallback,
}) => {
  const [inlineAppId, setInlineAppId] = useState(appId);
  const [rewardSecondsLeft, setRewardSecondsLeft] = useState(5);
  const [rewardGrantedForCurrent, setRewardGrantedForCurrent] = useState(false);

  useEffect(() => {
    setInlineAppId(appId);
  }, [appId]);

  useEffect(() => {
    if (!fullscreenAd || fullscreenAd.format !== 'REWARDED_VIDEO') {
      setRewardSecondsLeft(5);
      setRewardGrantedForCurrent(false);
      return;
    }

    setRewardSecondsLeft(5);
    setRewardGrantedForCurrent(false);

    const interval = window.setInterval(() => {
      setRewardSecondsLeft((prev) => {
        if (prev <= 1) {
          window.clearInterval(interval);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => window.clearInterval(interval);
  }, [fullscreenAd]);

  useEffect(() => {
    if (
      fullscreenAd?.format === 'REWARDED_VIDEO' &&
      rewardSecondsLeft === 0 &&
      !rewardGrantedForCurrent
    ) {
      setRewardGrantedForCurrent(true);
      onRewardCompleted();
    }
  }, [fullscreenAd, rewardSecondsLeft, rewardGrantedForCurrent, onRewardCompleted]);

  const handleInlineSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (inlineAppId.trim()) {
      onQuickInitialize(inlineAppId.trim());
    }
  };

  return (
    <div className="flex flex-col items-center">
      {/* Android Device Bezel */}
      <div className="relative w-full max-w-[392px] rounded-[36px] border-[6px] border-slate-900 bg-slate-900 shadow-xl overflow-hidden">
        {/* Android Status Bar */}
        <div className="flex items-center justify-between px-6 pt-2.5 pb-1.5 bg-slate-950 text-white text-[11px] font-medium tabular-nums">
          <span>09:47</span>
          <div className="w-16 h-3.5 rounded-full bg-slate-900 border border-slate-800" />
          <span>5G · 98%</span>
        </div>

        {/* Android App Screen Viewport */}
        <div className="relative flex flex-col h-[690px] bg-slate-50 text-slate-900 overflow-hidden">
          {/* App Top Bar */}
          <div className="flex items-center justify-between px-4 py-3 bg-white border-b border-slate-200 shrink-0">
            <div>
              <p className="text-sm font-semibold text-slate-900 leading-tight">
                Start.io AdTester
              </p>
              <p className="text-[11px] text-slate-500 font-mono tabular-nums truncate max-w-[175px]">
                {isInitialized ? `App ID ${appId}` : 'SDK Not Initialized'}
              </p>
            </div>
            <div className="flex items-center gap-1.5 text-xs font-semibold text-emerald-700 tabular-nums">
              <Coins className="w-4 h-4 text-amber-500" />
              <span>{rewardCoins} Coins</span>
            </div>
          </div>

          {/* Scrollable App Content */}
          <div className="flex-1 overflow-y-auto p-4 space-y-4">
            {!isInitialized ? (
              <div className="flex flex-col justify-center h-full py-8">
                <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4">
                  <div className="flex items-center gap-2.5 text-slate-900">
                    <Smartphone className="w-5 h-5 text-blue-600 shrink-0" />
                    <h3 className="text-base font-semibold">
                      Initialize Start.io SDK 5.3.1
                    </h3>
                  </div>
                  <p className="text-xs text-slate-600 leading-relaxed">
                    Enter your Start.io Application ID to load Banner, MRec, Native, and Cover ads automatically and reveal Interstitial, Reward, and Auto controls.
                  </p>
                  <form onSubmit={handleInlineSubmit} className="space-y-3">
                    <input
                      type="text"
                      value={inlineAppId}
                      onChange={(e) => setInlineAppId(e.target.value)}
                      placeholder="e.g. 204891734"
                      className="w-full px-3 py-2.5 text-sm font-mono bg-slate-50 border border-slate-300 rounded-lg text-slate-900 focus:outline-none focus:ring-2 focus:ring-blue-600"
                    />
                    <button
                      type="submit"
                      className="w-full py-2.5 px-4 bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold rounded-lg transition-colors whitespace-nowrap"
                    >
                      Initialize &amp; Load Automatic Ads
                    </button>
                  </form>
                </div>
              </div>
            ) : (
              <>
                {/* Action Controls Visible Only After App ID Input */}
                <section aria-label="Ad trigger controls" className="space-y-2.5">
                  <div className="grid grid-cols-3 gap-2">
                    <button
                      type="button"
                      onClick={onTriggerInterstitial}
                      className="py-2.5 px-2 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors whitespace-nowrap text-center cursor-pointer"
                    >
                      Interstitial
                    </button>
                    <button
                      type="button"
                      onClick={onTriggerRewarded}
                      className="py-2.5 px-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors whitespace-nowrap text-center cursor-pointer"
                    >
                      Reward
                    </button>
                    <button
                      type="button"
                      onClick={onTriggerAuto}
                      className="py-2.5 px-2 bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold rounded-lg transition-colors whitespace-nowrap text-center cursor-pointer flex items-center justify-center gap-1"
                    >
                      <Repeat className="w-3.5 h-3.5 shrink-0" />
                      <span>Auto</span>
                    </button>
                  </div>

                  {/* Rotation Hint & Secondary Formats */}
                  <div className="flex items-center justify-between text-[11px] text-slate-600 px-0.5">
                    <span>
                      Auto next:{' '}
                      <strong className="text-slate-900 font-semibold">
                        {autoNextMode === 'INTERSTITIAL' ? 'Interstitial' : 'Rewarded Video'}
                      </strong>
                    </span>
                    <button
                      type="button"
                      onClick={onToggleAutoCycle}
                      className={`text-[11px] font-medium underline underline-offset-2 cursor-pointer ${
                        autoCycleEnabled ? 'text-blue-600' : 'text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      {autoCycleEnabled ? 'Stop 10s Auto Loop' : 'Start 10s Auto Loop'}
                    </button>
                  </div>

                  <div className="flex items-center justify-between gap-2 pt-1 border-t border-slate-200 text-[11px]">
                    <button
                      type="button"
                      onClick={onTriggerSplash}
                      className="text-slate-600 hover:text-slate-900 font-medium cursor-pointer whitespace-nowrap"
                    >
                      Test Splash Ad
                    </button>
                    <span className="text-slate-300" aria-hidden="true">
                      ·
                    </span>
                    <button
                      type="button"
                      onClick={onTriggerExit}
                      className="text-slate-600 hover:text-slate-900 font-medium cursor-pointer whitespace-nowrap"
                    >
                      Test Exit Ad
                    </button>
                    <span className="text-slate-300" aria-hidden="true">
                      ·
                    </span>
                    <button
                      type="button"
                      onClick={onReloadAutoPlacements}
                      className="inline-flex items-center gap-1 text-blue-600 hover:text-blue-700 font-medium cursor-pointer whitespace-nowrap"
                    >
                      <RefreshCw className="w-3 h-3" />
                      <span>Rotate All</span>
                    </button>
                  </div>
                </section>

                {/* SDK Callback Readout */}
                <div className="text-[11px] font-mono text-slate-600 bg-white border border-slate-200 rounded-lg px-3 py-2 truncate">
                  {lastSdkCallback}
                </div>

                {/* Automatic Native Ad */}
                <section aria-label="Native Ad Placement" className="space-y-1">
                  <div className="flex items-center justify-between text-[11px] text-slate-500">
                    <span>StartAppNativeAd · Automatic</span>
                    <span className="tabular-nums">{nativeCreative?.eCpm || '$3.20'} eCPM</span>
                  </div>
                  {isLoadingAutoAds || !nativeCreative ? (
                    <div className="h-[84px] bg-slate-200/70 rounded-xl animate-pulse" />
                  ) : (
                    <div className="bg-white border border-slate-200 rounded-xl p-3 flex items-center gap-3">
                      <ResilientImage
                        src="/src/assets/images/ad_native_icon_1797097668310.jpg"
                        alt="Native ad app icon"
                        fallbackLabel="App Icon"
                        className="w-12 h-12 rounded-lg object-cover shrink-0 border border-slate-200"
                      />
                      <div className="min-w-0 flex-1">
                        <p className="text-xs font-semibold text-slate-900 truncate">
                          {nativeCreative.headline}
                        </p>
                        <div className="flex items-center gap-1.5 text-[11px] text-slate-500 mt-0.5">
                          <span>{nativeCreative.advertiser}</span>
                          <span aria-hidden="true">·</span>
                          <span className="inline-flex items-center gap-0.5 text-amber-600 font-medium">
                            <Star className="w-3 h-3 fill-amber-500 text-amber-500" />
                            4.8
                          </span>
                          <span aria-hidden="true">·</span>
                          <span>Ad</span>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={onTriggerInterstitial}
                        className="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white text-[11px] font-semibold rounded-md shrink-0 whitespace-nowrap cursor-pointer"
                      >
                        {nativeCreative.cta}
                      </button>
                    </div>
                  )}
                </section>

                {/* Automatic MRec 300x250 Ad */}
                <section aria-label="MRec Ad Placement" className="space-y-1">
                  <div className="flex items-center justify-between text-[11px] text-slate-500">
                    <span>Mrec (300×250) · Automatic</span>
                    <span className="tabular-nums">{mrecCreative?.eCpm || '$4.40'} eCPM</span>
                  </div>
                  {isLoadingAutoAds || !mrecCreative ? (
                    <div className="h-[220px] bg-slate-200/70 rounded-xl animate-pulse" />
                  ) : (
                    <div className="bg-white border border-slate-200 rounded-xl overflow-hidden">
                      <div className="relative h-[160px] bg-slate-900">
                        <ResilientImage
                          src="/src/assets/images/ad_mrec_creative_1797097667706.jpg"
                          alt="Start.io MRec 300x250 creative"
                          fallbackLabel="MRec 300×250"
                          className="w-full h-full object-cover"
                        />
                        <span className="absolute top-2 left-2 bg-slate-950/80 text-white text-[10px] font-medium px-1.5 py-0.5 rounded">
                          Ad · Start.io MRec
                        </span>
                      </div>
                      <div className="p-3 flex items-center justify-between gap-2">
                        <div className="min-w-0">
                          <p className="text-xs font-semibold text-slate-900 truncate">
                            {mrecCreative.headline}
                          </p>
                          <p className="text-[11px] text-slate-500 truncate">
                            {mrecCreative.advertiser}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={onTriggerInterstitial}
                          className="px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-[11px] font-semibold rounded-md shrink-0 whitespace-nowrap cursor-pointer"
                        >
                          {mrecCreative.cta}
                        </button>
                      </div>
                    </div>
                  )}
                </section>

                {/* Automatic Cover 1200x628 Ad */}
                <section aria-label="Cover Ad Placement" className="space-y-1 pb-2">
                  <div className="flex items-center justify-between text-[11px] text-slate-500">
                    <span>Cover (1200×628) · Automatic</span>
                    <span className="tabular-nums">{coverCreative?.eCpm || '$5.10'} eCPM</span>
                  </div>
                  {isLoadingAutoAds || !coverCreative ? (
                    <div className="h-[140px] bg-slate-200/70 rounded-xl animate-pulse" />
                  ) : (
                    <div className="bg-white border border-slate-200 rounded-xl overflow-hidden">
                      <div className="relative h-[112px] bg-slate-900">
                        <ResilientImage
                          src="/src/assets/images/ad_cover_banner_1797097669515.jpg"
                          alt="Start.io Cover ad creative"
                          fallbackLabel="Cover 1200×628"
                          className="w-full h-full object-cover"
                        />
                        <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/30 to-transparent" />
                        <div className="absolute bottom-2.5 left-3 right-3 flex items-end justify-between gap-2">
                          <div className="min-w-0">
                            <p className="text-xs font-semibold text-white truncate">
                              {coverCreative.headline}
                            </p>
                            <p className="text-[10px] text-slate-200 truncate">
                              {coverCreative.advertiser} · Sponsored
                            </p>
                          </div>
                          <span className="px-2.5 py-1 bg-white text-slate-900 text-[10px] font-semibold rounded shrink-0">
                            {coverCreative.cta}
                          </span>
                        </div>
                      </div>
                    </div>
                  )}
                </section>
              </>
            )}
          </div>

          {/* Automatic Sticky Bottom Banner Ad (320x50 DP) */}
          {isInitialized && (
            <div className="shrink-0 bg-white border-t border-slate-200 px-3 py-2">
              {isLoadingAutoAds || !bannerCreative ? (
                <div className="h-[44px] bg-slate-200/70 rounded-md animate-pulse" />
              ) : (
                <div className="flex items-center justify-between gap-2.5 bg-slate-950 text-white rounded-lg px-3 py-2">
                  <div className="min-w-0 flex-1">
                    <p className="text-[11px] font-semibold truncate">
                      {bannerCreative.headline}
                    </p>
                    <p className="text-[10px] text-slate-400 truncate">
                      Banner 320×50 · {bannerCreative.advertiser}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={onTriggerInterstitial}
                    className="px-2.5 py-1 bg-blue-600 hover:bg-blue-500 text-white text-[10px] font-semibold rounded shrink-0 whitespace-nowrap cursor-pointer inline-flex items-center gap-1"
                  >
                    <span>{bannerCreative.cta}</span>
                    <ExternalLink className="w-2.5 h-2.5" />
                  </button>
                </div>
              )}
            </div>
          )}

          {/* Android Navigation Pill */}
          <div className="bg-white py-2 flex justify-center border-t border-slate-100 shrink-0">
            <div className="w-28 h-1 rounded-full bg-slate-300" />
          </div>

          {/* Fullscreen Interstitial / Rewarded Video / Splash / Exit Overlay */}
          {fullscreenAd && (
            <div className="absolute inset-0 z-30 bg-slate-950 text-white flex flex-col justify-between">
              <ResilientImage
                src="/src/assets/images/ad_interstitial_poster_1797097670107.jpg"
                alt="Start.io full screen ad creative"
                fallbackLabel={fullscreenAd.format}
                className="absolute inset-0 w-full h-full object-cover opacity-85"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-slate-950 via-slate-950/35 to-slate-950/75" />

              {/* Top Overlay Bar */}
              <div className="relative z-10 flex items-center justify-between px-4 pt-4">
                <div className="text-[11px] text-slate-200 font-medium">
                  {fullscreenAd.format === 'REWARDED_VIDEO'
                    ? rewardSecondsLeft > 0
                      ? `Reward in ${rewardSecondsLeft}s`
                      : 'Reward Earned (+50 Coins)'
                    : `${fullscreenAd.format} · Start.io SDK`}
                </div>

                {fullscreenAd.format === 'REWARDED_VIDEO' && rewardSecondsLeft > 0 ? (
                  <div className="flex items-center gap-1.5 text-[11px] text-slate-200 bg-slate-900/75 px-2.5 py-1 rounded-md tabular-nums">
                    <Volume2 className="w-3.5 h-3.5" />
                    <span>0:0{rewardSecondsLeft}</span>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={onCloseFullscreenAd}
                    aria-label="Close ad"
                    className="w-8 h-8 rounded-full bg-slate-900/85 hover:bg-slate-800 text-white flex items-center justify-center transition-colors cursor-pointer"
                  >
                    <X className="w-4 h-4" />
                  </button>
                )}
              </div>

              {/* Center Video Indicator for Rewarded */}
              {fullscreenAd.format === 'REWARDED_VIDEO' && (
                <div className="relative z-10 flex flex-col items-center justify-center px-6 text-center">
                  {rewardSecondsLeft > 0 ? (
                    <div className="w-14 h-14 rounded-full bg-white/15 backdrop-blur-sm border border-white/30 flex items-center justify-center mb-3">
                      <Play className="w-6 h-6 text-white fill-white ml-0.5" />
                    </div>
                  ) : (
                    <div className="w-14 h-14 rounded-full bg-emerald-600/90 flex items-center justify-center mb-3">
                      <CheckCircle2 className="w-7 h-7 text-white" />
                    </div>
                  )}
                  <p className="text-xs text-slate-200 font-mono">
                    {rewardSecondsLeft > 0
                      ? 'Playing AdMode.REWARDED_VIDEO...'
                      : 'VideoListener.onVideoCompleted()'}
                  </p>
                </div>
              )}

              {/* Bottom Creative Info & Applied UA */}
              <div className="relative z-10 p-5 space-y-3">
                {fullscreenAd.format === 'REWARDED_VIDEO' && (
                  <div className="w-full h-1.5 bg-white/20 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-emerald-500 transition-all duration-1000"
                      style={{ width: `${((5 - rewardSecondsLeft) / 5) * 100}%` }}
                    />
                  </div>
                )}

                <div className="space-y-1">
                  <div className="flex items-center gap-2 text-[11px] text-slate-300">
                    <ShieldCheck className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
                    <span>{fullscreenAd.deviceSummary}</span>
                    <span aria-hidden="true">·</span>
                    <span className="tabular-nums">Req #{fullscreenAd.rotationStep}</span>
                  </div>
                  <h4 className="text-lg font-bold text-white leading-snug">
                    {fullscreenAd.creative.headline}
                  </h4>
                  <p className="text-xs text-slate-300">
                    {fullscreenAd.creative.advertiser} · Estimated {fullscreenAd.creative.eCpm} eCPM
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={onCloseFullscreenAd}
                    className="flex-1 py-2.5 px-4 bg-blue-600 hover:bg-blue-500 text-white text-xs font-semibold rounded-lg transition-colors cursor-pointer"
                  >
                    {fullscreenAd.creative.cta}
                  </button>
                  {fullscreenAd.format === 'REWARDED_VIDEO' && rewardSecondsLeft === 0 && (
                    <button
                      type="button"
                      onClick={onCloseFullscreenAd}
                      className="py-2.5 px-4 bg-white/15 hover:bg-white/25 text-white text-xs font-semibold rounded-lg transition-colors cursor-pointer"
                    >
                      Claim &amp; Close
                    </button>
                  )}
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
