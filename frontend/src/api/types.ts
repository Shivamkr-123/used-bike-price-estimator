export type BikeCategory = 'COMMUTER' | 'STREET' | 'SPORTS' | 'CRUISER';
export type ConditionGrade = 'EXCELLENT' | 'GOOD' | 'AVERAGE' | 'POOR';
export type TyreCondition = 'NEW' | 'GOOD' | 'REPLACE';
export type BatteryCondition = 'GOOD' | 'AVERAGE' | 'REPLACE';
export type ServiceHistory = 'COMPLETE' | 'PARTIAL' | 'NONE';
export type AccidentHistory = 'NONE' | 'MINOR' | 'MAJOR' | 'UNKNOWN';
export type InsuranceStatus = 'VALID' | 'EXPIRED';
export type UsageType = 'PERSONAL' | 'COMMERCIAL';
export type ConfidenceLevel = 'HIGH' | 'MEDIUM' | 'LOW';

export interface LoginResponse {
  token: string;
  tokenType: string;
  expiresInSeconds: number;
  username: string;
}

export interface VariantDto {
  id: number;
  variant: string;
  category: BikeCategory;
  engineCc: number;
  exShowroomPrice: number;
  priceLabel: string;
  launchYear: number;
}

export interface ModelDto {
  model: string;
  variants: VariantDto[];
}

export interface BrandDto {
  brand: string;
  models: ModelDto[];
}

export interface CatalogResponse {
  priceNote: string;
  brands: BrandDto[];
}

export interface CityDto {
  id: number;
  name: string;
  state: string;
  tier: number;
}

export interface BreakdownLine {
  name: string;
  percent: number;
  rupeeImpact: number;
  reason: string;
}

export interface InputsSnapshot {
  registrationYear: number;
  registrationMonth: number | null;
  kmDriven: number;
  owners: number;
  engineCondition: ConditionGrade;
  exteriorCondition: ConditionGrade;
  tyreCondition: TyreCondition;
  batteryCondition: BatteryCondition;
  serviceHistory: ServiceHistory;
  accidentHistory: AccidentHistory;
  insuranceStatus: InsuranceStatus;
  usageType: UsageType;
  modified: boolean;
  rcAvailable: boolean;
  loanWithoutNoc: boolean;
  cityName: string;
  cityState: string;
  cityTier: number;
  registrationState: string;
}

export interface ValuationSummary {
  id: number;
  variantId: number;
  brand: string;
  model: string;
  variant: string;
  pricingVersion: string;
  marketPrice: number;
  buyPrice: number;
  sellPrice: number;
  quickSalePrice: number;
  confidenceScore: number;
  confidenceLevel: ConfidenceLevel;
  createdAt: string;
}

export interface ValuationDetail {
  id: number | null;
  variantId: number;
  brand: string;
  model: string;
  variant: string;
  priceLabel: string;
  pricingVersion: string;
  exShowroomPrice: number;
  depreciatedBasePrice: number;
  marketPrice: number;
  buyPrice: number;
  sellPrice: number;
  quickSalePrice: number;
  negotiationRangeMin: number;
  negotiationRangeMax: number;
  confidenceScore: number;
  confidenceLevel: ConfidenceLevel;
  confidenceReasons: string[];
  breakdown: BreakdownLine[];
  inputs: InputsSnapshot;
  createdAt: string;
}

export interface CreateValuationRequest {
  variantId: number;
  registrationYear: number;
  registrationMonth: number | null;
  kmDriven: number;
  owners: number;
  engineCondition: ConditionGrade;
  exteriorCondition: ConditionGrade;
  tyreCondition: TyreCondition;
  batteryCondition: BatteryCondition;
  serviceHistory: ServiceHistory;
  accidentHistory: AccidentHistory;
  insuranceStatus: InsuranceStatus;
  usageType: UsageType;
  modified: boolean;
  rcAvailable: boolean;
  loanWithoutNoc: boolean;
  cityId: number;
  registrationState: string;
}

export interface PricingConfigResponse {
  version: string;
  depreciation: {
    year1StartRemaining: number;
    year1Drop: number;
    year2Rate: number;
    year3Rate: number;
    years4To5Rate: number;
    year6PlusRate: number;
    floorFraction: number;
  };
  annualKmByCategory: Record<string, number>;
  kmBands: Array<{ maxRatio: number; percent: number }>;
  kmOverMaxPercent: number;
  ownersPercent: Record<string, number>;
  enginePercent: Record<string, number>;
  exteriorPercent: Record<string, number>;
  tyresPercent: Record<string, number>;
  batteryPercent: Record<string, number>;
  servicePercent: Record<string, number>;
  accidentPercent: Record<string, number>;
  insurancePercent: Record<string, number>;
  commercialUsagePercent: number;
  modifiedPercent: number;
  noRcPercent: number;
  loanWithoutNocPercent: number;
  otherStatePercent: number;
  age15PlusPercent: number;
  cityTierPercent: Record<string, number>;
  brandPercent: Record<string, number>;
  minAdjustmentPercent: number;
  maxAdjustmentPercent: number;
  minValueFloorFraction: number;
  roundingIncrement: number;
  buyMultiplier: number;
  sellMultiplier: number;
  quickSaleMultiplier: number;
  confidence: {
    servicePartialPenalty: number;
    serviceNonePenalty: number;
    accidentUnknownPenalty: number;
    noRcPenalty: number;
    threePlusOwnersPenalty: number;
    monthMissingPenalty: number;
    ageOver10YearsPenalty: number;
    kmOutlierPenalty: number;
    kmOutlierMinRatio: number;
    kmOutlierMaxRatio: number;
    modifiedPenalty: number;
    highThreshold: number;
    mediumThreshold: number;
  };
}

export interface ProblemDetailError {
  title?: string;
  status?: number;
  detail?: string;
  fieldErrors?: Record<string, string>;
}
