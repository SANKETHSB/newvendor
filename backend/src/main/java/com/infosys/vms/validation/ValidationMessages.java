package com.infosys.vms.validation;

/**
 * Single source of truth for every validation rule and human-readable message in the backend.
 *
 * Conventions:
 *   *_PATTERN  = regex used by @Pattern
 *   *_MSG      = message shown to the user (kept short, clear, friendly; never contains exception text)
 *   *_MIN/MAX  = numeric limits used by @Size / @Min / @Max
 *
 * Refactor DTOs to reference these constants, e.g.:
 *   @Pattern(regexp = ValidationMessages.GST_PATTERN, message = ValidationMessages.GST_MSG)
 *   private String gstNumber;
 */
public final class ValidationMessages {

    private ValidationMessages() {}

    // ===================================================================
    //                         REGEX PATTERNS
    // ===================================================================

    /** Indian GST number: 15 chars, state-code + PAN + entity + Z + checksum. */
    public static final String GST_PATTERN =
            "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$";

    /** Standard RFC-5322-ish email. */
    public static final String EMAIL_PATTERN =
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    /** Phone: 10-15 digits, optional leading + and dashes/spaces. */
    public static final String PHONE_PATTERN =
            "^\\+?[0-9\\-\\s]{10,20}$";

    /** Password: min 8 chars, at least one letter and one digit. */
    public static final String PASSWORD_PATTERN =
            "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";

    /** Registration ID: alphanumeric, dashes, underscores, 3-50 chars. */
    public static final String REGISTRATION_ID_PATTERN =
            "^[A-Za-z0-9_-]{3,50}$";

    /** RFQ number / PO number: uppercase letters + digits + hyphens. */
    public static final String DOCUMENT_NUMBER_PATTERN =
            "^[A-Z0-9-]{3,30}$";

    // ===================================================================
    //                   USER-FACING MESSAGES (VALIDATION)
    // ===================================================================

    // ---- common ----
    public static final String REQUIRED_MSG           = "This field is required.";
    public static final String EMAIL_MSG              = "Please enter a valid email address.";
    public static final String PHONE_MSG              = "Please enter a valid phone number (10-15 digits).";
    public static final String PASSWORD_MSG           = "Password must be at least 8 characters and contain letters and numbers.";
    public static final String GST_MSG                = "GST number must be 15 characters in the format 22AAAAA0000A1Z5.";
    public static final String REGISTRATION_ID_MSG    = "Registration ID must be 3-50 characters (letters, digits, - or _).";
    public static final String DOCUMENT_NUMBER_MSG    = "Document number must be 3-30 uppercase characters, digits or hyphens.";

    // ---- user / auth ----
    public static final String NAME_REQUIRED_MSG      = "Full name is required.";
    public static final String EMAIL_REQUIRED_MSG     = "Email is required.";
    public static final String PASSWORD_REQUIRED_MSG  = "Password is required.";
    public static final String ROLE_REQUIRED_MSG      = "Role is required.";
    public static final String OTP_REQUIRED_MSG       = "OTP is required.";
    public static final String OTP_LENGTH_MSG         = "OTP must be 6 digits.";
    public static final String NEW_PASSWORD_MSG       = "New password does not meet complexity requirements.";

    // ---- vendor ----
    public static final String COMPANY_NAME_MSG       = "Company name is required (2-120 characters).";
    public static final String ADDRESS_MSG            = "Address must be under 500 characters.";
    public static final String CONTACT_PERSON_MSG     = "Contact person name is required.";

    // ---- RFQ ----
    public static final String RFQ_TITLE_MSG          = "RFQ title is required (5-200 characters).";
    public static final String RFQ_DESCRIPTION_MSG    = "RFQ description must be under 2000 characters.";
    public static final String RFQ_DEADLINE_MSG       = "RFQ deadline is required and must be in the future.";
    public static final String RFQ_ITEMS_MSG          = "At least one line item is required.";
    public static final String RFQ_VENDORS_MSG        = "At least one vendor must be invited.";

    // ---- quotation ----
    public static final String QUOTATION_PRICE_MSG    = "Unit price must be greater than 0.";
    public static final String QUOTATION_QTY_MSG      = "Quantity must be greater than 0.";
    public static final String QUOTATION_DELIVERY_MSG = "Delivery days must be 1 or more.";

