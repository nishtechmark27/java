// Pure DriveRent domain pricing & state-machine module + unit tests (mirrored by Postgres RPCs)
const MS_PER_HOUR = 60 * 60 * 1000;
const MS_PER_DAY = 24 * MS_PER_HOUR;

function roundCurrency(value) {
  return Math.round((Number(value) + Number.EPSILON) * 100) / 100;
}

function calculateRentalDays(pickupMs, returnMs) {
  if (!Number.isFinite(pickupMs) || !Number.isFinite(returnMs)) throw new Error("Invalid timestamps.");
  if (returnMs <= pickupMs) throw new Error("Return date must be after pickup date.");
  const diffMs = returnMs - pickupMs;
  const wholeDays = Math.floor(diffMs / MS_PER_DAY);
  const remHours = (diffMs - wholeDays * MS_PER_DAY) / MS_PER_HOUR;
  if (wholeDays === 0) return 1;
  return remHours > 2 ? wholeDays + 1 : wholeDays;
}

function calculateQuote({
  dailyRate,
  vehicleSecurityDeposit,
  pickupMs,
  returnMs,
  taxRate = 0.18,
  weeklyDiscountPercent = 10,
  depositMultiplier = 1.0,
  maxRentalDays = 60
}) {
  if (!Number.isFinite(dailyRate) || dailyRate <= 0) throw new Error("Vehicle dailyRate must be > 0.");
  const rentalDays = calculateRentalDays(pickupMs, returnMs);
  if (rentalDays > maxRentalDays) throw new Error(`Maximum rental duration is ${maxRentalDays} days.`);

  const subtotal = roundCurrency(dailyRate * rentalDays);
  const discountRate = rentalDays >= 7 ? Math.max(0, weeklyDiscountPercent) / 100 : 0;
  const discountAmount = roundCurrency(subtotal * discountRate);
  const taxableAmount = roundCurrency(subtotal - discountAmount);
  const taxAmount = roundCurrency(taxableAmount * Math.max(0, taxRate));
  const securityDeposit = roundCurrency(vehicleSecurityDeposit * Math.max(0.5, depositMultiplier));
  const totalAmount = roundCurrency(taxableAmount + taxAmount + securityDeposit);

  return { rentalDays, dailyRate: roundCurrency(dailyRate), subtotal, discountAmount, taxRate, taxAmount, securityDeposit, totalAmount };
}

function datesOverlap(startA, endA, startB, endB) {
  return startA < endB && endA > startB;
}

function calculateCancellationFee({ nowMs, pickupMs, subtotal, discountAmount = 0, freeCancellationHours = 24, lateCancellationFeePercent = 20 }) {
  const hoursUntilPickup = (pickupMs - nowMs) / MS_PER_HOUR;
  if (hoursUntilPickup >= freeCancellationHours) {
    return { freeCancellation: true, cancellationFee: 0 };
  }
  const netRental = Math.max(0, subtotal - discountAmount);
  return { freeCancellation: false, cancellationFee: roundCurrency(netRental * (lateCancellationFeePercent / 100)) };
}

module.exports = { roundCurrency, calculateRentalDays, calculateQuote, datesOverlap, calculateCancellationFee };
