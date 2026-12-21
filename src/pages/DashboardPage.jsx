import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from 'recharts';
import {
  TrendingUp,
  Wallet,
  Receipt,
  Camera,
  Clock,
  AlertCircle,
} from 'lucide-react';
import { useCrmStore } from '../store/useCrmStore.js';
import { computeDashboardMetrics } from '../utils/calculations.js';
import { formatDate, formatINR } from '../utils/formatters.js';

export default function DashboardPage() {
  const inquiries = useCrmStore((s) => s.inquiries);
  const orders = useCrmStore((s) => s.orders);
  const accessories = useCrmStore((s) => s.accessories);

  const metrics = useMemo(
    () => computeDashboardMetrics({ inquiries, orders, accessories }),
    [inquiries, orders, accessories]
  );

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-xl font-bold text-slate-900">Studio Dashboard</h1>
        <p className="text-xs text-slate-500">
          Confirmed orders, inquiry pipeline & studio expenses
        </p>
      </div>

      {/* Financial Overview */}
      <section className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="card">
          <div className="flex items-center justify-between">
            <span className="text-xs font-medium text-slate-500">Total Income</span>
            <Wallet className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-1.5 text-2xl font-bold text-slate-900">
            {formatINR(metrics.financials.totalIncome)}
          </p>
          <p className="mt-0.5 text-[11px] text-slate-400">Confirmed orders only</p>
        </div>

        <div className="card">
          <div className="flex items-center justify-between">
            <span className="text-xs font-medium text-slate-500">Order Expenses</span>
            <Receipt className="h-4 w-4 text-amber-600" />
          </div>
          <p className="mt-1.5 text-2xl font-bold text-slate-900">
            {formatINR(metrics.financials.totalOrderExpenses)}
          </p>
          <p className="mt-0.5 text-[11px] text-slate-400">Crew, print & shoot costs</p>
        </div>

        <div className="card">
          <div className="flex items-center justify-between">
            <span className="text-xs font-medium text-slate-500">Accessories</span>
            <Camera className="h-4 w-4 text-sky-600" />
          </div>
          <p className="mt-1.5 text-2xl font-bold text-slate-900">
            {formatINR(metrics.financials.totalAccessoriesExpenses)}
          </p>
          <p className="mt-0.5 text-[11px] text-slate-400">Gear & studio purchases</p>
        </div>

        <div className="card border-brand-200 bg-brand-50/40">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-brand-800">Net Profit</span>
            <TrendingUp className="h-4 w-4 text-brand-700" />
          </div>
          <p
            className={`mt-1.5 text-2xl font-bold ${
              metrics.financials.netProfit >= 0 ? 'text-emerald-700' : 'text-rose-700'
            }`}
          >
            {formatINR(metrics.financials.netProfit)}
          </p>
          <p className="mt-0.5 text-[11px] text-slate-500">
            Income − Order Exp − Accessories
          </p>
        </div>
      </section>

      {/* Inquiries & Orders Status */}
      <section className="grid grid-cols-1 gap-3 md:grid-cols-2">
        <div className="card space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold text-slate-900">Inquiries Summary</h2>
            <Link to="/inquiries" className="text-xs font-semibold text-brand-700">
              View all
            </Link>
          </div>
          <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
            <div className="rounded-xl bg-sky-50 p-2.5">
              <p className="text-[11px] font-medium text-sky-700">Open</p>
              <p className="mt-0.5 text-lg font-bold text-sky-900">
                {metrics.inquiries.open}
              </p>
            </div>
            <div className="rounded-xl bg-emerald-50 p-2.5">
              <p className="text-[11px] font-medium text-emerald-700">Closed-Won</p>
              <p className="mt-0.5 text-lg font-bold text-emerald-900">
                {metrics.inquiries.won}
              </p>
            </div>
            <div className="rounded-xl bg-rose-50 p-2.5">
              <p className="text-[11px] font-medium text-rose-700">Closed-Lost</p>
              <p className="mt-0.5 text-lg font-bold text-rose-900">
                {metrics.inquiries.lost}
              </p>
            </div>
            <div className="rounded-xl bg-slate-100 p-2.5">
              <p className="text-[11px] font-medium text-slate-600">Conversion</p>
              <p className="mt-0.5 text-lg font-bold text-slate-900">
                {metrics.inquiries.conversionRate}%
              </p>
            </div>
          </div>
        </div>

        <div className="card space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold text-slate-900">Orders by Status</h2>
            <Link to="/orders" className="text-xs font-semibold text-brand-700">
              View all
            </Link>
          </div>
          <div className="grid grid-cols-3 gap-2.5">
            <div className="rounded-xl bg-amber-50 p-2.5">
              <p className="text-[11px] font-medium text-amber-700">Pending</p>
              <p className="mt-0.5 text-lg font-bold text-amber-900">
                {metrics.orders.pending}
              </p>
            </div>
            <div className="rounded-xl bg-emerald-50 p-2.5">
              <p className="text-[11px] font-medium text-emerald-700">Confirmed</p>
              <p className="mt-0.5 text-lg font-bold text-emerald-900">
                {metrics.orders.confirmed}
              </p>
            </div>
            <div className="rounded-xl bg-slate-100 p-2.5">
              <p className="text-[11px] font-medium text-slate-600">Cancelled</p>
              <p className="mt-0.5 text-lg font-bold text-slate-700">
                {metrics.orders.cancelled}
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Income vs Expenses Chart */}
      <section className="card">
        <h2 className="mb-3 text-sm font-bold text-slate-900">
          Income vs Expenses by Month
        </h2>
        {metrics.monthlyChartData.length === 0 ? (
          <div className="py-10 text-center text-xs text-slate-500">
            Add confirmed orders or accessory expenses to see monthly trends.
          </div>
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart
                data={metrics.monthlyChartData}
                margin={{ top: 8, right: 8, left: -12, bottom: 0 }}
              >
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="month" tick={{ fontSize: 11 }} />
                <YAxis
                  tick={{ fontSize: 11 }}
                  tickFormatter={(v) => (v >= 1000 ? `${Math.round(v / 1000)}k` : v)}
                />
                <Tooltip formatter={(val) => formatINR(val)} />
                <Legend wrapperStyle={{ fontSize: 12 }} />
                <Bar dataKey="income" name="Income" fill="#10b981" radius={[6, 6, 0, 0]} />
                <Bar
                  dataKey="expenses"
                  name="Expenses"
                  fill="#d87e42"
                  radius={[6, 6, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </section>

      {/* Pending Payments */}
      <section className="grid grid-cols-1 gap-3 md:grid-cols-2">
        {/* Client Balances */}
        <div className="card space-y-3">
          <div className="flex items-center gap-2">
            <Clock className="h-4 w-4 text-amber-600" />
            <h2 className="text-sm font-bold text-slate-900">
              Pending Client Balances ({metrics.pendingClientPayments.length})
            </h2>
          </div>
          {metrics.pendingClientPayments.length === 0 ? (
            <p className="text-xs text-slate-500">
              All confirmed orders are fully paid.
            </p>
          ) : (
            <div className="space-y-2">
              {metrics.pendingClientPayments.map((item) => (
                <Link
                  key={item.orderId}
                  to="/orders"
                  className="flex min-h-[44px] items-center justify-between rounded-xl border border-slate-100 bg-slate-50 px-3 py-2 active:bg-slate-100"
                >
                  <div>
                    <p className="text-sm font-semibold text-slate-900">
                      {item.clientName}
                    </p>
                    <p className="text-xs text-slate-500">
                      {formatDate(item.eventDate)}
                    </p>
                  </div>
                  <div className="text-right">
                    <p className="text-sm font-bold text-amber-700">
                      {formatINR(item.balanceDue)}
                    </p>
                    <p className="text-[11px] text-slate-400">
                      of {formatINR(item.totalOrderAmount)}
                    </p>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>

        {/* Pending Crew / Vendor Payouts */}
        <div className="card space-y-3">
          <div className="flex items-center gap-2">
            <AlertCircle className="h-4 w-4 text-rose-600" />
            <h2 className="text-sm font-bold text-slate-900">
              Pending Expense Payouts ({metrics.pendingExpensePayments.length})
            </h2>
          </div>
          {metrics.pendingExpensePayments.length === 0 ? (
            <p className="text-xs text-slate-500">
              No pending vendor/crew payouts on confirmed orders.
            </p>
          ) : (
            <div className="space-y-2">
              {metrics.pendingExpensePayments.map((item) => (
                <Link
                  key={`${item.orderId}-${item.expenseIndex}`}
                  to="/orders"
                  className="flex min-h-[44px] items-center justify-between rounded-xl border border-slate-100 bg-slate-50 px-3 py-2 active:bg-slate-100"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-900">
                      {item.paidTo || item.label || item.category}
                    </p>
                    <p className="truncate text-xs text-slate-500">
                      {item.clientName} • {item.category}
                    </p>
                  </div>
                  <p className="shrink-0 text-sm font-bold text-rose-700">
                    {formatINR(item.amount)}
                  </p>
                </Link>
              ))}
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
