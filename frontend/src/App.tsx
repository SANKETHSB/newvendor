import { Navigate, Route, Routes } from "react-router-dom";
import { ProtectedRoute } from "./components/common/ProtectedRoute";
import { AppLayout } from "./components/common/AppLayout";

import ModernAuthPage from "./pages/ModernAuthPage";
import PasswordResetPage from "./pages/PasswordResetPage";
import VerifyEmailPage from "./pages/VerifyEmailPage";
import DashboardPage from "./pages/DashboardPage";
import VendorListPage from "./pages/VendorListPage";
import VendorDetailPage from "./pages/VendorDetailPage";
import RFQListPage from "./pages/RFQListPage";
import RFQCreateEditPage from "./pages/RFQCreateEditPage";
import RFQDetailPage from "./pages/RFQDetailPage";
import QuotationSubmitPage from "./pages/QuotationSubmitPage";
import QuotationListPage from "./pages/QuotationListPage";
import QuotationComparePage from "./pages/QuotationComparePage";
import PurchaseOrderListPage from "./pages/PurchaseOrderListPage";
import PurchaseOrderDetailPage from "./pages/PurchaseOrderDetailPage";
import AuditLogPage from "./pages/AuditLogPage";
import NotificationsPage from "./pages/NotificationsPage";
import AnalyticsPage from "./pages/AnalyticsPage";
import UsersPage from "./pages/UsersPage";
import RolesPage from "./pages/RolesPage";

export default function App() {
  return (
    <Routes>
      {/* Public routes */}
      <Route path="/login" element={<ModernAuthPage />} />
      <Route path="/register" element={<ModernAuthPage />} />
      <Route path="/reset-password" element={<PasswordResetPage />} />
      <Route path="/verify-email" element={<VerifyEmailPage />} />

      {/* Authenticated app */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<DashboardPage />} />

          {/* Vendor management */}
          <Route
            element={
              <ProtectedRoute roles={["ADMIN", "PROCUREMENT_MANAGER"]} />
            }
          >
            <Route path="/vendors" element={<VendorListPage />} />
          </Route>
          <Route path="/vendors/:id" element={<VendorDetailPage />} />

          {/* RFQ */}
          <Route path="/rfqs" element={<RFQListPage />} />
          <Route element={<ProtectedRoute roles={["PROCUREMENT_MANAGER"]} />}>
            <Route
              path="/rfqs/create"
              element={<RFQCreateEditPage mode="create" />}
            />
            <Route
              path="/rfqs/:id/edit"
              element={<RFQCreateEditPage mode="edit" />}
            />
            <Route
              path="/rfqs/:id/compare"
              element={<QuotationComparePage />}
            />
          </Route>
          <Route path="/rfqs/:id" element={<RFQDetailPage />} />

          {/* Quotations */}
          <Route element={<ProtectedRoute roles={["VENDOR"]} />}>
            <Route
              path="/rfqs/:rfqId/submit-quotation"
              element={<QuotationSubmitPage />}
            />
            <Route path="/quotations" element={<QuotationListPage />} />
          </Route>

          {/* POs */}
          <Route path="/purchase-orders" element={<PurchaseOrderListPage />} />
          <Route
            path="/purchase-orders/:id"
            element={<PurchaseOrderDetailPage />}
          />

          {/* Notifications */}
          <Route path="/notifications" element={<NotificationsPage />} />

          {/* Analytics */}
          <Route
            element={
              <ProtectedRoute
                roles={["ADMIN", "PROCUREMENT_MANAGER", "COMPLIANCE_OFFICER"]}
              />
            }
          >
            <Route path="/analytics" element={<AnalyticsPage />} />
          </Route>

          {/* Audit logs */}
          <Route
            element={<ProtectedRoute roles={["ADMIN", "COMPLIANCE_OFFICER"]} />}
          >
            <Route path="/audit-logs" element={<AuditLogPage />} />
          </Route>

          {/* Admin: users & roles */}
          <Route element={<ProtectedRoute roles={["ADMIN"]} />}>
            <Route path="/users" element={<UsersPage />} />
            <Route path="/roles" element={<RolesPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
