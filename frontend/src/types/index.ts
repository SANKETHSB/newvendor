// ===== Enums =====
export type UserRole = 'ADMIN' | 'PROCUREMENT_MANAGER' | 'VENDOR' | 'COMPLIANCE_OFFICER';
export type VendorStatus = 'PENDING_APPROVAL' | 'APPROVED' | 'REJECTED' | 'NON_COMPLIANT' | 'SUSPENDED';
export type ComplianceStatus = 'VALID' | 'EXPIRING_SOON' | 'EXPIRED';
export type RFQStatus = 'OPEN' | 'CLOSED' | 'AWARDED' | 'ARCHIVED';
export type QuotationStatus = 'SUBMITTED' | 'UNDER_EVALUATION' | 'ACCEPTED' | 'REJECTED';
export type POStatus = 'GENERATED' | 'APPROVED' | 'SENT' | 'RECEIVED' | 'CLOSED';
export type AuditAction =
  | 'CREATE' | 'UPDATE' | 'DELETE' | 'LOGIN' | 'LOGOUT'
  | 'LOGIN_FAILED' | 'EXPORT' | 'APPROVE' | 'REJECT' | 'AWARD';
export type NotificationType =
  | 'VENDOR_APPROVAL' | 'RFQ_ASSIGNMENT' | 'RFQ_AWARD'
  | 'PO_ISSUANCE' | 'DOCUMENT_EXPIRY' | 'GENERAL';
export type PermissionAction = 'CREATE' | 'READ' | 'UPDATE' | 'DELETE';

// ===== API wrappers =====
export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
export interface ErrorResponse {
  error: string;
  message: string;
  fieldErrors?: Record<string, string>;
  status: number;
  timestamp: string;
}

// ===== Auth =====
export interface LoginRequest { email: string; password: string; }
export interface LoginResponse {
  token: string;
  refreshToken: string;
  role: UserRole;
  userId: number;
  name: string;
  email: string;
  vendorId?: number | null;
}
export interface PasswordResetRequest { email: string; }
export interface PasswordResetConfirm { email: string; otp: string; newPassword: string; }

// ===== User =====
export interface User {
  id: number;
  name: string;
  email: string;
  role: UserRole;
  isActive: boolean;
  isLocked: boolean;
  lastLogin: string | null;
  createdAt: string;
}
export interface UserCreateRequest {
  name: string; email: string; password: string; role: UserRole;
}
export interface UserUpdateRequest {
  name?: string; isActive?: boolean; role?: UserRole;
}

// ===== Vendor =====
export interface Vendor {
  id: number;
  userId?: number;
  userName?: string;
  companyName: string;
  gstNumber: string;
  registrationId: string;
  contactEmail: string;
  contactPhone?: string;
  address?: string;
  status: VendorStatus;
  isCompliant: boolean;
  performanceRating?: number;
  registeredAt: string;
  complianceDocuments?: ComplianceDocument[];
}
export interface VendorSummary { id: number; companyName: string; status: VendorStatus; }
export interface VendorRegistrationRequest {
  companyName: string;
  gstNumber: string;
  registrationId: string;
  contactEmail: string;
  contactPhone?: string;
  address?: string;
  name: string;
  password: string;
}

// ===== Compliance =====
export interface ComplianceDocument {
  id: number;
  vendorId?: number;
  documentName: string;
  fileType: string;
  fileSize: number;
  issueDate: string;
  expiryDate: string;
  version: number;
  complianceStatus: ComplianceStatus;
  uploadedAt: string;
}
export interface ComplianceSummary {
  totalVendors: number;
  compliantVendors: number;
  nonCompliantVendors: number;
  expiringSoonDocs: number;
  expiredDocs: number;
  validDocs: number;
}

// ===== RFQ =====
export interface RFQLineItem {
  id?: number;
  itemName: string;
  itemDescription?: string;
  quantity: number;
  unit?: string;
}
export interface RFQ {
  id: number;
  rfqNumber: string;
  title: string;
  description?: string;
  deadline: string;
  status: RFQStatus;
  revisionNumber: number;
  createdById?: number;
  createdByName: string;
  createdAt: string;
  closedAt?: string | null;
  lineItems: RFQLineItem[];
  invitedVendors: VendorSummary[];
  quotationCount: number;
  awarded?: boolean;
}
export interface RFQCreateRequest {
  title: string;
  description?: string;
  deadline: string;
  lineItems: RFQLineItem[];
  invitedVendorIds: number[];
}
export interface RFQUpdateRequest extends Partial<RFQCreateRequest> {}

