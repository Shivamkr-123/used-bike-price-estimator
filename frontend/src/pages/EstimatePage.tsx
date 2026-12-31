import { useEffect, useMemo, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate } from 'react-router-dom';
import { apiRequest, ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import type {
  CatalogResponse,
  CityDto,
  CreateValuationRequest,
  ValuationDetail,
} from '../api/types';
import { formatInr, INDIAN_STATES, MONTH_NAMES } from '../lib/format';
import { estimateSchema, type EstimateFormValues } from '../lib/validation';

const STEPS = ['Bike & Registration', 'Usage & Condition', 'Legal & Extras'] as const;

const STEP_FIELDS: Record<number, (keyof EstimateFormValues)[]> = {
  0: ['brand', 'model', 'variantId', 'registrationYear', 'registrationMonth', 'cityId', 'registrationState'],
  1: [
    'kmDriven', 'owners', 'engineCondition', 'exteriorCondition',
    'tyreCondition', 'batteryCondition', 'serviceHistory', 'accidentHistory',
  ],
  2: ['insuranceStatus', 'usageType', 'modified', 'rcAvailable', 'loanWithoutNoc'],
};

export function EstimatePage() {
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();
  const [step, setStep] = useState(0);
  const [catalog, setCatalog] = useState<CatalogResponse | null>(null);
  const [cities, setCities] = useState<CityDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const currentYear = new Date().getFullYear();

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    setError,
    trigger,
    formState: { errors, isSubmitting },
  } = useForm<EstimateFormValues>({
    resolver: zodResolver(estimateSchema),
    defaultValues: {
      brand: '',
      model: '',
      variantId: 0,
      registrationYear: currentYear - 3,
      registrationMonth: 6,
      cityId: 0,
      registrationState: '',
      kmDriven: 25000,
      owners: 1,
      engineCondition: 'GOOD',
      exteriorCondition: 'GOOD',
      tyreCondition: 'GOOD',
      batteryCondition: 'GOOD',
      serviceHistory: 'COMPLETE',
      accidentHistory: 'NONE',
      insuranceStatus: 'VALID',
      usageType: 'PERSONAL',
      modified: false,
      rcAvailable: true,
      loanWithoutNoc: false,
    },
  });

  useEffect(() => {
    let active = true;
    Promise.all([
      apiRequest<CatalogResponse>('/catalog'),
      apiRequest<CityDto[]>('/cities'),
    ])
      .then(([cat, cityList]) => {
        if (!active) return;
        setCatalog(cat);
        setCities(cityList);
      })
      .catch((err) => {
        if (!active) return;
        setLoadError(err instanceof ApiError ? err.message : 'Failed to load catalog and cities.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const selectedBrand = watch('brand');
  const selectedModel = watch('model');
  const selectedVariantId = Number(watch('variantId'));
  const selectedCityId = Number(watch('cityId'));

  const brandObj = useMemo(
    () => catalog?.brands.find((b) => b.brand === selectedBrand),
    [catalog, selectedBrand]
  );

  const models = brandObj?.models ?? [];

  const modelObj = useMemo(
    () => models.find((m) => m.model === selectedModel),
    [models, selectedModel]
  );

  const variants = modelObj?.variants ?? [];

  const selectedVariant = useMemo(
    () => variants.find((v) => v.id === selectedVariantId),
    [variants, selectedVariantId]
  );

  // Default registration state to selected city's state
  useEffect(() => {
    const city = cities.find((c) => c.id === selectedCityId);
    if (city) {
      setValue('registrationState', city.state, { shouldValidate: true });
    }
  }, [selectedCityId, cities, setValue]);

  async function nextStep() {
    const valid = await trigger(STEP_FIELDS[step]);
    if (!valid) return;

    if (step === 0 && selectedVariant) {
      const regYear = Number(watch('registrationYear'));
      if (regYear < selectedVariant.launchYear) {
        setError('registrationYear', {
          message: `${selectedBrand} ${selectedModel} (${selectedVariant.variant}) was launched in ${selectedVariant.launchYear}; registration year cannot be earlier`,
        });
        return;
      }
    }

    setStep((s) => Math.min(STEPS.length - 1, s + 1));
  }

  function prevStep() {
    setStep((s) => Math.max(0, s - 1));
  }

  async function onSubmit(values: EstimateFormValues) {
    setSubmitError(null);
    if (selectedVariant && values.registrationYear < selectedVariant.launchYear) {
      setStep(0);
      setError('registrationYear', {
        message: `${selectedBrand} ${selectedModel} (${selectedVariant.variant}) was launched in ${selectedVariant.launchYear}; registration year cannot be earlier`,
      });
      return;
    }

    const payload: CreateValuationRequest = {
      variantId: values.variantId,
      registrationYear: values.registrationYear,
      registrationMonth:
        values.registrationMonth === '' || values.registrationMonth === undefined
          ? null
          : Number(values.registrationMonth),
      kmDriven: values.kmDriven,
      owners: values.owners,
      engineCondition: values.engineCondition,
      exteriorCondition: values.exteriorCondition,
      tyreCondition: values.tyreCondition,
      batteryCondition: values.batteryCondition,
      serviceHistory: values.serviceHistory,
      accidentHistory: values.accidentHistory,
      insuranceStatus: values.insuranceStatus,
      usageType: values.usageType,
      modified: values.modified,
      rcAvailable: values.rcAvailable,
      loanWithoutNoc: values.loanWithoutNoc,
      cityId: values.cityId,
      registrationState: values.registrationState,
    };

    try {
      const endpoint = isAuthenticated ? '/valuations' : '/valuations/estimate';
      const result = await apiRequest<ValuationDetail>(endpoint, {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      const target = isAuthenticated && result.id ? `/results/${result.id}` : '/results/preview';
      navigate(target, { state: { result } });
    } catch (err) {
      if (err instanceof ApiError) {
        setSubmitError(err.message);
        if (err.fieldErrors) {
          Object.entries(err.fieldErrors).forEach(([field, message]) => {
            setError(field as keyof EstimateFormValues, { message });
          });
        }
      } else {
        setSubmitError('Could not calculate estimate. Please try again.');
      }
    }
  }

  if (loading) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
        Loading motorcycle catalog and cities…
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
        {loadError}
      </div>
    );
  }

  const inputClass =
    'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200';
  const labelClass = 'mb-1 block text-sm font-medium text-slate-700';
  const errClass = 'mt-1 text-xs text-rose-600';

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div>
        <h1 className="text-xl font-bold text-slate-900">Estimate Your Bike&apos;s Value</h1>
        <p className="text-sm text-slate-500">
          Petrol motorcycles only. Ex-showroom prices are labelled illustrative.
          {!isAuthenticated && (
            <>
              {' '}Estimating as guest —{' '}
              <a href="/login" className="font-medium text-emerald-700 underline">
                sign in
              </a>{' '}
              to save estimates to history.
            </>
          )}
        </p>
      </div>

      {/* Step Indicator */}
      <ol className="grid grid-cols-3 gap-2">
        {STEPS.map((label, idx) => (
          <li
            key={label}
            className={`rounded-lg border px-2 py-2 text-center text-xs font-medium transition sm:text-sm ${
              idx === step
                ? 'border-emerald-600 bg-emerald-50 text-emerald-800'
                : idx < step
                  ? 'border-emerald-200 bg-white text-emerald-700'
                  : 'border-slate-200 bg-white text-slate-400'
            }`}
          >
            <span className="font-bold">{idx + 1}.</span> {label}
          </li>
        ))}
      </ol>

      {submitError && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
          {submitError}
        </div>
      )}

      <form
        onSubmit={handleSubmit(onSubmit)}
        className="space-y-5 rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6"
      >
        {step === 0 && (
          <div className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="brand" className={labelClass}>Brand</label>
                <select
                  id="brand"
                  className={inputClass}
                  {...register('brand', {
                    onChange: () => {
                      setValue('model', '');
                      setValue('variantId', 0);
                    },
                  })}
                >
                  <option value="">Select brand</option>
                  {catalog?.brands.map((b) => (
                    <option key={b.brand} value={b.brand}>{b.brand}</option>
                  ))}
                </select>
                {errors.brand && <p className={errClass}>{errors.brand.message}</p>}
              </div>

              <div>
                <label htmlFor="model" className={labelClass}>Model</label>
                <select
                  id="model"
                  className={inputClass}
                  disabled={!selectedBrand}
                  {...register('model', {
                    onChange: () => {
                      setValue('variantId', 0);
                    },
                  })}
                >
                  <option value="">Select model</option>
                  {models.map((m) => (
                    <option key={m.model} value={m.model}>{m.model}</option>
                  ))}
                </select>
                {errors.model && <p className={errClass}>{errors.model.message}</p>}
              </div>
            </div>

            <div>
              <label htmlFor="variantId" className={labelClass}>Variant</label>
              <select
                id="variantId"
                className={inputClass}
                disabled={!selectedModel}
                {...register('variantId')}
              >
                <option value={0}>Select variant</option>
                {variants.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.variant} ({v.engineCc}cc · {v.category})
                  </option>
                ))}
              </select>
              {errors.variantId && <p className={errClass}>{errors.variantId.message}</p>}
              {selectedVariant && (
                <p className="mt-1.5 text-xs text-slate-600">
                  Ex-showroom reference:{' '}
                  <span className="font-semibold">{formatInr(selectedVariant.exShowroomPrice)}</span>{' '}
                  <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[11px] uppercase tracking-wide text-slate-500">
                    {selectedVariant.priceLabel}
                  </span>
                  {' · '}Launched {selectedVariant.launchYear}
                </p>
              )}
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="registrationYear" className={labelClass}>Registration Year</label>
                <input
                  id="registrationYear"
                  type="number"
                  min={selectedVariant?.launchYear ?? 1990}
                  max={currentYear}
                  className={inputClass}
                  {...register('registrationYear')}
                />
                {errors.registrationYear && (
                  <p className={errClass}>{errors.registrationYear.message}</p>
                )}
              </div>

              <div>
                <label htmlFor="registrationMonth" className={labelClass}>
                  Registration Month <span className="font-normal text-slate-400">(optional)</span>
                </label>
                <select id="registrationMonth" className={inputClass} {...register('registrationMonth')}>
                  <option value="">Unknown (defaults to June, -5 confidence)</option>
                  {MONTH_NAMES.map((name, i) => (
                    <option key={name} value={i + 1}>{name}</option>
                  ))}
                </select>
                {errors.registrationMonth && (
                  <p className={errClass}>{errors.registrationMonth.message}</p>
                )}
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="cityId" className={labelClass}>City (for valuation)</label>
                <select id="cityId" className={inputClass} {...register('cityId')}>
                  <option value={0}>Select city</option>
                  {cities.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}, {c.state} (Tier {c.tier})
                    </option>
                  ))}
                </select>
                {errors.cityId && <p className={errClass}>{errors.cityId.message}</p>}
              </div>

              <div>
                <label htmlFor="registrationState" className={labelClass}>Registration State</label>
                <select
                  id="registrationState"
                  className={inputClass}
                  {...register('registrationState')}
                >
                  <option value="">Select state</option>
                  {INDIAN_STATES.map((st) => (
                    <option key={st} value={st}>{st}</option>
                  ))}
                </select>
                {errors.registrationState && (
                  <p className={errClass}>{errors.registrationState.message}</p>
                )}
              </div>
            </div>
          </div>
        )}

        {step === 1 && (
          <div className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="kmDriven" className={labelClass}>Kilometers Driven</label>
                <input
                  id="kmDriven"
                  type="number"
                  min={0}
                  max={500000}
                  className={inputClass}
                  {...register('kmDriven')}
                />
                {errors.kmDriven && <p className={errClass}>{errors.kmDriven.message}</p>}
              </div>

              <div>
                <label htmlFor="owners" className={labelClass}>Number of Owners</label>
                <select id="owners" className={inputClass} {...register('owners')}>
                  <option value={1}>1st Owner</option>
                  <option value={2}>2nd Owner</option>
                  <option value={3}>3rd Owner</option>
                  <option value={4}>4+ Owners</option>
                </select>
                {errors.owners && <p className={errClass}>{errors.owners.message}</p>}
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="engineCondition" className={labelClass}>Engine Condition</label>
                <select id="engineCondition" className={inputClass} {...register('engineCondition')}>
                  <option value="EXCELLENT">Excellent</option>
                  <option value="GOOD">Good</option>
                  <option value="AVERAGE">Average</option>
                  <option value="POOR">Poor</option>
                </select>
              </div>

              <div>
                <label htmlFor="exteriorCondition" className={labelClass}>Exterior Condition</label>
                <select id="exteriorCondition" className={inputClass} {...register('exteriorCondition')}>
                  <option value="EXCELLENT">Excellent</option>
                  <option value="GOOD">Good</option>
                  <option value="AVERAGE">Average</option>
                  <option value="POOR">Poor</option>
                </select>
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="tyreCondition" className={labelClass}>Tyres</label>
                <select id="tyreCondition" className={inputClass} {...register('tyreCondition')}>
                  <option value="NEW">New</option>
                  <option value="GOOD">Good</option>
                  <option value="REPLACE">Needs Replacement</option>
                </select>
              </div>

              <div>
                <label htmlFor="batteryCondition" className={labelClass}>Battery</label>
                <select id="batteryCondition" className={inputClass} {...register('batteryCondition')}>
                  <option value="GOOD">Good</option>
                  <option value="AVERAGE">Average</option>
                  <option value="REPLACE">Needs Replacement</option>
                </select>
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="serviceHistory" className={labelClass}>Service History</label>
                <select id="serviceHistory" className={inputClass} {...register('serviceHistory')}>
                  <option value="COMPLETE">Complete</option>
                  <option value="PARTIAL">Partial</option>
                  <option value="NONE">None</option>
                </select>
              </div>

              <div>
                <label htmlFor="accidentHistory" className={labelClass}>Accident History</label>
                <select id="accidentHistory" className={inputClass} {...register('accidentHistory')}>
                  <option value="NONE">None</option>
                  <option value="MINOR">Minor</option>
                  <option value="MAJOR">Major</option>
                  <option value="UNKNOWN">Unknown</option>
                </select>
              </div>
            </div>
          </div>
        )}

        {step === 2 && (
          <div className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="insuranceStatus" className={labelClass}>Insurance Status</label>
                <select id="insuranceStatus" className={inputClass} {...register('insuranceStatus')}>
                  <option value="VALID">Valid</option>
                  <option value="EXPIRED">Expired</option>
                </select>
              </div>

              <div>
                <label htmlFor="usageType" className={labelClass}>Usage Type</label>
                <select id="usageType" className={inputClass} {...register('usageType')}>
                  <option value="PERSONAL">Personal</option>
                  <option value="COMMERCIAL">Commercial</option>
                </select>
              </div>
            </div>

            <div className="space-y-3 rounded-lg border border-slate-200 bg-slate-50 p-4">
              <label className="flex cursor-pointer items-start gap-3">
                <input
                  type="checkbox"
                  className="mt-1 h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                  {...register('rcAvailable')}
                />
                <span className="text-sm">
                  <span className="font-medium text-slate-900">Original RC available</span>
                  <span className="block text-xs text-slate-500">
                    Missing RC applies a price penalty and lowers confidence.
                  </span>
                </span>
              </label>

              <label className="flex cursor-pointer items-start gap-3">
                <input
                  type="checkbox"
                  className="mt-1 h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                  {...register('loanWithoutNoc')}
                />
                <span className="text-sm">
                  <span className="font-medium text-slate-900">Active loan without NOC</span>
                  <span className="block text-xs text-slate-500">
                    Hypothecation clearance is still pending.
                  </span>
                </span>
              </label>

              <label className="flex cursor-pointer items-start gap-3">
                <input
                  type="checkbox"
                  className="mt-1 h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                  {...register('modified')}
                />
                <span className="text-sm">
                  <span className="font-medium text-slate-900">Aftermarket modifications</span>
                  <span className="block text-xs text-slate-500">
                    Non-stock exhaust, lighting, engine, or structural changes.
                  </span>
                </span>
              </label>
            </div>
          </div>
        )}

        <div className="flex items-center justify-between border-t border-slate-100 pt-4">
          <button
            type="button"
            onClick={prevStep}
            disabled={step === 0}
            className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40"
          >
            Back
          </button>

          {step < STEPS.length - 1 ? (
            <button
              type="button"
              onClick={nextStep}
              className="rounded-lg bg-slate-900 px-5 py-2 text-sm font-semibold text-white hover:bg-slate-800"
            >
              Next
            </button>
          ) : (
            <button
              type="submit"
              disabled={isSubmitting}
              className="rounded-lg bg-emerald-600 px-5 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
            >
              {isSubmitting ? 'Calculating…' : 'Get Estimate'}
            </button>
          )}
        </div>
      </form>
    </div>
  );
}
