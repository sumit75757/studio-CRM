const ORDER_STYLES = {
  pending: 'bg-amber-100 text-amber-800 border-amber-200',
  confirmed: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  cancelled: 'bg-slate-200 text-slate-600 border-slate-300',
};

const ORDER_LABELS = {
  pending: 'Pending',
  confirmed: 'Confirmed',
  cancelled: 'Cancelled',
};

const INQUIRY_STYLES = {
  open: 'bg-sky-100 text-sky-800 border-sky-200',
  'closed-won': 'bg-emerald-100 text-emerald-800 border-emerald-200',
  'closed-lost': 'bg-rose-100 text-rose-800 border-rose-200',
};

const INQUIRY_LABELS = {
  open: 'Open',
  'closed-won': 'Closed-Won',
  'closed-lost': 'Closed-Lost',
};

export function OrderStatusBadge({ status }) {
  const style = ORDER_STYLES[status] || ORDER_STYLES.pending;
  const label = ORDER_LABELS[status] || status;
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${style}`}
    >
      {label}
    </span>
  );
}

export function InquiryStatusBadge({ status }) {
  const style = INQUIRY_STYLES[status] || INQUIRY_STYLES.open;
  const label = INQUIRY_LABELS[status] || status;
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${style}`}
    >
      {label}
    </span>
  );
}
