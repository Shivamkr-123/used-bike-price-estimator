import { useEffect, useState } from 'react';
import { apiRequest, ApiError } from '../api/client';
import type { PricingConfigResponse } from '../api/types';

function signed(val: number): string {
  return `${val > 0 ? '+' : ''}${val}%`;
}

export function MethodologyPage() {
  const [config, setConfig] = useState<PricingConfigResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    apiRequest<PricingConfigResponse>('/pricing/config')
      .then((data) => {
        if (active) setConfig(data);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiError ? err.message : 'Unable to load pricing methodology.');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  if (loading) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
        Loading active pricing configuration…
      </div>
    );
  }

  if (error || !config) {
    return (
      <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
        {error || 'Configuration unavailable.'}
      </div>
    );
  }

  const renderMapRows = (map: Record<string, number>) =>
    Object.entries(map).map(([k, v]) => (
      <div key={k} className="flex justify-between border-b border-slate-100 py-1.5 text-sm last:border-0">
        <span className="text-slate-700">{k}</span>
        <span className="font-medium tabular-nums text-slate-900">{signed(v)}</span>
      </div>
    ));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold text-slate-900">Pricing Methodology</h1>
        <p className="text-sm text-slate-500">
          Live weights served directly by the backend (<code className="font-mono">{config.version}</code>). No pricing math runs in the browser.
        </p>
      </div>

      <section className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
        <strong>Illustrative data notice:</strong> Catalog ex-showroom prices and rule weights are illustrative heuristics for this assignment—not scraped market quotes or trained ML predictions.
      </section>

      <section className="grid gap-4 md:grid-cols-2">
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h2 className="mb-2 text-sm font-semibold text-slate-900">Depreciation Curve</h2>
          <ul className="space-y-1.5 text-sm text-slate-600">
            <li>
              <strong>Months 0–12:</strong> remaining fraction starts at{' '}
              {(config.depreciation.year1StartRemaining * 100).toFixed(0)}% and drops linearly by{' '}
              {(config.depreciation.year1Drop * 100).toFixed(0)}% to 85%.
            </li>
            <li><strong>Year 2:</strong> {(config.depreciation.year2Rate * 100).toFixed(0)}% compounded (pro-rated)</li>
            <li><strong>Year 3:</strong> {(config.depreciation.year3Rate * 100).toFixed(0)}% compounded (pro-rated)</li>
            <li><strong>Years 4–5:</strong> {(config.depreciation.years4To5Rate * 100).toFixed(0)}% per year</li>
            <li><strong>Year 6+:</strong> {(config.depreciation.year6PlusRate * 100).toFixed(0)}% per year</li>
            <li>
              <strong>Floor:</strong> {(config.depreciation.floorFraction * 100).toFixed(0)}% of ex-showroom price
            </li>
          </ul>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h2 className="mb-2 text-sm font-semibold text-slate-900">Caps, Floor & Rounding</h2>
          <ul className="space-y-1.5 text-sm text-slate-600">
            <li>
              <strong>Additive adjustment cap:</strong> [{config.minAdjustmentPercent}%,{' '}
              +{config.maxAdjustmentPercent}%] of depreciated base value
            </li>
            <li>
              <strong>Minimum value floor:</strong> {(config.minValueFloorFraction * 100).toFixed(0)}% of ex-showroom price
            </li>
            <li>
              <strong>Rounding:</strong> nearest ₹{config.roundingIncrement} (HALF_UP)
            </li>
            <li>
              <strong>Buy / Sell / Quick sale:</strong> {config.buyMultiplier}× / {config.sellMultiplier}× /{' '}
              {config.quickSaleMultiplier}× market price
            </li>
          </ul>
        </div>
      </section>

      <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Expected Annual KM</h3>
          {Object.entries(config.annualKmByCategory).map(([k, v]) => (
            <div key={k} className="flex justify-between border-b border-slate-100 py-1.5 text-sm last:border-0">
              <span className="text-slate-700">{k}</span>
              <span className="font-medium tabular-nums">{v.toLocaleString('en-IN')} km/yr</span>
            </div>
          ))}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">KM Ratio Bands</h3>
          {config.kmBands.map((b) => (
            <div key={b.maxRatio} className="flex justify-between border-b border-slate-100 py-1.5 text-sm">
              <span className="text-slate-700">&le; {b.maxRatio}×</span>
              <span className="font-medium tabular-nums">{signed(b.percent)}</span>
            </div>
          ))}
          <div className="flex justify-between pt-1.5 text-sm">
            <span className="text-slate-700">&gt; 2.0×</span>
            <span className="font-medium tabular-nums">{signed(config.kmOverMaxPercent)}</span>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Owners</h3>
          {Object.entries(config.ownersPercent).map(([k, v]) => (
            <div key={k} className="flex justify-between border-b border-slate-100 py-1.5 text-sm last:border-0">
              <span className="text-slate-700">{k === '4' ? '4+' : k} owner(s)</span>
              <span className="font-medium tabular-nums">{signed(v)}</span>
            </div>
          ))}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Engine Condition</h3>
          {renderMapRows(config.enginePercent)}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Exterior Condition</h3>
          {renderMapRows(config.exteriorPercent)}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Tyres & Battery</h3>
          {renderMapRows(config.tyresPercent)}
          <div className="my-1 border-t border-slate-200" />
          {renderMapRows(config.batteryPercent)}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Service & Accident</h3>
          {renderMapRows(config.servicePercent)}
          <div className="my-1 border-t border-slate-200" />
          {renderMapRows(config.accidentPercent)}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Brand Demand</h3>
          {renderMapRows(config.brandPercent)}
          <p className="mt-2 text-xs text-slate-500">All other brands: 0%</p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-semibold text-slate-900">Legal, Usage & City</h3>
          <div className="flex justify-between border-b border-slate-100 py-1.5 text-sm">
            <span>Commercial use</span><span className="font-medium">{signed(config.commercialUsagePercent)}</span>
          </div>
          <div className="flex justify-between border-b border-slate-100 py-1.5 text-sm">
            <span>Modified</span><span className="font-medium">{signed(config.modifiedPercent)}</span>
          </div>
          <div className="flex justify-between border-b border-slate-100 py-1.5 text-sm">
            <span>No RC</span><span className="font-medium">{signed(config.noRcPercent)}</span>
          </div>
          <div className="flex justify-between border-b border-slate-100 py-1.5 text-sm">
            <span>Loan without NOC</span><span className="font-medium">{signed(config.loanWithoutNocPercent)}</span>
          </div>
          <div className="flex justify-between border-b border-slate-100 py-1.5 text-sm">
            <span>Other-state reg</span><span className="font-medium">{signed(config.otherStatePercent)}</span>
          </div>
          <div className="flex justify-between pt-1.5 text-sm">
            <span>Age 15+ years</span><span className="font-medium">{signed(config.age15PlusPercent)}</span>
          </div>
        </div>
      </section>
    </div>
  );
}
