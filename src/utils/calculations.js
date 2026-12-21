import { parseDate, toMonthKey, formatMonthLabel } from './formatters.js';

/**
 * Calculates order totals from raw numeric inputs and expense rows.
 */
export function calculateOrderTotals(totalOrderAmount, amountReceived, expenses = []) {
  const total = Number(totalOrderAmount) || 0;
  const received = Number(amountReceived) || 0;
  const totalExpenses = (expenses || []).reduce(
    (sum, exp) => sum + (Number(exp.amount) || 0),
    0
  );
  const balanceDue = total - received;
  const netProfit = total - totalExpenses;

  return {
    totalOrderAmount: total,
    amountReceived: received,
    balanceDue,
    totalExpenses,
    netProfit,
  };
}

/**
 * Aggregates dashboard metrics from inquiries, orders, and accessories.
 * Only orders with orderStatus === 'confirmed' count toward income & order expenses.
 */
export function computeDashboardMetrics({
  inquiries = [],
  orders = [],
  accessories = [],
}) {
  const openInquiries = inquiries.filter((i) => i.status === 'open').length;
  const wonInquiries = inquiries.filter((i) => i.status === 'closed-won').length;
  const lostInquiries = inquiries.filter((i) => i.status === 'closed-lost').length;
  const totalDecided = wonInquiries + lostInquiries;
  const conversionRate =
    totalDecided > 0 ? Math.round((wonInquiries / totalDecided) * 100) : 0;

  const pendingOrdersCount = orders.filter((o) => o.orderStatus === 'pending').length;
  const confirmedOrders = orders.filter((o) => o.orderStatus === 'confirmed');
  const cancelledOrdersCount = orders.filter((o) => o.orderStatus === 'cancelled').length;

  const totalIncome = confirmedOrders.reduce(
    (sum, o) => sum + (Number(o.totalOrderAmount) || 0),
    0
  );
  const totalOrderExpenses = confirmedOrders.reduce(
    (sum, o) => sum + (Number(o.totalExpenses) || 0),
    0
  );
  const totalAccessoriesExpenses = accessories.reduce(
    (sum, a) => sum + (Number(a.amount) || 0),
    0
  );
  const netProfit = totalIncome - totalOrderExpenses - totalAccessoriesExpenses;

  // Monthly Income vs Expenses (confirmed orders + accessories)
  const monthlyMap = new Map();
  const ensureMonth = (key) => {
    if (!monthlyMap.has(key)) {
      monthlyMap.set(key, {
        monthKey: key,
        month: formatMonthLabel(key),
        income: 0,
        expenses: 0,
      });
    }
    return monthlyMap.get(key);
  };

  confirmedOrders.forEach((order) => {
    const key = toMonthKey(order.eventDate || order.createdAt);
    if (!key) return;
    const entry = ensureMonth(key);
    entry.income += Number(order.totalOrderAmount) || 0;
    entry.expenses += Number(order.totalExpenses) || 0;
  });

  accessories.forEach((acc) => {
    const key = toMonthKey(acc.purchaseDate || acc.createdAt);
    if (!key) return;
    const entry = ensureMonth(key);
    entry.expenses += Number(acc.amount) || 0;
  });

  const monthlyChartData = Array.from(monthlyMap.values()).sort((a, b) =>
    a.monthKey.localeCompare(b.monthKey)
  );

  // Pending client balances (confirmed orders with balanceDue > 0)
  const pendingClientPayments = confirmedOrders
    .filter((o) => (Number(o.balanceDue) || 0) > 0)
    .map((o) => ({
      orderId: o.id,
      clientName: o.clientName,
      eventDate: o.eventDate,
      balanceDue: Number(o.balanceDue) || 0,
      totalOrderAmount: Number(o.totalOrderAmount) || 0,
    }));

  // Pending vendor/crew expense items on confirmed orders
  const pendingExpensePayments = [];
  confirmedOrders.forEach((order) => {
    (order.expenses || []).forEach((exp, index) => {
      if (exp.paymentStatus === 'pending') {
        pendingExpensePayments.push({
          orderId: order.id,
          expenseIndex: index,
          clientName: order.clientName,
          eventDate: order.eventDate,
          category: exp.category,
          label: exp.label,
          paidTo: exp.paidTo,
          amount: Number(exp.amount) || 0,
        });
      }
    });
  });

  return {
    inquiries: {
      open: openInquiries,
      won: wonInquiries,
      lost: lostInquiries,
      total: inquiries.length,
      conversionRate,
    },
    orders: {
      pending: pendingOrdersCount,
      confirmed: confirmedOrders.length,
      cancelled: cancelledOrdersCount,
    },
    financials: {
      totalIncome,
      totalOrderExpenses,
      totalAccessoriesExpenses,
      netProfit,
    },
    monthlyChartData,
    pendingClientPayments,
    pendingExpensePayments,
  };
}

/**
 * Computes this-month, this-year, and all-time totals for accessories.
 */
export function computeAccessoryTotals(accessories = [], now = new Date()) {
  const currentYear = now.getFullYear();
  const currentMonth = now.getMonth();

  return accessories.reduce(
    (acc, item) => {
      const amount = Number(item.amount) || 0;
      acc.allTime += amount;

      const d = parseDate(item.purchaseDate || item.createdAt);
      if (d && d.getFullYear() === currentYear) {
        acc.thisYear += amount;
        if (d.getMonth() === currentMonth) {
          acc.thisMonth += amount;
        }
      }
      return acc;
    },
    { thisMonth: 0, thisYear: 0, allTime: 0 }
  );
}
