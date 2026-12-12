import React from 'react';

export const SdkReferencePanel: React.FC = () => {
  const sections = [
    {
      title: '01. Maven & Manifest Setup (SDK 5.3.1)',
      detail:
        'Include mavenCentral() and implementation("com.startapp:inapp-sdk:5.+"). Declare com.startapp.sdk.APPLICATION_ID and android.permission.AD_ID for Android 12+ (API 31+).',
    },
    {
      title: '02. Automatic Banner, MRec, Cover & Native',
      detail:
        'Banner (320×50), MRec (300×250), Cover (1200×628), and StartAppNativeAd initialize immediately after App ID configuration, applying the next rotated User-Agent per placement request.',
    },
    {
      title: '03. Interstitial, Rewarded Video & Auto Rotation',
      detail:
        'Standard Interstitials call StartAppAd.showAd(this). Rewarded Ads load with AdMode.REWARDED_VIDEO and grant rewards inside VideoListener.onVideoCompleted(). Auto alternates both formats sequentially.',
    },
    {
      title: '04. Privacy & Compliance (GDPR, CCPA, COPPA)',
      detail:
        'Report GDPR consent with StartAppSDK.setUserConsent(this, "pas", timestamp, true/false) and California privacy string via StartAppSDK.getExtras(this) with IABUSPrivacy_String ("1---", "1YNN", "1YYN").',
    },
  ];

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-6 space-y-6">
      <div>
        <h2 className="text-lg font-semibold text-slate-900">
          Start.io Android SDK 5.3.1 Integration Reference
        </h2>
        <p className="text-xs text-slate-500 mt-1">
          Every flag and ad format in the simulator maps directly to the exported Kotlin Android Studio files.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-2 border-t border-slate-100">
        {sections.map((item) => (
          <div key={item.title} className="space-y-1.5">
            <h3 className="text-sm font-semibold text-slate-900">{item.title}</h3>
            <p className="text-xs text-slate-600 leading-relaxed">{item.detail}</p>
          </div>
        ))}
      </div>
    </div>
  );
};
