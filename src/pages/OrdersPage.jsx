import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  Plus,
  Search,
  Calendar,
  Edit3,
  Trash2,
  X,
  Eye,
  PlusCircle,
} from 'lucide-react';
import { useCrmStore } from '../store/useCrmStore.js';
import {
  EVENT_TYPES,
  EXPENSE_CATEGORIES,
  ORDER_STATUSES,
} from '../constants/enums.js';
import { calculateOrderTotals } from '../utils/calculations.js';
import { formatDate, formatINR, todayInputDate } from '../utils/formatters.js';
import { OrderStatusBadge } from '../components/StatusBadge.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';

const EMPTY_EXPENSE = {
  category: 'Photographer',
  label: '',
  amount: '',
  paidTo: '',
  paidBy: 'Studio Owner',
  paymentStatus: 'pending',
  notes: '',
};

const EMPTY_ORDER = {
  linkedInquiryId: '',
  clientName: '',
  eventType: 'Wedding',
  eventDate: todayInputDate(),
  orderStatus: 'pending',
  totalOrderAmount: '',
  amountReceived: '',
  expenses: [],
  notes: '',
};

export default function OrdersPage() {
  const location = useLocation();
  const navigate = useNavigate();

  const orders = useCrmStore((s) => s.orders);
  const addOrder = useCrmStore((s) => s.addOrder);
  const updateOrder = useCrmStore((s) => s.updateOrder);
  const deleteOrder = useCrmStore((s) => s.deleteOrder);

  const initialConvert = location.state?.convertInquiry;
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [formOpen, setFormOpen] = useState(() => Boolean(initialConvert));
  const [editingId, setEditingId] = useState(null);
  const [originalStatus, setOriginalStatus] = useState(null);
  const [form, setForm] = useState(() =>
    initialConvert
      ? {
          ...EMPTY_ORDER,
          linkedInquiryId: initialConvert.id || '',
          clientName: initialConvert.clientName || '',
          eventType: initialConvert.eventType || 'Wedding',
          eventDate: initialConvert.eventDate || todayInputDate(),
          orderStatus: 'pending',
        }
      : EMPTY_ORDER
  );
  const [saving, setSaving] = useState(false);

  const [detailOrder, setDetailOrder] = useState(null);
  const [cancelConfirmOpen, setCancelConfirmOpen] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);

  // Clear router state after consuming convertInquiry
  useEffect(() => {
    if (location.state?.convertInquiry) {
      navigate(location.pathname, { replace: true, state: {} });
    }
  }, [location.state, location.pathname, navigate]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return orders.filter((ord) => {
      if (statusFilter !== 'all' && ord.orderStatus !== statusFilter) return false;
      if (q && !(ord.clientName || '').toLowerCase().includes(q)) return false;
      return true;
    });
  }, [orders, search, statusFilter]);

  const liveTotals = useMemo(
    () =>
      calculateOrderTotals(
        form.totalOrderAmount,
        form.amountReceived,
        form.expenses
      ),
    [form.totalOrderAmount, form.amountReceived, form.expenses]
  );

  const openNew = () => {
    setEditingId(null);
    setOriginalStatus(null);
    setForm(EMPTY_ORDER);
    setFormOpen(true);
  };

  const openEdit = (ord) => {
    setEditingId(ord.id);
    setOriginalStatus(ord.orderStatus);
    setForm({
      linkedInquiryId: ord.linkedInquiryId || '',
      clientName: ord.clientName || '',
      eventType: ord.eventType || 'Wedding',
      eventDate: ord.eventDate || '',
      orderStatus: ord.orderStatus || 'pending',
      totalOrderAmount:
        ord.totalOrderAmount !== undefined ? String(ord.totalOrderAmount) : '',
      amountReceived:
        ord.amountReceived !== undefined ? String(ord.amountReceived) : '',
      expenses: (ord.expenses || []).map((e) => ({
        category: e.category || 'Other',
        label: e.label || '',
        amount: e.amount !== undefined ? String(e.amount) : '',
        paidTo: e.paidTo || '',
        paidBy: e.paidBy || 'Studio Owner',
        paymentStatus: e.paymentStatus || 'pending',
        notes: e.notes || '',
      })),
      notes: ord.notes || '',
    });
    setFormOpen(true);
  };

  const addExpenseRow = () => {
    setForm((prev) => ({
      ...prev,
      expenses: [...prev.expenses, { ...EMPTY_EXPENSE }],
    }));
  };

  const updateExpenseRow = (index, field, value) => {
    setForm((prev) => {
      const next = [...prev.expenses];
      next[index] = { ...next[index], [field]: value };
      return { ...prev, expenses: next };
    });
  };

  const removeExpenseRow = (index) => {
    setForm((prev) => ({
      ...prev,
      expenses: prev.expenses.filter((_, i) => i !== index),
    }));
  };

  const persistOrder = async () => {
    setSaving(true);
    try {
      if (editingId) {
        await updateOrder(editingId, form);
      } else {
        await addOrder(form);
      }
      setFormOpen(false);
    } finally {
      setSaving(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (form.orderStatus === 'cancelled' && originalStatus !== 'cancelled') {
      setCancelConfirmOpen(true);
      return;
    }
    await persistOrder();
  };

  const confirmCancelOrderSave = async () => {
    setCancelConfirmOpen(false);
    await persistOrder();
  };

  const toggleExpenseStatusInDetail = async (order, expenseIdx) => {
    const updatedExpenses = (order.expenses || []).map((exp, idx) =>
      idx === expenseIdx
        ? {
            ...exp,
            paymentStatus: exp.paymentStatus === 'paid' ? 'pending' : 'paid',
          }
        : exp
    );
    await updateOrder(order.id, {
      ...order,
      expenses: updatedExpenses,
    });
    setDetailOrder((prev) =>
      prev && prev.id === order.id ? { ...prev, expenses: updatedExpenses } : prev
    );
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    await deleteOrder(deleteTarget.id);
    setDeleteTarget(null);
  };

  return (
    <div className="space-y-4">
      {/* Header */}
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Orders & Income</h1>
          <p className="text-xs text-slate-500">
            {orders.filter((o) => o.orderStatus === 'confirmed').length} confirmed •{' '}
            {orders.filter((o) => o.orderStatus === 'pending').length} pending
          </p>
        </div>
        <button type="button" onClick={openNew} className="btn-primary">
          <Plus className="h-4 w-4" />
          <span>New Order</span>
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
          {[{ value: 'all', label: 'All' }, ...ORDER_STATUSES].map((s) => (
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

      {/* Orders List */}
      {filtered.length === 0 ? (
        <div className="card py-10 text-center">
          <p className="text-sm font-medium text-slate-700">No orders found</p>
          <p className="mt-1 text-xs text-slate-500">
            Create an order or convert an inquiry to get started.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
          {filtered.map((ord) => {
            const isCancelled = ord.orderStatus === 'cancelled';
            return (
              <div
                key={ord.id}
                className={`card space-y-3 ${
                  isCancelled ? 'bg-slate-100/80 opacity-65' : ''
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3
                      className={`text-base font-bold ${
                        isCancelled ? 'text-slate-500 line-through' : 'text-slate-900'
                      }`}
                    >
                      {ord.clientName}
                    </h3>
                    <p className="inline-flex items-center gap-1.5 text-xs text-slate-500">
                      <span>{ord.eventType}</span>
                      <span>•</span>
                      <Calendar className="h-3.5 w-3.5" />
                      <span>{formatDate(ord.eventDate)}</span>
                    </p>
                  </div>
                  <OrderStatusBadge status={ord.orderStatus} />
                </div>

                <div className="grid grid-cols-2 gap-2 rounded-xl bg-slate-50 p-3 text-xs">
                  <div>
                    <p className="text-slate-500">Order Total</p>
                    <p className="font-bold text-slate-900">
                      {formatINR(ord.totalOrderAmount)}
                    </p>
                  </div>
                  <div>
                    <p className="text-slate-500">Expenses</p>
                    <p className="font-bold text-slate-900">
                      {formatINR(ord.totalExpenses)}
                    </p>
                  </div>
                  <div>
                    <p className="text-slate-500">Net Profit</p>
                    <p
                      className={`font-bold ${
                        (ord.netProfit || 0) >= 0 ? 'text-emerald-700' : 'text-rose-600'
                      }`}
                    >
                      {formatINR(ord.netProfit)}
                    </p>
                  </div>
                  <div>
                    <p className="text-slate-500">Balance Due</p>
                    <p
                      className={`font-bold ${
                        (ord.balanceDue || 0) > 0 ? 'text-amber-700' : 'text-slate-700'
                      }`}
                    >
                      {formatINR(ord.balanceDue)}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 border-t border-slate-100 pt-2">
                  <button
                    type="button"
                    onClick={() => setDetailOrder(ord)}
                    className="btn-secondary flex-1 text-xs"
                  >
                    <Eye className="h-4 w-4" />
                    Details ({(ord.expenses || []).length} exp)
                  </button>
                  <button
                    type="button"
                    onClick={() => openEdit(ord)}
                    aria-label="Edit order"
                    className="btn-secondary px-3"
                  >
                    <Edit3 className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(ord)}
                    aria-label="Delete order"
                    className="btn-secondary px-3 text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Add/Edit Order Modal (Full-screen on mobile) */}
      {formOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 md:p-4">
          <div className="flex h-full w-full flex-col bg-white md:h-auto md:max-h-[92vh] md:max-w-2xl md:rounded-2xl md:shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
              <h2 className="text-base font-bold text-slate-900">
                {editingId ? 'Edit Order' : 'New Order'}
              </h2>
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                aria-label="Close"
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-500 active:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="flex-1 space-y-4 overflow-y-auto p-4">
              {/* Live Calculation Banner */}
              <div className="rounded-xl border border-brand-200 bg-brand-50 px-3.5 py-2.5 text-xs font-semibold text-brand-900">
                Total: {formatINR(liveTotals.totalOrderAmount)} → Expenses:{' '}
                {formatINR(liveTotals.totalExpenses)} → Net profit:{' '}
                <span
                  className={
                    liveTotals.netProfit >= 0 ? 'text-emerald-700' : 'text-rose-700'
                  }
                >
                  {formatINR(liveTotals.netProfit)}
                </span>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Client Name *
                  </label>
                  <input
                    type="text"
                    required
                    value={form.clientName}
                    onChange={(e) => setForm({ ...form, clientName: e.target.value })}
                    placeholder="Client name"
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Order Status *
                  </label>
                  <select
                    value={form.orderStatus}
                    onChange={(e) => setForm({ ...form, orderStatus: e.target.value })}
                    className="input-field"
                  >
                    {ORDER_STATUSES.map((s) => (
                      <option key={s.value} value={s.value}>
                        {s.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Event Type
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
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Total Order Amount (₹) *
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    min="0"
                    step="any"
                    required
                    value={form.totalOrderAmount}
                    onChange={(e) =>
                      setForm({ ...form, totalOrderAmount: e.target.value })
                    }
                    placeholder="50000"
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Amount Received (₹)
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    min="0"
                    step="any"
                    value={form.amountReceived}
                    onChange={(e) =>
                      setForm({ ...form, amountReceived: e.target.value })
                    }
                    placeholder="20000"
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Balance Due (Auto)
                  </label>
                  <div className="flex min-h-[44px] items-center rounded-xl border border-slate-200 bg-slate-100 px-3.5 text-sm font-bold text-slate-800">
                    {formatINR(liveTotals.balanceDue)}
                  </div>
                </div>
              </div>

              {/* Expenses Section */}
              <div className="space-y-3 rounded-2xl border border-slate-200 bg-slate-50 p-3.5">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-sm font-bold text-slate-900">
                      Order Expenses ({form.expenses.length})
                    </h3>
                    <p className="text-xs text-slate-500">
                      Total: {formatINR(liveTotals.totalExpenses)}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={addExpenseRow}
                    className="btn-secondary text-xs"
                  >
                    <PlusCircle className="h-4 w-4 text-brand-600" />
                    Add expense
                  </button>
                </div>

                {form.expenses.length === 0 ? (
                  <p className="text-xs text-slate-500">
                    No expenses added yet. Tap &ldquo;Add expense&rdquo; for crew, editor,
                    or print costs.
                  </p>
                ) : (
                  <div className="space-y-3">
                    {form.expenses.map((exp, idx) => (
                      <div
                        key={idx}
                        className="space-y-2.5 rounded-xl border border-slate-200 bg-white p-3"
                      >
                        <div className="flex items-center justify-between">
                          <span className="text-xs font-bold text-slate-500">
                            Expense #{idx + 1}
                          </span>
                          <button
                            type="button"
                            onClick={() => removeExpenseRow(idx)}
                            className="flex min-h-[36px] items-center gap-1 rounded-lg px-2 text-xs font-medium text-red-600 active:bg-red-50"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                            Remove
                          </button>
                        </div>

                        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                          <select
                            value={exp.category}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'category', e.target.value)
                            }
                            className="input-field"
                          >
                            {EXPENSE_CATEGORIES.map((c) => (
                              <option key={c} value={c}>
                                {c}
                              </option>
                            ))}
                          </select>
                          <input
                            type="text"
                            value={exp.label}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'label', e.target.value)
                            }
                            placeholder="Label (e.g. Lead photographer)"
                            className="input-field"
                          />
                        </div>

                        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
                          <input
                            type="number"
                            inputMode="decimal"
                            min="0"
                            step="any"
                            value={exp.amount}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'amount', e.target.value)
                            }
                            placeholder="Amount ₹"
                            className="input-field"
                          />
                          <input
                            type="text"
                            value={exp.paidTo}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'paidTo', e.target.value)
                            }
                            placeholder="Paid to (name)"
                            className="input-field"
                          />
                          <select
                            value={exp.paymentStatus}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'paymentStatus', e.target.value)
                            }
                            className="input-field"
                          >
                            <option value="pending">Pending</option>
                            <option value="paid">Paid</option>
                          </select>
                        </div>

                        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                          <input
                            type="text"
                            value={exp.paidBy}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'paidBy', e.target.value)
                            }
                            placeholder="Paid by (default: Studio Owner)"
                            className="input-field"
                          />
                          <input
                            type="text"
                            value={exp.notes}
                            onChange={(e) =>
                              updateExpenseRow(idx, 'notes', e.target.value)
                            }
                            placeholder="Notes (optional)"
                            className="input-field"
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Order Notes
                </label>
                <textarea
                  rows={2}
                  value={form.notes}
                  onChange={(e) => setForm({ ...form, notes: e.target.value })}
                  placeholder="Deliverables, album specs, payment milestones..."
                  className="input-field py-2.5"
                />
              </div>

              <div className="flex gap-2.5 border-t border-slate-100 pt-3">
                <button
                  type="button"
                  onClick={() => setFormOpen(false)}
                  className="btn-secondary flex-1"
                >
                  Cancel
                </button>
                <button type="submit" disabled={saving} className="btn-primary flex-1">
                  {saving ? 'Saving...' : 'Save Order'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Order Detail Modal */}
      {detailOrder && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 md:p-4">
          <div className="flex h-full w-full flex-col bg-white md:h-auto md:max-h-[90vh] md:max-w-xl md:rounded-2xl md:shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
              <div>
                <h2 className="text-base font-bold text-slate-900">
                  {detailOrder.clientName}
                </h2>
                <p className="text-xs text-slate-500">
                  {detailOrder.eventType} • {formatDate(detailOrder.eventDate)}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setDetailOrder(null)}
                aria-label="Close"
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-500 active:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-4 overflow-y-auto p-4">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-500">Order Status</span>
                <OrderStatusBadge status={detailOrder.orderStatus} />
              </div>

              <div className="grid grid-cols-2 gap-3 rounded-2xl bg-slate-50 p-3.5 text-sm">
                <div>
                  <p className="text-xs text-slate-500">Order Total</p>
                  <p className="font-bold text-slate-900">
                    {formatINR(detailOrder.totalOrderAmount)}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-slate-500">Received</p>
                  <p className="font-bold text-slate-900">
                    {formatINR(detailOrder.amountReceived)}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-slate-500">Balance Due</p>
                  <p className="font-bold text-amber-700">
                    {formatINR(detailOrder.balanceDue)}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-slate-500">Net Profit</p>
                  <p className="font-bold text-emerald-700">
                    {formatINR(detailOrder.netProfit)}
                  </p>
                </div>
              </div>

              <div className="space-y-2.5">
                <h3 className="text-sm font-bold text-slate-900">
                  Expense Breakdown ({formatINR(detailOrder.totalExpenses)})
                </h3>
                {(detailOrder.expenses || []).length === 0 ? (
                  <p className="text-xs text-slate-500">No expenses recorded.</p>
                ) : (
                  (detailOrder.expenses || []).map((exp, idx) => (
                    <div
                      key={idx}
                      className="flex items-center justify-between gap-3 rounded-xl border border-slate-200 p-3"
                    >
                      <div className="min-w-0">
                        <p className="text-sm font-semibold text-slate-900">
                          {exp.label || exp.category}
                        </p>
                        <p className="text-xs text-slate-500">
                          {exp.category} • Paid to: {exp.paidTo || '—'} • By:{' '}
                          {exp.paidBy || 'Studio Owner'}
                        </p>
                        {exp.notes && (
                          <p className="mt-0.5 text-xs text-slate-400">{exp.notes}</p>
                        )}
                      </div>
                      <div className="shrink-0 text-right">
                        <p className="text-sm font-bold text-slate-900">
                          {formatINR(exp.amount)}
                        </p>
                        <button
                          type="button"
                          onClick={() => toggleExpenseStatusInDetail(detailOrder, idx)}
                          className={`mt-1 min-h-[32px] rounded-full px-2.5 text-[11px] font-semibold ${
                            exp.paymentStatus === 'paid'
                              ? 'bg-emerald-100 text-emerald-800'
                              : 'bg-amber-100 text-amber-800'
                          }`}
                        >
                          {exp.paymentStatus === 'paid' ? 'Paid' : 'Pending'}
                        </button>
                      </div>
                    </div>
                  ))
                )}
              </div>

              {detailOrder.notes && (
                <div className="rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
                  <span className="font-semibold text-slate-800">Notes: </span>
                  {detailOrder.notes}
                </div>
              )}
            </div>

            <div className="flex gap-2.5 border-t border-slate-200 p-4">
              <button
                type="button"
                onClick={() => {
                  const target = detailOrder;
                  setDetailOrder(null);
                  openEdit(target);
                }}
                className="btn-primary flex-1"
              >
                <Edit3 className="h-4 w-4" />
                Edit Order
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Cancel Order Confirmation */}
      <ConfirmDialog
        open={cancelConfirmOpen}
        title="Cancel Order?"
        message="Are you sure you want to cancel this order? This will remove it from income totals."
        confirmLabel="Yes, Cancel Order"
        cancelLabel="Keep Editing"
        onConfirm={confirmCancelOrderSave}
        onCancel={() => setCancelConfirmOpen(false)}
      />

      {/* Delete Order Confirmation */}
      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Order"
        message={`Delete order for "${deleteTarget?.clientName}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
