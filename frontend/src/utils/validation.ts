/**
 * Single source of truth for every client-side validation rule and message.
 *
 * Keep this file aligned with backend/src/main/java/com/infosys/vms/validation/ValidationMessages.java
 * so client feedback is instant AND the server enforces the same rules.
 *
 * Usage:
 *   import { V, validateField, validateForm, isEmail } from '../utils/validation';
 *
 *   const errors = validateForm(form, {
 *     email:    [V.required, V.email],
 *     password: [V.required, V.password],
 *     gstNumber:[V.required, V.gst],
 *   });
 *
 * Where each rule is a function: (value) => string | null   (null means valid).
 */

// ============================================================
//                        PATTERNS
// ============================================================

export const PATTERNS = {
  gst: /^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$/,
  email: /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/,
  phone: /^\+?[0-9\-\s]{10,20}$/,
  password: /^(?=.*[A-Za-z])(?=.*\d).{8,}$/,
  registrationId: /^[A-Za-z0-9_-]{3,50}$/,
  documentNumber: /^[A-Z0-9-]{3,30}$/,
  otp: /^[0-9]{6}$/,
} as const;

// ============================================================
//                        MESSAGES
// ============================================================

export const MESSAGES = {
  // common
  required: 'This field is required.',
  email: 'Please enter a valid email address.',
  phone: 'Please enter a valid phone number (10-15 digits).',
  password: 'Password must be at least 8 characters and contain letters and numbers.',
  gst: 'GST number must be 15 characters in the format 22AAAAA0000A1Z5.',
  registrationId: 'Registration ID must be 3-50 characters (letters, digits, - or _).',
  documentNumber: 'Document number must be 3-30 uppercase characters, digits or hyphens.',
  otp: 'OTP must be 6 digits.',
  future: 'Date must be in the future.',

  // named fields (used when you want a more specific label)
  nameRequired: 'Full name is required.',
  companyName: 'Company name is required (2-120 characters).',
  address: 'Address must be under 500 characters.',
  rfqTitle: 'RFQ title is required (5-200 characters).',
  rfqDescription: 'RFQ description must be under 2000 characters.',
  rfqDeadline: 'RFQ deadline is required and must be in the future.',
  rfqItems: 'At least one line item is required.',
  rfqVendors: 'At least one vendor must be invited.',
  quotationPrice: 'Unit price must be greater than 0.',
  quotationQty: 'Quantity must be greater than 0.',
  quotationDelivery: 'Delivery days must be 1 or more.',
  evalScore: 'Scores must be between 0 and 100.',
  evalWeights: 'Weights (price + quality + delivery + compliance) must sum to 100.',
  awardReason: 'Award reason is required (at least 10 characters).',
  approvalComments: 'Comments are required.',
  docExpiry: 'Expiry date is required and must be in the future.',
  poDeliveryDate: 'Expected delivery date is required and must be in the future.',
} as const;

// ============================================================
//                         LIMITS
// ============================================================

export const LIMITS = {
  nameMin: 2,
  nameMax: 120,
  passwordMin: 8,
  passwordMax: 72,
  titleMin: 5,
  titleMax: 200,
  descriptionMax: 2000,
  commentsMin: 5,
  addressMax: 500,
  companyNameMin: 2,
  companyNameMax: 120,
  awardReasonMin: 10,
  otpLength: 6,
} as const;

// ============================================================
//                      PRIMITIVE CHECKERS
// ============================================================

export const isEmail = (v: string) => PATTERNS.email.test(v);
export const isGst = (v: string) => PATTERNS.gst.test(v);
export const isPhone = (v: string) => PATTERNS.phone.test(v);
export const isPassword = (v: string) => PATTERNS.password.test(v);
export const isRegistrationId = (v: string) => PATTERNS.registrationId.test(v);
export const isDocumentNumber = (v: string) => PATTERNS.documentNumber.test(v);
export const isOtp = (v: string) => PATTERNS.otp.test(v);

export const isBlank = (v: unknown) =>
  v === undefined || v === null || (typeof v === 'string' && v.trim() === '');

export const isFutureDate = (v: string | Date | undefined | null) => {
  if (!v) return false;
  const d = v instanceof Date ? v : new Date(v);
  return !isNaN(d.getTime()) && d.getTime() > Date.now();
};

// ============================================================
//                    RULES  (value) => string | null
// ============================================================

export type Rule<T = unknown> = (value: T) => string | null;

