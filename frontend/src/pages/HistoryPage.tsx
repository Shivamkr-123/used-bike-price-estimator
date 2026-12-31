import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest, ApiError } from '../api/client';
import type { ValuationSummary } from '../api/types';
import { ConfidenceBadge } from '../components/ConfidenceBadge';
import { formatDateTime, formatInr } from '../lib/format';

export function HistoryPage() {
  const [items, setItems] = useState<ValuationSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    apiRequest<ValuationSummary[]>('/valuations')
      .then((data) => {
        if (active) setItems(data);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiError ? err.message : 'Failed to load valuation history.');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Valuation History</h1>
          <p className="text-sm text-slate-500">Saved snapshots of your past motorcycle estimates</p>
        </div>
        <Link
          to="/estimate"
          className="rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
        >
          New Estimate
        </Link>
      </div>

      {loading && (
        <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Loading history…
        </div>
      )}

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {error}
        </div>
      )}

      {!loading && !error && items.length === 0 && (
        <div className="rounded-xl border border-slate-200 bg-white p-8 text-center">
          <p className="text-sm font-medium text-slate-700">No valuations yet</p>
          <p className="mt-1 text-xs text-slate-500">
            Run your first estimate to see it saved here with its exact breakdown and pricing version.
          </p>
          <Link
            to="/estimate"
            className="mt-4 inline-block rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
          >
            Start an estimate
          </Link>
        </div>
      )}

      {!loading && !error && items.length > 0 && (
        <div className="grid gap-3">
          {items.map((item) => (
            <Link
              key={item.id}
              to={`/results/${item.id}`}
              className="flex flex-col justify-between gap-3 rounded-xl border border-slate-200 bg-white p-4 transition hover:border-emerald-300 hover:shadow-sm sm:flex-row sm:items-center"
            >
              <div>
                <p className="font-semibold text-slate-900">
                  {item.brand} {item.model}{' '}
                  <span className="font-normal text-slate-500">· {item.variant}</span>
                </p>
                <p className="mt-0.5 text-xs text-slate-500">
                  {formatDateTime(item.createdAt)} · Pricing {item.pricingVersion}
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-3 sm:justify-end">
                <ConfidenceBadge level={item.confidenceLevel} score={item.confidenceScore} />
                <div className="text-right">
                  <p className="text-base font-bold text-slate-900">{formatInr(item.marketPrice)}</p>
                  <p className="text-xs text-slate-500">
                    Range {formatInr(item.buyPrice)} – {formatInr(item.sellPrice)}
                  </p>
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