export interface RFQRevision {
  id: number;
  rfqId: number;
  revisionNumber: number;
  changeDescription: string;
  changedField: string;
  oldValue: string;
  newValue: string;
  changedByName: string;
  changedAt: string;
}

// ===== Quotation =====
export interface QuotationLineItem {
  id?: number;
  rfqLineItemId: number;
  itemName?: string;
  unitPrice: number;
  quantity: number;
  lineTotal?: number;
}
export interface Quotation {
  id: number;
  rfqId: number;
  rfqNumber: string;
  rfqTitle: string;
  vendorId: number;
  vendorName: string;
  totalPrice: number;
  currency: string;
  taxAmount: number;
  grandTotal: number;
  termsAndConditions?: string;
  deliveryDays: number;
  status: QuotationStatus;
  submittedAt: string;
  lineItems: QuotationLineItem[];
}
export interface QuotationSubmitRequest {
  rfqId: number;
  totalPrice: number;
  currency: string;
  taxAmount: number;
  termsAndConditions?: string;
  deliveryDays?: number;
  lineItems: { rfqLineItemId: number; unitPrice: number; quantity: number }[];
}

// ===== Evaluation =====
export interface QuotationEvaluation {
  id: number;
  quotationId: number;
  vendorId: number;
  vendorName: string;
  totalPrice: number;
  priceScore: number;
  qualityScore: number;
  deliveryScore: number;
  complianceScore: number;
  totalWeightedScore: number;
  comments: string;
  rank: number;
  evaluatedByName: string;
  evaluatedAt: string;
}
export interface QuotationComparison {
  rfqId: number;
  rfqTitle: string;
  evaluations: QuotationEvaluation[];
  lowestBidVendorId: number;
  highestScoringVendorId: number;
  weights?: EvaluationWeight;
}
export interface EvaluationRequest {
  quotationId: number;
  priceScore: number;
  qualityScore: number;
  deliveryScore: number;
  complianceScore: number;
  comments: string;
}
export interface EvaluationWeight {
  id?: number;
  rfqId: number;
  priceWeight: number;
  qualityWeight: number;
  deliveryWeight: number;
  complianceWeight: number;
  configuredByName?: string;
}
export interface EvaluationWeightRequest {
  priceWeight: number;
  qualityWeight: number;
  deliveryWeight: number;
  complianceWeight: number;
}

// ===== Award =====
export interface RFQAward {
  id: number;
  rfqId: number;
  rfqNumber: string;
  rfqTitle: string;
  vendorId: number;
  vendorName: string;
  quotationId: number;
  awardedAmount: number;
  awardReason: string;
  awardedByName: string;
  awardedAt: string;
}
export interface RFQAwardRequest {
  rfqId: number;
  vendorId: number;
  quotationId: number;
  awardReason: string;
}

// ===== PO =====
export interface POLineItem {
  id?: number;
  itemName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}
export interface PurchaseOrder {
  id: number;
  poNumber: string;
  rfqId: number;
  rfqTitle: string;
  vendorId: number;
  vendorName: string;
  totalAmount: number;
  currency: string;
  deliveryDate: string;
  status: POStatus;
  createdByName: string;
  createdAt: string;
  lineItems: POLineItem[];
}
export interface POCreateRequest {
  rfqAwardId: number;
  deliveryDate: string;
}

// ===== Audit =====
export interface AuditLog {
  id: number;
  userId: number;
  userName: string;
  action: AuditAction;
  entityType: string;
  entityId: number | null;
  oldValue?: string;
  newValue?: string;
  ipAddress?: string;
  timestamp: string;
}

// ===== Notification =====
export interface Notification {
  id: number;
  title: string;
  message: string;
  type: NotificationType;
  isRead: boolean;
  createdAt: string;
}

// ===== Analytics =====
export interface VendorAnalytics {
  vendorId: number;
  companyName: string;
  totalRFQsParticipated: number;
  totalRFQsWon: number;
  winRatio: number;
  averageBidAmount: number;
  onTimeFulfillmentRate: number;
  performanceRating?: number;
}
export interface ProcurementDashboard {
  totalVendors: number;
  pendingApprovals: number;
  approvedVendors: number;
  openRFQs: number;
  closedRFQs: number;
  awardedRFQs: number;
  totalPOs: number;
  totalSpend: number;
  averageRFQCycleTimeDays: number;
  unreadNotifications: number;
}

// ===== Roles =====
export interface Permission {
  id: number;
  module: string;
  action: PermissionAction;
}
export interface Role {
  id: number;
  roleName: string;
  isSystemDefault: boolean;
  permissions: Permission[];
}
export interface RoleCreateRequest {
  roleName: string;
  permissionIds: number[];
}