export const V = {
  required: (v: unknown) => (isBlank(v) ? MESSAGES.required : null),
  email: (v: string | undefined | null) => (!v || isEmail(v) ? null : MESSAGES.email),
  phone: (v: string | undefined | null) => (!v || isPhone(v) ? null : MESSAGES.phone),
  password: (v: string | undefined | null) => (!v || isPassword(v) ? null : MESSAGES.password),
  gst: (v: string | undefined | null) => (!v || isGst(v) ? null : MESSAGES.gst),
  registrationId: (v: string | undefined | null) => (!v || isRegistrationId(v) ? null : MESSAGES.registrationId),
  documentNumber: (v: string | undefined | null) => (!v || isDocumentNumber(v) ? null : MESSAGES.documentNumber),
  otp: (v: string | undefined | null) => (!v || isOtp(v) ? null : MESSAGES.otp),

  min: (n: number, msg?: string): Rule<string | number | undefined | null> => (v) => {
    if (isBlank(v)) return null;
    const len = typeof v === 'number' ? v : String(v).length;
    return len >= n ? null : (msg ?? `Must be at least ${n} characters.`);
  },
  max: (n: number, msg?: string): Rule<string | number | undefined | null> => (v) => {
    if (isBlank(v)) return null;
    const len = typeof v === 'number' ? v : String(v).length;
    return len <= n ? null : (msg ?? `Must be at most ${n} characters.`);
  },
  gt: (n: number, msg?: string): Rule<number> => (v) =>
    isBlank(v) || Number(v) > n ? null : (msg ?? `Must be greater than ${n}.`),
  gte: (n: number, msg?: string): Rule<number> => (v) =>
    isBlank(v) || Number(v) >= n ? null : (msg ?? `Must be ${n} or greater.`),
  range: (lo: number, hi: number, msg?: string): Rule<number> => (v) =>
    isBlank(v) || (Number(v) >= lo && Number(v) <= hi)
      ? null
      : (msg ?? `Must be between ${lo} and ${hi}.`),
  future: (msg: string = MESSAGES.future): Rule<string | Date> => (v) =>
    isBlank(v) || isFutureDate(v) ? null : msg,
  pattern: (re: RegExp, msg: string): Rule<string> => (v) =>
    isBlank(v) || re.test(v) ? null : msg,
  equalsField: <T extends Record<string, unknown>>(other: keyof T, msg: string) =>
    (value: unknown, all?: T) =>
      !all || value === all[other] ? null : msg,
};

// ============================================================
//                      COMPOSITE HELPERS
// ============================================================

/**
 * Apply an ordered list of rules to a single value; return the first error or null.
 */
export function validateField<T>(value: T, rules: Rule<T>[]): string | null {
  for (const rule of rules) {
    const err = rule(value);
    if (err) return err;
  }
  return null;
}

/**
 * Validate an entire form shape against a rules map. Returns { field: message } for failing fields.
 *
 *   validateForm({ email: '' }, { email: [V.required, V.email] })
 *   // => { email: 'This field is required.' }
 */
export function validateForm<T extends object>(
  form: T,
  rulesMap: { [K in keyof T]?: Rule<T[K]>[] }
): Partial<Record<string, string>> {
  const errors: Partial<Record<keyof T, string>> = {};
  (Object.keys(rulesMap) as (keyof T)[]).forEach((key) => {
    const rules = rulesMap[key];
    if (!rules) return;
    const err = validateField(form[key], rules as Rule<T[keyof T]>[]);
    if (err) errors[key] = err;
  });
  return errors;
}

/** True if the form errors object has no entries. */
export function isValid(errors: Record<string, string | undefined>): boolean {
  return Object.values(errors).every((v) => !v);
}

// ============================================================
//                   READY-MADE RULE SETS
// ============================================================

export const RULES = {
  login: {
    email: [V.required, V.email],
    password: [V.required],
  },
  passwordResetRequest: {
    email: [V.required, V.email],
  },
  passwordResetConfirm: {
    email: [V.required, V.email],
    otp: [V.required, V.otp],
    newPassword: [V.required, V.password],
  },
  vendorRegistration: {
    companyName: [V.required, V.min(LIMITS.companyNameMin), V.max(LIMITS.companyNameMax)],
    gstNumber: [V.required, V.gst],
    registrationId: [V.required, V.registrationId],
    contactEmail: [V.required, V.email],
    contactPhone: [V.phone],
    address: [V.max(LIMITS.addressMax)],
    name: [V.required, V.min(LIMITS.nameMin), V.max(LIMITS.nameMax)],
    password: [V.required, V.password],
  },
  userCreate: {
    name: [V.required, V.min(LIMITS.nameMin), V.max(LIMITS.nameMax)],
    email: [V.required, V.email],
    password: [V.required, V.password],
    role: [V.required],
  },
  rfqCreate: {
    title: [V.required, V.min(LIMITS.titleMin, MESSAGES.rfqTitle), V.max(LIMITS.titleMax, MESSAGES.rfqTitle)],
    description: [V.max(LIMITS.descriptionMax, MESSAGES.rfqDescription)],
    deadline: [V.required, V.future(MESSAGES.rfqDeadline)],
  },
  quotationSubmit: {
    termsAndConditions: [V.max(LIMITS.descriptionMax)],
  },
  awardRFQ: {
    awardReason: [V.required, V.min(LIMITS.awardReasonMin, MESSAGES.awardReason)],
  },
};
