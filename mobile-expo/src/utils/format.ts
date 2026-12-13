import { BookedSlot, BookingQuote } from '../types/models';

const MS_PER_HOUR = 60 * 60 * 1000;
const MS_PER_DAY = 24 * MS_PER_HOUR;

export function formatInr(amount: number): string {
  const neg = amount < 0;
  const abs = Math.abs(amount);
  const whole = Math.floor(abs + 1e-6);
  const paise = Math.round((abs - whole) * 100);
  const finalWhole = paise === 100 ? whole + 1 : whole;
  const finalPaise = paise === 100 ? 0 : paise;

  const s = String(finalWhole);
  let grouped = s;
  if (s.length > 3) {
    const last3 = s.slice(-3);
    let rest = s.slice(0, -3);
    const parts: string[] = [];
    while (rest.length > 2) {
      parts.unshift(rest.slice(-2));
      rest = rest.slice(0, -2);
    }
    if (rest.length > 0) parts.unshift(rest);
    grouped = `${parts.join(',')},${last3}`;
  }
  const formatted = finalPaise > 0
    ? `₹${grouped}.${String(finalPaise).padStart(2, '0')}`
    : `₹${grouped}`;
  return neg ? `-${formatted}` : formatted;
}

export function formatDateIST(ms: number): string {
  const ist = new Date(ms + 5.5 * MS_PER_HOUR);
  const dd = String(ist.getUTCDate()).padStart(2, '0');
  const mm = String(ist.getUTCMonth() + 1).padStart(2, '0');
  const yyyy = ist.getUTCFullYear();
  return `${dd}/${mm}/${yyyy}`;
}

export function formatDateTimeIST(ms: number): string {
  const ist = new Date(ms + 5.5 * MS_PER_HOUR);
  const hh = String(ist.getUTCHours()).padStart(2, '0');
  const min = String(ist.getUTCMinutes()).padStart(2, '0');
  return `${formatDateIST(ms)} ${hh}:${min} IST`;
}

export function isValidIndianPin(pin: string): boolean {
  return /^[1-9][0-9]{5}$/.test(pin.trim());
}

export function calculateQuote(
  dailyRate: number,
  securityDeposit: number,
  days: number,
  taxRate = 0.18,
  depositMultiplier = 1.0
): BookingQuote {
  const safeDays = Math.max(1, Math.min(60, days));
  const subtotal = Math.round(dailyRate * safeDays);
  const discountAmount = safeDays >= 7 ? Math.round(subtotal * 0.1) : 0;
  const taxable = subtotal - discountAmount;
  const taxAmount = Math.round(taxable * taxRate);
  const deposit = Math.round(securityDeposit * Math.max(0.5, depositMultiplier));
  const totalAmount = taxable + taxAmount + deposit;
  return {
    rentalDays: safeDays,
    dailyRate,
    subtotal,
    discountAmount,
    taxRate,
    taxAmount,
    securityDeposit: deposit,
    totalAmount,
  };
}

export function hasDateConflict(startA: number, endA: number, slots: BookedSlot[]): boolean {
  return slots.some(
    (s) =>
      ['pending', 'confirmed', 'active'].includes(s.status) &&
      startA < s.returnDateMs &&
      endA > s.pickupDateMs
  );
}
