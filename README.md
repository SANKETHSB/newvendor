# Vendor Management System (VMS)

## Overview

Enterprise-grade Vendor Management System built with Spring Boot and React. Complete procurement lifecycle management with RFQ, quotation evaluation, and purchase order processing.

## Features Implemented

### ✅ US 01 - Secure Authentication

- JWT-based authentication with refresh tokens
- Configurable password complexity policy
- Account lockout after failed attempts
- Session timeout and auto-logout
- Password reset with OTP verification
- HTTPS enforcement in production

### ✅ US 02 - Vendor Registration

- Self-service vendor registration
- Email verification
- Document upload (GST, Registration certificates)
- Input sanitization and validation
- Duplicate detection
- Admin approval workflow

### ✅ US 03 - Vendor Approval

- Admin-only approval interface
- Document preview functionality
- Approval/rejection with mandatory comments
- Approval history tracking
- Approval time metrics
- Status transition rules

### ✅ US 04 - RFQ Creation

- Multi-item RFQ support
- Deadline validation (future dates only)
- Vendor invitation system
- Auto-generated RFQ numbers
- Attachment support with versioning
- Duplicate RFQ warning
- Email notifications to vendors

### ✅ US 05 - RFQ Revision Tracking

- Complete revision history
- Field-level change tracking
- Vendor notifications on updates
- Previous version snapshots (read-only)
- Attachment versioning
- Editing disabled after award
- Quotation corruption prevention
- PDF export of revision history

### ✅ US 06 - Secure Quotation Submission

- Deadline enforcement
- Price validation (positive decimals)
- Mandatory tax and currency
- Supporting document upload
- Late submission rejection
- Overwrite capability before deadline
- Confirmation emails
- File integrity verification
- HTTPS encryption in transit
- Post-award submission prevention

### ✅ US 07 - Structured Comparison Tools

- Tabular vendor comparison
- Sorting by total cost
- Lowest bidder highlighting
- Weighted scoring (configurable)
- Mandatory evaluation comments
- Attachment preview
- PDF export of comparison
- Evaluation timestamps
- Manager-only access
- Deadline extension conflict detection
- Complete audit trail
- Auto-recalculation on edit

## Technology Stack

### Backend

- **Framework**: Spring Boot 3.3.4
- **Language**: Java 17
- **Database**: H2 (file-based)
- **Security**: Spring Security + JWT
- **Documentation**: Swagger/OpenAPI
- **Build Tool**: Maven

### Frontend

- **Framework**: React 18
- **Build Tool**: Vite
- **Styling**: Tailwind CSS
- **State Management**: React Context
- **HTTP Client**: Axios
- **Routing**: React Router v6

## Getting Started

### Prerequisites

- Java 17 or higher
- Node.js 18 or higher
- Maven 3.8+

### Backend Setup

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

Backend runs on: http://localhost:8081

### Frontend Setup

```bash
cd frontend
npm install
npm run dev
```

Frontend runs on: http://localhost:5173

### Default Credentials

- **Admin**: admin@vms.com / Admin@123
- **Procurement Manager**: manager@vms.com / Manager@123

## Project Structure

```
Vendorproject/
├── backend/
│   ├── src/main/java/com/infosys/vms/
│   │   ├── config/          # Security, CORS, JWT configuration
│   │   ├── controller/      # REST API endpoints
│   │   ├── dto/             # Request/Response DTOs
│   │   ├── entity/          # JPA entities
│   │   ├── enums/           # Enumerations
│   │   ├── exception/       # Custom exceptions
│   │   ├── repository/      # JPA repositories
│   │   ├── service/         # Business logic
│   │   ├── util/            # Utility classes
│   │   └── validation/      # Custom validators
│   └── src/main/resources/
│       ├── application.properties
│       └── application-prod.properties
├── frontend/
│   ├── src/
│   │   ├── components/      # Reusable components
│   │   ├── contexts/        # React contexts
│   │   ├── hooks/           # Custom hooks
│   │   ├── pages/           # Page components
│   │   ├── services/        # API services
│   │   └── types/           # TypeScript types
│   └── public/
└── README.md
```

## API Documentation

Swagger UI available at: http://localhost:8081/swagger-ui.html

## Security Features

- JWT token-based authentication
- Role-based access control (RBAC)
- Password complexity enforcement
- Account lockout mechanism
- HTTPS enforcement (production)
- Input sanitization
- SQL injection prevention
- XSS protection
- CSRF protection
- Audit logging

## Production Deployment

1. Set `app.security.require-https=true` in application-prod.properties
2. Configure SSL certificates
3. Update database to production-grade (PostgreSQL/MySQL)
4. Set strong JWT secret
5. Configure email SMTP settings
6. Enable mail: `app.mail.enabled=true`

## License

Proprietary - Infosys Limited

## Contributors

- Development Team: Infosys VMS Team
- Project Manager: [Name]
- Tech Lead: [Name]

## Support

For issues and support, contact: support@infosys.com
