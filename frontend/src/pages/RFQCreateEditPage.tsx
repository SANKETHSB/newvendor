import { useEffect, useState, type FormEvent } from "react";
import { Plus, Trash2 } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import toast from "react-hot-toast";
import { rfqService } from "../services/rfqService";
import { vendorService } from "../services/vendorService";
import type { RFQLineItem, VendorSummary } from "../types";
import { PageLoader } from "../components/common/LoadingSpinner";

export default function RFQCreateEditPage({
  mode,
}: {
  mode: "create" | "edit";
}) {
  const navigate = useNavigate();
  const { id } = useParams();
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [deadline, setDeadline] = useState("");
  const [originalDeadline, setOriginalDeadline] = useState("");
  const [lineItems, setLineItems] = useState<RFQLineItem[]>([
    { itemName: "", itemDescription: "", quantity: 1, unit: "" },
  ]);
  const [vendors, setVendors] = useState<VendorSummary[]>([]);
  const [selectedVendorIds, setSelectedVendorIds] = useState<number[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [similarRFQs, setSimilarRFQs] = useState<any[]>([]);

  useEffect(() => {
    async function load() {
      try {
        const list = await vendorService.approvedSummaries();
        setVendors(list);
        if (mode === "edit" && id) {
          const r = await rfqService.getById(Number(id));
          setTitle(r.title);
          setDescription(r.description ?? "");
          const deadlineStr = r.deadline.slice(0, 16);
          setDeadline(deadlineStr);
          setOriginalDeadline(deadlineStr);
          setLineItems(
            r.lineItems.map((li) => ({
              itemName: li.itemName,
              itemDescription: li.itemDescription ?? "",
              quantity: li.quantity,
              unit: li.unit ?? "",
            })),
          );
          setSelectedVendorIds(r.invitedVendors.map((v) => v.id));
        }
      } finally {
        setLoading(false);
      }
    }
    load();
  }, [mode, id]);

  // Check for duplicate RFQs when title changes (create mode only)
  useEffect(() => {
    if (mode === "create" && title.length > 3) {
      const timer = setTimeout(async () => {
        try {
          const similar = await rfqService.checkDuplicate(title);
          setSimilarRFQs(similar);
        } catch {
          setSimilarRFQs([]);
        }
      }, 500);
      return () => clearTimeout(timer);
    } else {
      setSimilarRFQs([]);
    }
  }, [title, mode]);

  function addItem() {
    setLineItems((p) => [
      ...p,
      { itemName: "", itemDescription: "", quantity: 1, unit: "" },
    ]);
  }
  function removeItem(i: number) {
    setLineItems((p) => p.filter((_, idx) => idx !== i));
  }
  function updateItem(i: number, patch: Partial<RFQLineItem>) {
    setLineItems((p) =>
      p.map((it, idx) => (idx === i ? { ...it, ...patch } : it)),
    );
  }
  function toggleVendor(id: number) {
    setSelectedVendorIds((p) =>
      p.includes(id) ? p.filter((x) => x !== id) : [...p, id],
    );
  }

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    if (selectedVendorIds.length === 0) {
      toast.error("Invite at least one vendor");
      return;
    }

    // Deadline modification confirmation for edit mode
    if (mode === "edit" && deadline !== originalDeadline) {
      const confirmed = window.confirm(
        "You are changing the RFQ deadline. This will notify all invited vendors. Do you want to proceed?",
      );
      if (!confirmed) return;
    }

    setSaving(true);
    try {
      const payload = {
        title,
        description,
        deadline: new Date(deadline).toISOString(),
        lineItems,
        invitedVendorIds: selectedVendorIds,
      };
      if (mode === "create") {
        const r = await rfqService.create(payload);
        toast.success("RFQ created");
        navigate(`/rfqs/${r.id}`);
      } else {
        const r = await rfqService.update(Number(id), payload);
        toast.success("RFQ updated");
        navigate(`/rfqs/${r.id}`);
      }
    } finally {
      setSaving(false);
    }
  }

  if (loading) return <PageLoader />;
  return (
    <form onSubmit={onSubmit} className="space-y-4 max-w-5xl">
      <div>
        <button
          type="button"
          onClick={() => navigate(-1)}
          className="text-sm text-brand-600 hover:underline mb-1"
        >
          ← Back
        </button>
        <h1 className="text-2xl font-bold">
          {mode === "create" ? "Create RFQ" : "Edit RFQ"}
        </h1>
      </div>

      <div className="card">
        <div className="card-body grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="md:col-span-2">
            <label className="label">Title *</label>
            <input
              required
              className="input"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
            {similarRFQs.length > 0 && (
              <div className="mt-2 p-3 bg-yellow-50 dark:bg-yellow-900/20 border border-yellow-200 dark:border-yellow-800 rounded text-sm">
                <p className="font-semibold text-yellow-800 dark:text-yellow-200 mb-1">
                  ⚠️ Similar RFQs found:
                </p>
                <ul className="list-disc list-inside text-yellow-700 dark:text-yellow-300">
                  {similarRFQs.map((rfq) => (
                    <li key={rfq.id}>
                      {rfq.rfqNumber}: {rfq.title} ({rfq.status})
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>
          <div className="md:col-span-2">
            <label className="label">Description</label>
            <textarea
              className="input min-h-[80px]"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>
          <div>
            <label className="label">Deadline *</label>
            <input
              type="datetime-local"
              required
              className="input"
              value={deadline}
              onChange={(e) => setDeadline(e.target.value)}
            />
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header flex items-center justify-between">
          <h2 className="font-semibold">Line Items</h2>
          <button type="button" onClick={addItem} className="btn-secondary">
            <Plus size={14} /> Add
          </button>
        </div>
        <div className="card-body space-y-3">
          {lineItems.map((it, i) => (
            <div key={i} className="grid grid-cols-12 gap-2 items-start">
              <input
                className="input col-span-4"
                placeholder="Item name"
                required
                value={it.itemName}
                onChange={(e) => updateItem(i, { itemName: e.target.value })}
              />
              <input
                className="input col-span-4"
                placeholder="Description"
                value={it.itemDescription ?? ""}
                onChange={(e) =>
                  updateItem(i, { itemDescription: e.target.value })
                }
              />
              <input
                className="input col-span-2"
                type="number"
                min={1}
                placeholder="Qty"
                required
                value={it.quantity}
                onChange={(e) =>
                  updateItem(i, { quantity: Number(e.target.value) })
                }
              />
              <input
                className="input col-span-1"
                placeholder="Unit"
                value={it.unit ?? ""}
                onChange={(e) => updateItem(i, { unit: e.target.value })}
              />
              <button
                type="button"
                onClick={() => removeItem(i)}
                disabled={lineItems.length === 1}
                className="btn-ghost col-span-1 p-2 text-red-600"
              >
                <Trash2 size={16} />
              </button>
            </div>
          ))}
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="font-semibold">Invited Vendors</h2>
        </div>
        <div className="card-body grid grid-cols-1 md:grid-cols-2 gap-2 max-h-72 overflow-y-auto">
          {vendors.length === 0 ? (
            <p className="text-sm text-slate-500">
              No approved vendors available.
            </p>
          ) : (
            vendors.map((v) => (
              <label
                key={v.id}
                className="flex items-center gap-2 p-2 rounded hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
              >
                <input
                  type="checkbox"
                  checked={selectedVendorIds.includes(v.id)}
                  onChange={() => toggleVendor(v.id)}
                />
                <span className="text-sm">{v.companyName}</span>
              </label>
            ))
          )}
        </div>
      </div>

      <div className="flex justify-end gap-2">
        <button
          type="button"
          onClick={() => navigate(-1)}
          className="btn-secondary"
        >
          Cancel
        </button>
        <button type="submit" disabled={saving} className="btn-primary">
          {saving
            ? "Saving…"
            : mode === "create"
              ? "Create RFQ"
              : "Save Changes"}
        </button>
      </div>
    </form>
  );
}
