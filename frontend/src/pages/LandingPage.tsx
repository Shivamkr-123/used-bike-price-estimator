import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { ConfidenceBadge } from '../components/ConfidenceBadge';
import { formatInr } from '../lib/format';

const SAMPLE_LINES = [
  { name: 'Ex-showroom price (illustrative)', pct: '—', impact: '₹80,000.00' },
  { name: 'Depreciation (36 months)', pct: '-30.39%', impact: '-₹24,308.00' },
  { name: 'KM driven (40,000 km · 1.48×)', pct: '-5%', impact: '-₹2,784.60' },
  { name: 'Ownership (2nd owner)', pct: '-5%', impact: '-₹2,784.60' },
  { name: 'Engine condition (Good)', pct: '+2%', impact: '+₹1,113.84' },
  { name: 'Insurance (Valid)', pct: '+1%', impact: '+₹556.92' },
  { name: 'Brand demand (Hero)', pct: '+2%', impact: '+₹1,113.84' },
  { name: 'Rounding (nearest ₹500)', pct: '—', impact: '+₹92.60' },
];

export function LandingPage() {
  const { isAuthenticated } = useAuth();

  return (
    <div className="space-y-8">
      {/* Hero */}
      <section className="rounded-2xl border border-slate-200 bg-white px-6 py-8 shadow-sm sm:px-10 sm:py-12">
        <span className="inline-flex items-center rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-700">
          No sign-in required for estimates
        </span>
        <h1 className="mt-4 max-w-2xl text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
          Explainable used motorcycle price estimates, down to the rupee.
        </h1>
        <p className="mt-3 max-w-2xl text-sm leading-relaxed text-slate-600 sm:text-base">
          BikeValue uses a deterministic, rule-based pricing engine built in Java 21 &amp; Spring Boot.
          Inspect depreciation, mileage, ownership, condition, legal factors, caps, floors, and a
          confidence score—with zero black-box guesswork.
        </p>

        <div className="mt-6 flex flex-wrap gap-3">
          <Link
            to="/estimate"
            className="rounded-lg bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-700"
          >
            Estimate a Bike
          </Link>
          <Link
            to="/methodology"
            className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
          >
            View Methodology
          </Link>
          {isAuthenticated ? (
            <Link
              to="/history"
              className="rounded-lg px-4 py-2.5 text-sm font-medium text-emerald-700 hover:bg-emerald-50"
            >
              View Saved History →
            </Link>
          ) : (
            <Link
              to="/login"
              className="rounded-lg px-4 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-100"
            >
              Sign in to save history →
            </Link>
          )}
        </div>
      </section>

      {/* Sample Valuation */}
      <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 bg-slate-50 px-5 py-4">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-emerald-700">
              Sample Valuation (Golden Test #1)
            </p>
            <h2 className="mt-0.5 text-lg font-bold text-slate-900">
              Hero Splendor Plus <span className="font-normal text-slate-500">· 2023 · 40,000 km · 2nd Owner</span>
            </h2>
          </div>
          <ConfidenceBadge level="HIGH" score={92} />
        </div>

        <div className="grid gap-4 p-5 sm:grid-cols-3">
          <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4">
            <p className="text-xs font-medium uppercase tracking-wide text-emerald-700">Market Price</p>
            <p className="mt-1 text-2xl font-extrabold text-emerald-900">{formatInr(53000)}</p>
            <p className="mt-1 text-xs text-emerald-700">Tier-2 city · Personal · Stock</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Negotiation Range</p>
            <p className="mt-1 text-lg font-bold text-slate-900">
              {formatInr(49500)} – {formatInr(55500)}
            </p>
            <p className="mt-1 text-xs text-slate-500">Buy (93%) to Sell (105%)</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Quick Sale</p>
            <p className="mt-1 text-lg font-bold text-slate-900">{formatInr(47500)}</p>
            <p className="mt-1 text-xs text-slate-500">Urgent / dealer quote (90%)</p>
          </div>
        </div>

        <div className="overflow-x-auto border-t border-slate-100">
          <table className="w-full min-w-[440px] text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-2.5">Breakdown Line</th>
                <th className="px-5 py-2.5 text-right">%</th>
                <th className="px-5 py-2.5 text-right">Impact</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {SAMPLE_LINES.map((row) => (
                <tr key={row.name}>
                  <td className="px-5 py-2 text-slate-700">{row.name}</td>
                  <td className="px-5 py-2 text-right tabular-nums text-slate-500">{row.pct}</td>
                  <td className="px-5 py-2 text-right font-medium tabular-nums text-slate-900">
                    {row.impact}
                  </td>
                </tr>
              ))}
              <tr className="bg-emerald-50 font-bold text-emerald-900">
                <td className="px-5 py-2.5">Estimated Market Price</td>
                <td className="px-5 py-2.5 text-right">—</td>
                <td className="px-5 py-2.5 text-right tabular-nums">₹53,000</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p className="border-t border-slate-100 px-5 py-3 text-xs text-slate-500">
          Illustrative example computed by the backend pricing engine. Ex-showroom prices and weights are heuristic assumptions for demonstration.
        </p>
      </section>

      {/* Highlights */}
      <section className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="text-sm font-semibold text-slate-900">Instant Guest Estimates</h3>
          <p className="mt-1.5 text-sm text-slate-600">
            Select Brand, Model, Variant, year, mileage, ownership, and condition right away—no account needed.
          </p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="text-sm font-semibold text-slate-900">Auditable Math</h3>
          <p className="mt-1.5 text-sm text-slate-600">
            All pricing runs server-side in a pure Java engine with `BigDecimal`. Every line reconciles exactly to the rounded price.
          </p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="text-sm font-semibold text-slate-900">Optional Saved History</h3>
          <p className="mt-1.5 text-sm text-slate-600">
            Sign in with JWT auth to save immutable valuation snapshots, review past estimates, and reopen breakdowns anytime.
          </p>
        </div>
      </section>
    </div>
  );
}
