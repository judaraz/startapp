import React, { useMemo, useState } from 'react';
import { Search, Trash2 } from 'lucide-react';
import { AdFormat, AdRequestLogEntry } from '../types/startio';

interface RequestLogTableProps {
  logs: AdRequestLogEntry[];
  onClearLogs: () => void;
}

export const RequestLogTable: React.FC<RequestLogTableProps> = ({ logs, onClearLogs }) => {
  const [formatFilter, setFormatFilter] = useState<'ALL' | AdFormat>('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const filteredLogs = useMemo(() => {
    return logs.filter((entry) => {
      if (formatFilter !== 'ALL' && entry.adFormat !== formatFilter) {
        return false;
      }
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        return (
          entry.userAgent.toLowerCase().includes(q) ||
          entry.targetingProfile.deviceModel.toLowerCase().includes(q) ||
          entry.adFormat.toLowerCase().includes(q) ||
          entry.appId.toLowerCase().includes(q)
        );
      }
      return true;
    });
  }, [logs, formatFilter, searchQuery]);

  const filterOptions: Array<{ label: string; value: 'ALL' | AdFormat }> = [
    { label: 'All', value: 'ALL' },
    { label: 'Banner', value: 'BANNER' },
    { label: 'MRec', value: 'MREC' },
    { label: 'Native', value: 'NATIVE' },
    { label: 'Cover', value: 'COVER' },
    { label: 'Interstitial', value: 'INTERSTITIAL' },
    { label: 'Rewarded', value: 'REWARDED_VIDEO' },
  ];

  return (
    <div className="bg-white border border-slate-200 rounded-xl overflow-hidden">
      {/* Toolbar */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 p-4 border-b border-slate-200">
        <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-lg overflow-x-auto">
          {filterOptions.map((opt) => (
            <button
              key={opt.value}
              type="button"
              onClick={() => setFormatFilter(opt.value)}
              className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                formatFilter === opt.value
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {opt.label}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-3">
          <div className="relative flex-1 sm:w-64">
            <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Filter device, UA, format..."
              className="w-full pl-8 pr-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg text-slate-900 focus:outline-none focus:ring-2 focus:ring-blue-600"
            />
          </div>
          {logs.length > 0 && (
            <button
              type="button"
              onClick={onClearLogs}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-slate-600 hover:text-red-600 border border-slate-200 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Trash2 className="w-3.5 h-3.5" />
              <span>Clear</span>
            </button>
          )}
        </div>
      </div>

      {/* Table */}
      {filteredLogs.length === 0 ? (
        <div className="p-10 text-center space-y-2">
          <p className="text-sm font-medium text-slate-900">
            {logs.length === 0 ? 'No Start.io ad requests recorded yet' : 'No matching requests'}
          </p>
          <p className="text-xs text-slate-500 max-w-md mx-auto">
            {logs.length === 0
              ? 'Enter your Start.io App ID to initialize the SDK. Every automatic and manual ad request will log the exact rotated User-Agent applied here.'
              : 'Adjust your format filter or search query to view recorded requests.'}
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50/70 text-[11px] font-semibold text-slate-500">
                <th className="py-2.5 px-4 whitespace-nowrap">#</th>
                <th className="py-2.5 px-4 whitespace-nowrap">Format</th>
                <th className="py-2.5 px-4 whitespace-nowrap">UA Slot</th>
                <th className="py-2.5 px-4 whitespace-nowrap">Target Device</th>
                <th className="py-2.5 px-4">Applied User-Agent Header</th>
                <th className="py-2.5 px-4 text-right whitespace-nowrap">Latency</th>
                <th className="py-2.5 px-4 text-right whitespace-nowrap">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 text-xs">
              {filteredLogs.map((row) => (
                <tr key={row.id} className="hover:bg-slate-50 transition-colors">
                  <td className="py-2.5 px-4 font-mono text-slate-500 tabular-nums whitespace-nowrap">
                    {String(row.sequence).padStart(2, '0')}
                  </td>
                  <td className="py-2.5 px-4 font-semibold text-slate-900 whitespace-nowrap">
                    {row.adFormat}
                  </td>
                  <td className="py-2.5 px-4 font-mono text-slate-600 tabular-nums whitespace-nowrap">
                    {row.rotationIndex + 1}/{row.totalUserAgents}
                  </td>
                  <td className="py-2.5 px-4 text-slate-700 whitespace-nowrap">
                    {row.targetingProfile.deviceModel} · {row.targetingProfile.osVersion}
                  </td>
                  <td className="py-2.5 px-4 font-mono text-[11px] text-slate-600 max-w-md truncate">
                    {row.userAgent}
                  </td>
                  <td className="py-2.5 px-4 text-right font-mono text-slate-600 tabular-nums whitespace-nowrap">
                    {row.latencyMs}ms
                  </td>
                  <td className="py-2.5 px-4 text-right font-medium text-emerald-700 whitespace-nowrap">
                    {row.status}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};
