import React, { useMemo, useState } from 'react';
import { Check, Copy, Download, FileCode2 } from 'lucide-react';
import JSZip from 'jszip';
import { StartIoConfig } from '../types/startio';
import { generateAndroidProjectFiles } from '../utils/androidProjectGenerator';

interface AndroidCodeExplorerProps {
  config: StartIoConfig;
}

export const AndroidCodeExplorer: React.FC<AndroidCodeExplorerProps> = ({ config }) => {
  const files = useMemo(() => generateAndroidProjectFiles(config), [config]);
  const [selectedPath, setSelectedPath] = useState(files[0].path);
  const [copiedPath, setCopiedPath] = useState<string | null>(null);
  const [isExporting, setIsExporting] = useState(false);

  const activeFile = files.find((f) => f.path === selectedPath) || files[0];

  const handleCopy = async () => {
    await navigator.clipboard.writeText(activeFile.content);
    setCopiedPath(activeFile.path);
    window.setTimeout(() => setCopiedPath(null), 1800);
  };

  const handleDownloadZip = async () => {
    setIsExporting(true);
    try {
      const zip = new JSZip();
      files.forEach((file) => {
        zip.file(file.path, file.content);
      });
      const blob = await zip.generateAsync({ type: 'blob' });
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download = `startio-android-studio-${config.appId.trim() || 'template'}.zip`;
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      URL.revokeObjectURL(url);
    } finally {
      setIsExporting(false);
    }
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl overflow-hidden">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 p-4 border-b border-slate-200">
        <div>
          <h2 className="text-base font-semibold text-slate-900">
            Android Studio Project Source (Start.io SDK 5.3.1)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Synced to App ID <span className="font-mono text-slate-800">{config.appId || 'YOUR_STARTIO_APP_ID'}</span> · APK output dir <span className="font-mono text-slate-800">apk/</span>
          </p>
        </div>

        <button
          type="button"
          onClick={handleDownloadZip}
          disabled={isExporting}
          className="inline-flex items-center gap-2 px-4 py-2 bg-slate-900 hover:bg-slate-800 disabled:opacity-60 text-white text-xs font-semibold rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer"
        >
          <Download className="w-3.5 h-3.5" />
          <span>{isExporting ? 'Packaging ZIP...' : 'Download Android ZIP'}</span>
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-[290px_1fr]">
        {/* File Tree */}
        <aside className="border-b lg:border-b-0 lg:border-r border-slate-200 bg-slate-50/70 p-3 space-y-1">
          {files.map((file) => {
            const filename = file.path.split('/').pop() || file.path;
            const isActive = file.path === activeFile.path;
            return (
              <button
                key={file.path}
                type="button"
                onClick={() => setSelectedPath(file.path)}
                className={`w-full text-left px-3 py-2.5 rounded-lg transition-colors flex items-start gap-2.5 cursor-pointer ${
                  isActive
                    ? 'bg-white text-slate-900 border border-slate-200 shadow-xs'
                    : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100/70'
                }`}
              >
                <FileCode2 className="w-4 h-4 mt-0.5 shrink-0 text-blue-600" />
                <div className="min-w-0">
                  <p className="text-xs font-semibold truncate">{filename}</p>
                  <p className="text-[11px] text-slate-500 truncate font-mono">{file.path}</p>
                </div>
              </button>
            );
          })}
        </aside>

        {/* Code Viewer */}
        <div className="min-w-0 flex flex-col">
          <div className="flex items-center justify-between gap-4 px-4 py-3 border-b border-slate-200 bg-white">
            <div className="min-w-0">
              <p className="text-xs font-mono font-medium text-slate-900 truncate">
                {activeFile.path}
              </p>
              <p className="text-[11px] text-slate-500 truncate">{activeFile.description}</p>
            </div>
            <button
              type="button"
              onClick={handleCopy}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-slate-700 hover:text-slate-900 border border-slate-200 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              {copiedPath === activeFile.path ? (
                <>
                  <Check className="w-3.5 h-3.5 text-emerald-600" />
                  <span>Copied</span>
                </>
              ) : (
                <>
                  <Copy className="w-3.5 h-3.5" />
                  <span>Copy File</span>
                </>
              )}
            </button>
          </div>
          <pre className="p-4 bg-slate-950 text-slate-100 text-xs font-mono leading-relaxed overflow-x-auto max-h-[620px]">
            <code>{activeFile.content}</code>
          </pre>
        </div>
      </div>
    </div>
  );
};
