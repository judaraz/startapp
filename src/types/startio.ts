export type AdFormat =
  | 'BANNER'
  | 'MREC'
  | 'NATIVE'
  | 'COVER'
  | 'INTERSTITIAL'
  | 'REWARDED_VIDEO'
  | 'SPLASH'
  | 'EXIT';

export interface StartIoConfig {
  appId: string;
  userAgentsRaw: string;
  consentPas: boolean;
  ccpaString: '1---' | '1YNN' | '1YYN';
  splashEnabled: boolean;
  returnAdsEnabled: boolean;
  autoInterstitialEnabled: boolean;
  mixedAudience: boolean;
  childDirected: boolean;
}

export interface AdCreativePayload {
  headline: string;
  advertiser: string;
  cta: string;
  eCpm: string;
}

export interface TargetingProfile {
  osVersion: string;
  deviceModel: string;
  browserEngine: string;
}

export interface AdRequestLogEntry {
  id: string;
  sequence: number;
  timestamp: string;
  adFormat: AdFormat;
  appId: string;
  userAgent: string;
  rotationIndex: number;
  totalUserAgents: number;
  targetingProfile: TargetingProfile;
  creative: AdCreativePayload;
  latencyMs: number;
  status: 'FILLED' | 'FAILED';
  endpoint: string;
}

export interface GeneratedAndroidFile {
  path: string;
  language: 'kotlin' | 'xml' | 'gradle' | 'proguard' | 'json' | 'text' | 'yaml';
  description: string;
  content: string;
}
