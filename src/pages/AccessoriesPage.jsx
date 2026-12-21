import { useMemo, useState } from 'react';
import { Plus, Calendar, Edit3, Trash2, X } from 'lucide-react';
import { useCrmStore } from '../store/useCrmStore.js';
import { ACCESSORY_CATEGORIES } from '../constants/enums.js';
import { computeAccessoryTotals } from '../utils/calculations.js';
import { formatDate, formatINR, todayInputDate } from '../utils/formatters.js';
import ConfirmDialog from '../components/ConfirmDialog.jsx';

const EMPTY_ACCESSORY = {
  item: '',
  category: 'Camera Gear',
  amount: '',
  vendor: '',
  purchaseDate: todayInputDate(),
  notes: '',
};

export default function AccessoriesPage() {
  const accessories = useCrmStore((s) => s.accessories);
  const addAccessory = useCrmStore((s) => s.addAccessory);
  const updateAccessory = useCrmStore((s) => s.updateAccessory);
  const deleteAccessory = useCrmStore((s) => s.deleteAccessory);

  const [categoryFilter, setCategoryFilter] = useState('all');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_ACCESSORY);
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const totals = useMemo(() => computeAccessoryTotals(accessories), [accessories]);

  const filtered = useMemo(() => {
    if (categoryFilter === 'all') return accessories;
    return accessories.filter((a) => a.category === categoryFilter);
  }, [accessories, categoryFilter]);

  const openNew = () => {
    setEditingId(null);
    setForm(EMPTY_ACCESSORY);
    setModalOpen(true);
  };

  const openEdit = (acc) => {
    setEditingId(acc.id);
    setForm({
      item: acc.item || '',
      category: acc.category || 'Camera Gear',
      amount: acc.amount !== undefined ? String(acc.amount) : '',
      vendor: acc.vendor || '',
      purchaseDate: acc.purchaseDate || '',
      notes: acc.notes || '',
    });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editingId) {
        await updateAccessory(editingId, form);
      } else {
        await addAccessory(form);
      }
      setModalOpen(false);
    } finally {
      setSaving(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    await deleteAccessory(deleteTarget.id);
    setDeleteTarget(null);
  };

  return (
    <div className="space-y-4">
      {/* Header */}
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Accessories & Gear</h1>
          <p className="text-xs text-slate-500">
            Studio equipment expenses (separate from orders)
          </p>
        </div>
        <button type="button" onClick={openNew} className="btn-primary">
          <Plus className="h-4 w-4" />
          <span>Add Expense</span>
        </button>
      </div>

      {/* Running Totals */}
      <div className="grid grid-cols-3 gap-2.5">
        <div className="card p-3">
          <p className="text-[11px] font-medium text-slate-500">This Month</p>
          <p className="mt-1 text-base font-bold text-slate-900 sm:text-lg">
            {formatINR(totals.thisMonth)}
          </p>
        </div>
        <div className="card p-3">
          <p className="text-[11px] font-medium text-slate-500">This Year</p>
          <p className="mt-1 text-base font-bold text-slate-900 sm:text-lg">
            {formatINR(totals.thisYear)}
          </p>
        </div>
        <div className="card p-3">
          <p className="text-[11px] font-medium text-slate-500">All Time</p>
          <p className="mt-1 text-base font-bold text-brand-700 sm:text-lg">
            {formatINR(totals.allTime)}
          </p>
        </div>
      </div>

      {/* Category Filter */}
      <div className="flex gap-1.5 overflow-x-auto pb-1">
        {['all', ...ACCESSORY_CATEGORIES].map((cat) => (
          <button
            key={cat}
            type="button"
            onClick={() => setCategoryFilter(cat)}
            className={`min-h-[44px] shrink-0 rounded-xl px-3.5 text-xs font-semibold transition-colors ${
              categoryFilter === cat
                ? 'bg-slate-900 text-white'
                : 'border border-slate-200 bg-white text-slate-600 active:bg-slate-100'
            }`}
          >
            {cat === 'all' ? 'All Categories' : cat}
          </button>
        ))}
      </div>

      {/* List */}
      {filtered.length === 0 ? (
        <div className="card py-10 text-center">
          <p className="text-sm font-medium text-slate-700">No accessory expenses yet</p>
          <p className="mt-1 text-xs text-slate-500">
            Track lenses, lights, backdrops, and storage purchases here.
          </p>
        </div>
      ) : (
        <div className="space-y-3 md:grid md:grid-cols-2 md:gap-3 md:space-y-0">
          {filtered.map((acc) => (
            <div key={acc.id} className="card flex items-start justify-between gap-3">
              <div className="min-w-0 space-y-1">
                <span className="inline-block rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                  {acc.category}
                </span>
                <h3 className="text-base font-bold text-slate-900">{acc.item}</h3>
                <p className="inline-flex items-center gap-1.5 text-xs text-slate-500">
                  <Calendar className="h-3.5 w-3.5" />
                  <span>{formatDate(acc.purchaseDate)}</span>
                  {acc.vendor && <span>• {acc.vendor}</span>}
                </p>
                {acc.notes && <p className="text-xs text-slate-500">{acc.notes}</p>}
              </div>

              <div className="flex shrink-0 flex-col items-end gap-2">
                <p className="text-base font-bold text-slate-900">
                  {formatINR(acc.amount)}
                </p>
                <div className="flex gap-1.5">
                  <button
                    type="button"
                    onClick={() => openEdit(acc)}
                    aria-label="Edit accessory"
                    className="btn-secondary px-2.5"
                  >
                    <Edit3 className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(acc)}
                    aria-label="Delete accessory"
                    className="btn-secondary px-2.5 text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Add/Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 md:p-4">
          <div className="flex h-full w-full flex-col bg-white md:h-auto md:max-h-[90vh] md:max-w-lg md:rounded-2xl md:shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
              <h2 className="text-base font-bold text-slate-900">
                {editingId ? 'Edit Accessory Expense' : 'Add Accessory Expense'}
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
                  Item Name *
                </label>
                <input
                  type="text"
                  required
                  value={form.item}
                  onChange={(e) => setForm({ ...form, item: e.target.value })}
                  placeholder="e.g. Godox AD200 Pro"
                  className="input-field"
                />
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Category *
                  </label>
                  <select
                    value={form.category}
                    onChange={(e) => setForm({ ...form, category: e.target.value })}
                    className="input-field"
                  >
                    {ACCESSORY_CATEGORIES.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Amount (₹) *
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    min="0"
                    step="any"
                    required
                    value={form.amount}
                    onChange={(e) => setForm({ ...form, amount: e.target.value })}
                    placeholder="24500"
                    className="input-field"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Purchase Date
                  </label>
                  <input
                    type="date"
                    value={form.purchaseDate}
                    onChange={(e) => setForm({ ...form, purchaseDate: e.target.value })}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Vendor (optional)
                  </label>
                  <input
                    type="text"
                    value={form.vendor}
                    onChange={(e) => setForm({ ...form, vendor: e.target.value })}
                    placeholder="Amazon, Foto Circle..."
                    className="input-field"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Notes (optional)
                </label>
                <textarea
                  rows={2}
                  value={form.notes}
                  onChange={(e) => setForm({ ...form, notes: e.target.value })}
                  placeholder="Warranty, serial no..."
                  className="input-field py-2.5"
                />
              </div>

              <div className="flex gap-2.5 border-t border-slate-100 pt-3">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="btn-secondary flex-1"
                >
                  Cancel
                </button>
                <button type="submit" disabled={saving} className="btn-primary flex-1">
                  {saving ? 'Saving...' : 'Save Expense'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Accessory Expense"
        message={`Delete "${deleteTarget?.item}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
