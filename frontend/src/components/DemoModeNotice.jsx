import React from 'react';
import { Radio } from 'lucide-react';

export default function DemoModeNotice() {
  if (!import.meta.env.DEV) return null;

  return (
    <div className="flex items-center gap-2 rounded-xl border border-amber-500/30 bg-amber-500/10 px-4 py-3 text-sm text-amber-200" role="status">
      <Radio className="h-4 w-4 shrink-0 text-amber-300" />
      <span>Live demo simulation is on. Sample orders advance automatically; your own actions still work.</span>
    </div>
  );
}
