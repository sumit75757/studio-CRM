import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Plus,
  Search,
  Phone,
  Calendar,
  ArrowRightCircle,
  Edit3,
  Trash2,
  X,
} from 'lucide-react';
import { useCrmStore } from '../store/useCrmStore.js';
import { EVENT_TYPES, INQUIRY_STATUSES } from '../constants/enums.js';
import { formatDate, formatINR, todayInputDate } from '../utils/formatters.js';
import { InquiryStatusBadge } from '../components/StatusBadge.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';

const EMPTY_FORM = {
  clientName: '',
  phone: '',
  eventType: 'Wedding',
  eventDate: todayInputDate(),
  description: '',
  requirement: '',
  estimatedBudget: '',
  source: '',
  status: 'open',
  closedReason: '',
};

export default function InquiriesPage() {
  const navigate = useNavigate();
  const inquiries = useCrmStore((s) => s.inquiries);
  const addInquiry = useCrmStore((s) => s.addInquiry);
  const updateInquiry = useCrmStore((s) => s.updateInquiry);
  const deleteInquiry = useCrmStore((s) => s.deleteInquiry);

  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return inquiries.filter((inq) => {
      if (statusFilter !== 'all' && inq.status !== statusFilter) return false;
      if (q && !(inq.clientName || '').toLowerCase().includes(q)) return false;
      return true;
    });
  }, [inquiries, search, statusFilter]);

  const openNew = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setModalOpen(true);
  };

  const openEdit = (inq) => {
    setEditingId(inq.id);
    setForm({
      clientName: inq.clientName || '',
      phone: inq.phone || '',
      eventType: inq.eventType || 'Wedding',
      eventDate: inq.eventDate || '',
      description: inq.description || '',
      requirement: inq.requirement || '',
      estimatedBudget: inq.estimatedBudget ? String(inq.estimatedBudget) : '',
      source: inq.source || '',
      status: inq.status || 'open',
      closedReason: inq.closedReason || '',
    });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editingId) {
        await updateInquiry(editingId, form);
      } else {
        await addInquiry(form);
      }
      setModalOpen(false);
    } finally {
      setSaving(false);
    }
  };

  const handleConvertToOrder = (inq) => {
    navigate('/orders', {
      state: {
        convertInquiry: {
          id: inq.id,
          clientName: inq.clientName,
          eventType: inq.eventType,
          eventDate: inq.eventDate,
        },
      },
    });
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    await deleteInquiry(deleteTarget.id);
    setDeleteTarget(null);
  };

  return (
    <div className="space-y-4">
      {/* Page Header */}
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Inquiries</h1>
          <p className="text-xs text-slate-500">
            {inquiries.length} total • {inquiries.filter((i) => i.status === 'open').length} open
          </p>
        </div>
        <button type="button" onClick={openNew} className="btn-primary">
          <Plus className="h-4 w-4" />
          <span>New Inquiry</span>
        </button>
      </div>

      {/* Search & Status Filter */}
      <div className="space-y-2.5 sm:flex sm:items-center sm:gap-3 sm:space-y-0">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by client name..."
            className="input-field pl-10"
          />
        </div>
        <div className="flex gap-1.5 overflow-x-auto pb-1 sm:pb-0">
          {[
            { value: 'all', label: 'All' },
            ...INQUIRY_STATUSES,
          ].map((s) => (
            <button
              key={s.value}
              type="button"
              onClick={() => setStatusFilter(s.value)}
              className={`min-h-[44px] shrink-0 rounded-xl px-3.5 text-xs font-semibold transition-colors ${
                statusFilter === s.value
                  ? 'bg-slate-900 text-white'
                  : 'border border-slate-200 bg-white text-slate-600 active:bg-slate-100'
              }`}
            >
              {s.label}
            </button>
          ))}
        </div>
      </div>

      {/* Empty State */}
      {filtered.length === 0 ? (
        <div className="card py-10 text-center">
          <p className="text-sm font-medium text-slate-700">No inquiries found</p>
          <p className="mt-1 text-xs text-slate-500">
            Tap &ldquo;New Inquiry&rdquo; to log a client lead.
          </p>
        </div>
      ) : (
        <>
          {/* Mobile Cards */}
          <div className="space-y-3 md:hidden">
            {filtered.map((inq) => (
              <div key={inq.id} className="card space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-base font-bold text-slate-900">{inq.clientName}</h3>
                    <p className="text-xs font-medium text-slate-500">{inq.eventType}</p>
                  </div>
                  <InquiryStatusBadge status={inq.status} />
                </div>

                <div className="flex flex-wrap gap-x-4 gap-y-1.5 text-xs text-slate-600">
                  {inq.phone && (
                    <a
                      href={`tel:${inq.phone}`}
                      className="inline-flex min-h-[32px] items-center gap-1.5 font-medium text-brand-700"
                    >
                      <Phone className="h-3.5 w-3.5" />
                      {inq.phone}
                    </a>
                  )}
                  <span className="inline-flex items-center gap-1.5">
                    <Calendar className="h-3.5 w-3.5 text-slate-400" />
                    {formatDate(inq.eventDate)}
                  </span>
                  {inq.estimatedBudget ? (
                    <span className="font-semibold text-slate-800">
                      Est. {formatINR(inq.estimatedBudget)}
                    </span>
                  ) : null}
                </div>

                {(inq.description || inq.requirement) && (
                  <div className="rounded-xl bg-slate-50 p-2.5 text-xs text-slate-600 space-y-1">
                    {inq.description && <p>{inq.description}</p>}
                    {inq.requirement && (
                      <p className="text-slate-500">
                        <span className="font-semibold text-slate-700">Specs:</span>{' '}
                        {inq.requirement}
                      </p>
                    )}
                  </div>
                )}

                {inq.status === 'closed-lost' && inq.closedReason && (
                  <p className="text-xs text-rose-600">
                    Lost reason: {inq.closedReason}
                  </p>
                )}

                <div className="flex flex-wrap items-center gap-2 border-t border-slate-100 pt-2.5">
                  {!inq.linkedOrderId ? (
                    <button
                      type="button"
                      onClick={() => handleConvertToOrder(inq)}
                      className="btn-primary flex-1 text-xs"
                    >
                      <ArrowRightCircle className="h-4 w-4" />
                      Convert to Order
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => navigate('/orders')}
                      className="btn-secondary flex-1 text-xs text-emerald-700"
                    >
                      Linked to Order
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => openEdit(inq)}
                    aria-label="Edit inquiry"
                    className="btn-secondary px-3"
                  >
                    <Edit3 className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(inq)}
                    aria-label="Delete inquiry"
                    className="btn-secondary px-3 text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          {/* Desktop Table */}
          <div className="hidden overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm md:block">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Client</th>
                  <th className="px-4 py-3">Event</th>
                  <th className="px-4 py-3">Date</th>
                  <th className="px-4 py-3">Est. Budget</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filtered.map((inq) => (
                  <tr key={inq.id}>
                    <td className="px-4 py-3">
                      <p className="font-semibold text-slate-900">{inq.clientName}</p>
                      <p className="text-xs text-slate-500">{inq.phone}</p>
                    </td>
                    <td className="px-4 py-3 text-slate-700">{inq.eventType}</td>
                    <td className="px-4 py-3 text-slate-600">{formatDate(inq.eventDate)}</td>
                    <td className="px-4 py-3 font-medium text-slate-800">
                      {inq.estimatedBudget ? formatINR(inq.estimatedBudget) : '—'}
                    </td>
                    <td className="px-4 py-3">
                      <InquiryStatusBadge status={inq.status} />
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-2">
                        {!inq.linkedOrderId ? (
                          <button
                            type="button"
                            onClick={() => handleConvertToOrder(inq)}
                            className="btn-primary px-3 text-xs"
                          >
                            Convert to Order
                          </button>
                        ) : (
                          <span className="text-xs font-medium text-emerald-700">
                            Order Linked
                          </span>
                        )}
                        <button
                          type="button"
                          onClick={() => openEdit(inq)}
                          className="btn-secondary px-3 text-xs"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setDeleteTarget(inq)}
                          className="btn-secondary px-2.5 text-red-600"
                          aria-label="Delete inquiry"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {/* Full-screen on mobile Add/Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 md:p-4">
          <div className="flex h-full w-full flex-col bg-white md:h-auto md:max-h-[90vh] md:max-w-lg md:rounded-2xl md:shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
              <h2 className="text-base font-bold text-slate-900">
                {editingId ? 'Edit Inquiry' : 'New Inquiry'}
              </h2>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                aria-label="Close"
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-500 active:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSave} className="flex-1 space-y-4 overflow-y-auto p-4">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Client Name *
                </label>
                <input
                  type="text"
                  required
                  value={form.clientName}
                  onChange={(e) => setForm({ ...form, clientName: e.target.value })}
                  placeholder="e.g. Aarav & Meera"
                  className="input-field"
                />
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Phone *
                  </label>
                  <input
                    type="tel"
                    required
                    value={form.phone}
                    onChange={(e) => setForm({ ...form, phone: e.target.value })}
                    placeholder="+91 98765 43210"
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Event Type *
                  </label>
                  <select
                    value={form.eventType}
                    onChange={(e) => setForm({ ...form, eventType: e.target.value })}
                    className="input-field"
                  >
                    {EVENT_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Event Date
                  </label>
                  <input
                    type="date"
                    value={form.eventDate}
                    onChange={(e) => setForm({ ...form, eventDate: e.target.value })}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Estimated Budget (₹)
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    min="0"
                    step="any"
                    value={form.estimatedBudget}
                    onChange={(e) => setForm({ ...form, estimatedBudget: e.target.value })}
                    placeholder="50000"
                    className="input-field"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Description (what client wants)
                </label>
                <textarea
                  rows={2}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  placeholder="2-day wedding coverage, candid + traditional..."
                  className="input-field py-2.5"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Requirements (crew, drone, album, timeline)
                </label>
                <textarea
                  rows={2}
                  value={form.requirement}
                  onChange={(e) => setForm({ ...form, requirement: e.target.value })}
                  placeholder="2 photographers, 1 cinematographer, drone, 40-sheet album"
                  className="input-field py-2.5"
                />
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Lead Source
                  </label>
                  <input
                    type="text"
                    value={form.source}
                    onChange={(e) => setForm({ ...form, source: e.target.value })}
                    placeholder="Instagram, Referral, Google..."
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Status
                  </label>
                  <select
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    className="input-field"
                  >
                    {INQUIRY_STATUSES.map((s) => (
                      <option key={s.value} value={s.value}>
                        {s.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {form.status === 'closed-lost' && (
                <div>
                  <label className="mb-1 block text-xs font-semibold text-rose-700">
                    Reason for Closing Lost
                  </label>
                  <input
                    type="text"
                    value={form.closedReason}
                    onChange={(e) => setForm({ ...form, closedReason: e.target.value })}
                    placeholder="Budget mismatch, date unavailable..."
                    className="input-field"
                  />
                </div>
              )}

              <div className="flex gap-2.5 border-t border-slate-100 pt-3">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="btn-secondary flex-1"
                >
                  Cancel
                </button>
                <button type="submit" disabled={saving} className="btn-primary flex-1">
                  {saving ? 'Saving...' : 'Save Inquiry'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Inquiry"
        message={`Delete inquiry for "${deleteTarget?.clientName}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
