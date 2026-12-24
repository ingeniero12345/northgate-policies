export type BusinessType = 'OFFICE' | 'RETAIL_SHOP' | 'RESTAURANT' | 'WORKSHOP';
export type QuoteStatus = 'READY' | 'PENDING_REVIEW' | 'REJECTED' | 'ISSUED' | 'EXPIRED';
export type PolicyStatus = 'ACTIVE' | 'CANCELLED' | 'EXPIRED';
export type MovementType = 'ISSUE' | 'ENDORSEMENT' | 'CANCELLATION';

export interface Reference {
  today: string;
  maxStartDate: string;
  minInsuredValue: number;
  maxInsuredValue: number;
  businessTypes: { code: BusinessType; label: string; rate: number; reviewLimit: number }[];
}

export interface NewQuote {
  businessName: string;
  businessType: BusinessType | null;
  insuredValue: number | null;
  startDate: string | null;
}

export interface Quote {
  id: number;
  businessName: string;
  businessType: BusinessType;
  insuredValue: number;
  startDate: string;
  annualPremium: number;
  status: QuoteStatus;
  createdBy: string;
  createdAt: string;
  validUntil: string;
  reviewReason: string | null;
  reviewedBy: string | null;
  reviewedAt: string | null;
  reviewComment: string | null;
  policyNumber: string | null;
}

export interface PolicySummary {
  policyNumber: string;
  businessName: string;
  businessType: BusinessType;
  status: PolicyStatus;
  startDate: string;
  endDate: string;
}

export interface Version {
  number: number;
  effectiveDate: string;
  insuredValue: number;
  annualPremium: number;
}

export interface Movement {
  id: number;
  type: MovementType;
  effectiveDate: string;
  amount: number;
  recordedBy: string;
  recordedAt: string;
  reason: string;
}

export interface Policy extends PolicySummary {
  quoteId: number;
  cancelledFrom: string | null;
  insuredValue: number;
  premiumInForce: number;
  versions: Version[];
  movements: Movement[];
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}
