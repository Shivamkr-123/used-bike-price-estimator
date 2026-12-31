import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { apiRequest, ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import type { ValuationDetail } from '../api/types';
import { ConfidenceBadge } from '../components/ConfidenceBadge';
import { formatDateTime, formatInr, formatInrExact, MONTH_NAMES } from '../lib/format';

export function ResultPage() {
  const { id } = useParams<{ id: string }>();
  const location = useLocation();
  const { isAuthenticated } = useAuth();
  const isPreview = !id;
  const initial = (location.state as { result?: ValuationDetail } | null)?.result ?? null;

  const [result, setResult] = useState<ValuationDetail | null>(
    initial && (isPreview || String(initial.id) === id) ? initial : null
  );
  const [loading, setLoading] = useState(!isPreview && !result);
  const [error, setError] = useState<string | null>(
    isPreview && !initial ? 'No preview estimate found. Please run a new estimate.' : null
  );

  useEffect(() => {
    if (isPreview || !id) return;
    if (result && String(result.id) === id) return;

    let active = true;
    setLoading(true);
    apiRequest<ValuationDetail>(`/valuations/${id}`)
      .then((data) => {
        if (active) setResult(data);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiError ? err.message : 'Unable to load valuation result.');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id, result]);

  if (loading) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
        Loading valuation breakdown…
      </div>
    );
  }

  if (error || !result) {
    return (
      <div className="space-y-3 rounded-xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-700">
        <p>{error || 'Valuation not found.'}</p>
        <Link to="/estimate" className="inline-block font-semibold underline">
          Start a new estimate
        </Link>
      </div>
    );
  }

  const regLabel = result.inputs.registrationMonth
    ? `${MONTH_NAMES[result.inputs.registrationMonth - 1]} ${result.inputs.registrationYear}`
    : `${result.inputs.registrationYear} (month defaulted to June)`;

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-slate-900 sm:text-2xl">
            {result.brand} {result.model}{' '}
            <span className="font-normal text-slate-500">· {result.variant}</span>
          </h1>
          <p className="mt-1 text-xs text-slate-500">
            Registered {regLabel} · {result.inputs.kmDriven.toLocaleString('en-IN')} km ·{' '}
            {result.inputs.cityName} (Tier {result.inputs.cityTier}) · Pricing {result.pricingVersion} ·{' '}
            {formatDateTime(result.createdAt)}
          </p>
        </div>
        <div className="flex gap-2">
          <Link
            to="/estimate"
            className="rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
          >
            New Estimate
          </Link>
          {isAuthenticated ? (
            <Link
              to="/history"
              className="rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              History
            </Link>
          ) : (
            <Link
              to="/login"
              className="rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Sign in to Save
            </Link>
          )}
        </div>
      </div>

      {isPreview && (
        <div className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
          <strong>Guest estimate preview:</strong> This valuation was calculated live by the backend and not saved to history.{' '}
          <Link to="/login" className="font-semibold underline">
            Sign in
          </Link>{' '}
          to save future estimates.
        </div>
      )}

      {/* Summary Price Cards */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4">
          <p className="text-xs font-medium uppercase tracking-wide text-emerald-700">
            Market Price
          </p>
          <p className="mt-1 text-2xl font-extrabold text-emerald-900">
            {formatInr(result.marketPrice)}
          </p>
          <p className="mt-1 text-xs text-emerald-700">
            Ex-showroom {formatInr(result.exShowroomPrice)}{' '}
            <span className="uppercase">({result.priceLabel})</span>
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Negotiation Range
          </p>
          <p className="mt-1 text-lg font-bold text-slate-900">
            {formatInr(result.negotiationRangeMin)} – {formatInr(result.negotiationRangeMax)}
          </p>
          <p className="mt-1 text-xs text-slate-500">Buy to sell target</p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Quick Sale
          </p>
          <p className="mt-1 text-lg font-bold text-slate-900">
            {formatInr(result.quickSalePrice)}
          </p>
          <p className="mt-1 text-xs text-slate-500">Instant dealer / urgent sale</p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Confidence
          </p>
          <div className="mt-1.5">
            <ConfidenceBadge level={result.confidenceLevel} score={result.confidenceScore} />
          </div>
          <p className="mt-1.5 text-xs text-slate-500">
            {result.confidenceReasons.length === 0
              ? 'No uncertainty flags'
              : `${result.confidenceReasons.length} penalty factor(s)`}
          </p>
        </div>
      </div>

      {/* Confidence Reasons */}
      {result.confidenceReasons.length > 0 && (
        <section className="rounded-xl border border-slate-200 bg-white p-4 sm:p-5">
          <h2 className="text-sm font-semibold text-slate-900">Confidence Score Breakdown</h2>
          <ul className="mt-2 list-disc space-y-1 pl-5 text-sm text-slate-600">
            {result.confidenceReasons.map((reason) => (
              <li key={reason}>{reason}</li>
            ))}
          </ul>
        </section>
      )}

      {/* Full Rupee-by-Rupee Breakdown */}
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="border-b border-slate-200 px-4 py-3 sm:px-5">
          <h2 className="text-sm font-semibold text-slate-900">Price Breakdown</h2>
          <p className="text-xs text-slate-500">
            Starts from illustrative ex-showroom price, applies depreciation to{' '}
            {formatInrExact(result.depreciatedBasePrice)}, then additive adjustments, cap, floor, and rounding.
          </p>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[520px] text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-2.5">Factor</th>
                <th className="px-4 py-2.5">Reason</th>
                <th className="px-4 py-2.5 text-right">%</th>
                <th className="px-4 py-2.5 text-right">Impact</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              <tr className="bg-slate-50/60 font-medium">
                <td className="px-4 py-2.5">Ex-showroom price</td>
                <td className="px-4 py-2.5 text-slate-500">
                  Reference new price ({result.priceLabel})
                </td>
                <td className="px-4 py-2.5 text-right">—</td>
                <td className="px-4 py-2.5 text-right">{formatInrExact(result.exShowroomPrice)}</td>
              </tr>
              {result.breakdown.map((line) => (
                <tr key={line.name}>
                  <td className="px-4 py-2.5 font-medium text-slate-800">{line.name}</td>
                  <td className="px-4 py-2.5 text-slate-600">{line.reason}</td>
                  <td className="px-4 py-2.5 text-right tabular-nums text-slate-700">
                    {line.percent === 0 ? '0%' : `${line.percent > 0 ? '+' : ''}${line.percent}%`}
                  </td>
                  <td
                    className={`px-4 py-2.5 text-right font-medium tabular-nums ${
                      line.rupeeImpact > 0
                        ? 'text-emerald-700'
                        : line.rupeeImpact < 0
                          ? 'text-rose-700'
                          : 'text-slate-500'
                    }`}
                  >
                    {line.rupeeImpact > 0 ? '+' : ''}
                    {formatInrExact(line.rupeeImpact)}
                  </td>
                </tr>
              ))}
              <tr className="bg-emerald-50 font-bold text-emerald-900">
                <td className="px-4 py-3">Estimated Market Price</td>
                <td className="px-4 py-3 font-normal text-emerald-800">
                  Exact sum of ex-showroom price plus every breakdown line
                </td>
                <td className="px-4 py-3 text-right">—</td>
                <td className="px-4 py-3 text-right tabular-nums">
                  {formatInr(result.marketPrice)}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
