import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Download, Search, Check, X } from "lucide-react";
import toast from "react-hot-toast";
import { vendorService } from "../services/vendorService";
import { exportService, downloadBlob } from "../services/exportService";
import type { Vendor, VendorStatus } from "../types";
import { Pagination } from "../components/common/Pagination";
import { StatusBadge } from "../components/common/Badge";
import { PageLoader } from "../components/common/LoadingSpinner";
import { EmptyState } from "../components/common/EmptyState";
import { Modal } from "../components/common/Modal";
import { formatDate } from "../utils/formatters";
import { useAuth } from "../context/AuthContext";

const STATUSES: VendorStatus[] = [
  "PENDING_APPROVAL",
  "APPROVED",
  "REJECTED",
  "NON_COMPLIANT",
  "SUSPENDED",
];

export default function VendorListPage() {
  const { hasRole } = useAuth();
  const [data, setData] = useState<Vendor[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [status, setStatus] = useState<VendorStatus | "">("");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);

  // Approval modal states
  const [showApproveModal, setShowApproveModal] = useState(false);
  const [showRejectModal, setShowRejectModal] = useState(false);
  const [selectedVendor, setSelectedVendor] = useState<Vendor | null>(null);
  const [comments, setComments] = useState("");
  const [actionLoading, setActionLoading] = useState(false);

  async function load() {
    setLoading(true);
    try {
      if (search.trim()) {
        const r = await vendorService.search(search.trim(), page);
        setData(r.content);
        setTotalPages(r.totalPages);
      } else {
        const r = await vendorService.getAll(status || undefined, page);
        setData(r.content);
        setTotalPages(r.totalPages);
      }
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => {
    load(); /* eslint-disable-next-line */
  }, [page, status]);

  async function handleApprove() {
    if (!selectedVendor || !comments.trim()) return;
    setActionLoading(true);
    try {
      await vendorService.approve(selectedVendor.id, comments);
      toast.success(`${selectedVendor.companyName} approved successfully!`);
      setShowApproveModal(false);
      setComments("");
      setSelectedVendor(null);
      load();
    } catch (err) {
      // Error handled by interceptor
    } finally {
      setActionLoading(false);
    }
  }

  async function handleReject() {
    if (!selectedVendor || !comments.trim()) return;
    setActionLoading(true);
    try {
      await vendorService.reject(selectedVendor.id, comments);
      toast.success(`${selectedVendor.companyName} rejected.`);
      setShowRejectModal(false);
      setComments("");
      setSelectedVendor(null);
      load();
    } catch (err) {
      // Error handled by interceptor
    } finally {
      setActionLoading(false);
    }
  }

  async function exportCsv() {
    const blob = await exportService.vendors("csv");
    downloadBlob(blob.data, "vendors.csv", "text/csv");
    toast.success("CSV downloaded");
  }
  async function exportXlsx() {
    const blob = await exportService.vendors("excel");
    downloadBlob(blob.data, "vendors.xlsx");
    toast.success("Excel downloaded");
  }

  const isAdmin = hasRole("ADMIN");

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Vendors</h1>
          <p className="text-slate-500 text-sm">
            Manage vendor onboarding and compliance.
          </p>
        </div>
        <div className="flex gap-2">
          <button onClick={exportCsv} className="btn-secondary">
            <Download size={16} /> CSV
          </button>
          <button onClick={exportXlsx} className="btn-secondary">
            <Download size={16} /> Excel
          </button>
        </div>
      </div>

      <div className="card">
        <div className="card-body flex flex-wrap gap-3 items-end">
          <div className="flex-1 min-w-[200px]">
            <label className="label">Search</label>
            <div className="relative">
              <Search
                size={16}
                className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
              />
              <input
                className="input pl-9"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter") {
                    setPage(0);
                    load();
                  }
                }}
                placeholder="Company, GST, Reg ID..."
              />
            </div>
          </div>
          <div>
            <label className="label">Status</label>
            <select
              className="input"
              value={status}
              onChange={(e) => {
                setPage(0);
                setStatus(e.target.value as VendorStatus | "");
              }}
            >
              <option value="">All</option>
              {STATUSES.map((s) => (
                <option key={s} value={s}>
                  {s.replace(/_/g, " ")}
                </option>
              ))}
            </select>
          </div>
          <button
            onClick={() => {
              setPage(0);
              load();
            }}
            className="btn-primary"
          >
            Search
          </button>
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <PageLoader />
        ) : data.length === 0 ? (
          <EmptyState
            title="No vendors"
            message="No vendors match your filters."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Company</th>
                  <th>GST</th>
                  <th>Reg ID</th>
                  <th>Email</th>
                  <th>Status</th>
                  <th>Compliant</th>
                  <th>Registered</th>
                  {isAdmin && <th className="text-center">Actions</th>}
                </tr>
              </thead>
              <tbody>
                {data.map((v) => (
                  <tr key={v.id}>
                    <td>
                      <Link
                        to={`/vendors/${v.id}`}
                        className="font-medium text-brand-600 hover:underline"
                      >
                        {v.companyName}
                      </Link>
                    </td>
                    <td>
                      <code className="text-xs">{v.gstNumber}</code>
                    </td>
                    <td>{v.registrationId}</td>
                    <td className="text-slate-500">{v.contactEmail}</td>
                    <td>
                      <StatusBadge status={v.status} />
                    </td>
                    <td>
                      {v.isCompliant ? (
                        <span className="badge-success">Yes</span>
                      ) : (
                        <span className="badge-danger">No</span>
                      )}
                    </td>
                    <td className="text-slate-500">
                      {formatDate(v.registeredAt)}
                    </td>
                    {isAdmin && (
                      <td>
                        {v.status === "PENDING_APPROVAL" ? (
                          <div className="flex gap-2 justify-center">
                            <button
                              onClick={() => {
                                setSelectedVendor(v);
                                setShowApproveModal(true);
                              }}
                              className="btn-success btn-sm"
                              title="Approve vendor"
                            >
                              <Check size={14} /> Yes
                            </button>
                            <button
                              onClick={() => {
                                setSelectedVendor(v);
                                setShowRejectModal(true);
                              }}
                              className="btn-danger btn-sm"
                              title="Reject vendor"
                            >
                              <X size={14} /> No
                            </button>
                          </div>
                        ) : (
                          <span className="text-slate-400 text-sm text-center block">
                            -
                          </span>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <div className="px-4">
          <Pagination page={page} totalPages={totalPages} onChange={setPage} />
        </div>
      </div>

      {/* Approve Modal */}
      <Modal
        open={showApproveModal}
        onClose={() => {
          setShowApproveModal(false);
          setComments("");
          setSelectedVendor(null);
        }}
        title={`Approve ${selectedVendor?.companyName || "Vendor"}`}
        footer={
          <>
            <button
              onClick={() => {
                setShowApproveModal(false);
                setComments("");
                setSelectedVendor(null);
              }}
              className="btn-secondary"
              disabled={actionLoading}
            >
              Cancel
            </button>
            <button
              onClick={handleApprove}
              disabled={!comments.trim() || actionLoading}
              className="btn-success"
            >
              {actionLoading ? "Approving..." : "Approve"}
            </button>
          </>
        }
      >
        <div className="space-y-3">
          <p className="text-sm text-slate-600">
            Are you sure you want to approve{" "}
            <strong>{selectedVendor?.companyName}</strong>? The vendor will be
            able to access the system and participate in RFQs.
          </p>
          <div>
            <label className="label">Approval Comments *</label>
            <textarea
              className="input"
              rows={3}
              value={comments}
              onChange={(e) => setComments(e.target.value)}
              placeholder="Enter approval comments..."
              disabled={actionLoading}
            />
          </div>
        </div>
      </Modal>

      {/* Reject Modal */}
      <Modal
        open={showRejectModal}
        onClose={() => {
          setShowRejectModal(false);
          setComments("");
          setSelectedVendor(null);
        }}
        title={`Reject ${selectedVendor?.companyName || "Vendor"}`}
        footer={
          <>
            <button
              onClick={() => {
                setShowRejectModal(false);
                setComments("");
                setSelectedVendor(null);
              }}
              className="btn-secondary"
              disabled={actionLoading}
            >
              Cancel
            </button>
            <button
              onClick={handleReject}
              disabled={!comments.trim() || actionLoading}
              className="btn-danger"
            >
              {actionLoading ? "Rejecting..." : "Reject"}
            </button>
          </>
        }
      >
        <div className="space-y-3">
          <p className="text-sm text-slate-600">
            Are you sure you want to reject{" "}
            <strong>{selectedVendor?.companyName}</strong>? The vendor will NOT
            be able to access the system.
          </p>
          <div>
            <label className="label">Rejection Reason *</label>
            <textarea
              className="input"
              rows={3}
              value={comments}
              onChange={(e) => setComments(e.target.value)}
              placeholder="Enter reason for rejection..."
              disabled={actionLoading}
            />
          </div>
        </div>
      </Modal>
    </div>
  );
}