    // ---- evaluation ----
    public static final String EVAL_SCORE_MSG         = "Scores must be between 0 and 100.";
    public static final String EVAL_WEIGHT_SUM_MSG    = "Weights (price + quality + delivery + compliance) must sum to 100.";
    public static final String EVAL_COMMENTS_MSG      = "Comments are required (min 5 characters).";

    // ---- award / approval ----
    public static final String AWARD_REASON_MSG       = "Award reason is required (min 10 characters).";
    public static final String APPROVAL_COMMENTS_MSG  = "Comments are required.";

    // ---- compliance document ----
    public static final String DOC_TYPE_MSG           = "Document type is required.";
    public static final String DOC_EXPIRY_MSG         = "Expiry date is required and must be in the future.";

    // ---- purchase order ----
    public static final String PO_AWARD_ID_MSG        = "Award id is required.";
    public static final String PO_DELIVERY_DATE_MSG   = "Expected delivery date is required and must be in the future.";

    // ===================================================================
    //                      USER-FACING ERROR MESSAGES
    //              (used by GlobalExceptionHandler, not by @Valid)
    // ===================================================================

    public static final String ERR_NOT_FOUND             = "The requested record was not found.";
    public static final String ERR_DUPLICATE             = "A record with the same details already exists.";
    public static final String ERR_ACCESS_DENIED         = "You don't have permission to perform this action.";
    public static final String ERR_AUTH_REQUIRED         = "Please sign in to continue.";
    public static final String ERR_INVALID_CREDENTIALS   = "Invalid email or password.";
    public static final String ERR_ACCOUNT_LOCKED        = "Your account is locked. Please contact the administrator.";
    public static final String ERR_ACCOUNT_INACTIVE      = "Your account is inactive. Please contact the administrator.";
    public static final String ERR_BUSINESS_RULE         = "This action cannot be completed at this time.";
    public static final String ERR_DEADLINE              = "The deadline has passed; this operation is no longer allowed.";
    public static final String ERR_VALIDATION            = "Some fields are invalid. Please review and try again.";
    public static final String ERR_FILE_TOO_LARGE        = "The uploaded file is too large (maximum 10 MB).";
    public static final String ERR_FILE_TYPE             = "Unsupported file type.";
    public static final String ERR_UPLOAD_FAILED         = "Could not save the uploaded file. Please try again.";
    public static final String ERR_DATA_INTEGRITY        = "The operation violates database constraints (e.g., duplicate or missing reference).";
    public static final String ERR_JSON_PARSE            = "The request body is not valid JSON.";
    public static final String ERR_MISSING_PARAM         = "A required parameter is missing from the request.";
    public static final String ERR_PARAM_TYPE            = "A request parameter has the wrong type.";
    public static final String ERR_METHOD_NOT_ALLOWED    = "This HTTP method is not allowed for the endpoint.";
    public static final String ERR_UNSUPPORTED_MEDIA     = "The request content type is not supported.";
    public static final String ERR_JWT_EXPIRED           = "Your session has expired. Please sign in again.";
    public static final String ERR_JWT_INVALID           = "Your session is invalid. Please sign in again.";
    public static final String ERR_LAZY_INIT             = "Could not load related data; please reload the page.";
    public static final String ERR_UNEXPECTED            = "Something went wrong on our side. Please try again shortly.";

    // ===================================================================
    //                           LIMITS
    // ===================================================================

    public static final int NAME_MIN          = 2;
    public static final int NAME_MAX          = 120;
    public static final int PASSWORD_MIN      = 8;
    public static final int PASSWORD_MAX      = 72;
    public static final int TITLE_MIN         = 5;
    public static final int TITLE_MAX         = 200;
    public static final int DESCRIPTION_MAX   = 2000;
    public static final int COMMENTS_MIN      = 5;
    public static final int ADDRESS_MAX       = 500;
    public static final int COMPANY_NAME_MIN  = 2;
    public static final int COMPANY_NAME_MAX  = 120;
    public static final int AWARD_REASON_MIN  = 10;
    public static final int OTP_LENGTH        = 6;
}
