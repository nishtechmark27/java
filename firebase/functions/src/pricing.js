/**
 * Pure domain logic for DriveRent booking quotes, overlap detection,
 * and cancellation fee calculations. Shared across Cloud Functions and unit tests.
 */

const MS_PER_HOUR = 60 * 60 * 1000;
const MS_PER_DAY = 24 * MS_PER_HOUR;

function roundCurrency(value) {
  return Math.round((Number(value) + Number.EPSILON) * 100) / 100;
}

/**
 * Computes rental duration in whole billable days (minimum 1 day).
 * Any partial day beyond 2 hours counts as an extra day.
 */
function calculateRentalDays(pickupMs, returnMs) {
  if (!Number.isFinite(pickupMs) || !Number.isFinite(returnMs)) {
    throw new Error("Invalid pickup or return timestamp.");
  }
  if (returnMs <= pickupMs) {
    throw new Error("Return date must be after pickup date.");
  }
  const diffMs = returnMs - pickupMs;
  const exactDays = diffMs / MS_PER_DAY;
  const wholeDays = Math.floor(exactDays);
  const remainderHours = (diffMs - wholeDays * MS_PER_DAY) / MS_PER_HOUR;
  if (wholeDays === 0) {
    return 1;
  }
  return remainderHours > 2 ? wholeDays + 1 : wholeDays;
}

/**
 * Calculates authoritative quote from vehicle rate & server settings.
 */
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
  if (!Number.isFinite(dailyRate) || dailyRate <= 0) {
    throw new Error("Vehicle dailyRate must be greater than zero.");
  }
  const rentalDays = calculateRentalDays(pickupMs, returnMs);
  if (rentalDays > maxRentalDays) {
    throw new Error(`Maximum rental duration is ${maxRentalDays} days.`);
  }

  const subtotal = roundCurrency(dailyRate * rentalDays);
  const discountRate = rentalDays >= 7 ? Math.max(0, weeklyDiscountPercent) / 100 : 0;
  const discountAmount = roundCurrency(subtotal * discountRate);
  const taxableAmount = roundCurrency(subtotal - discountAmount);
  const taxAmount = roundCurrency(taxableAmount * Math.max(0, taxRate));
  const baseDeposit = Number.isFinite(vehicleSecurityDeposit) ? vehicleSecurityDeposit : roundCurrency(dailyRate * 2);
  const securityDeposit = roundCurrency(baseDeposit * Math.max(0.5, depositMultiplier));
  const totalAmount = roundCurrency(taxableAmount + taxAmount + securityDeposit);

  return {
    rentalDays,
    dailyRate: roundCurrency(dailyRate),
    subtotal,
    discountAmount,
    taxRate,
    taxAmount,
    securityDeposit,
    totalAmount
  };
}

/**
 * Checks whether [startA, endA) overlaps with [startB, endB).
 */
function datesOverlap(startA, endA, startB, endB) {
  return startA < endB && endA > startB;
}

/**
 * Determines cancellation fee subject to booking policy.
 * Free cancellation if cancelled at least `freeCancellationHours` before pickup.
 * Otherwise applies `lateCancellationFeePercent` of rental subtotal (excluding refundable deposit).
 */
function calculateCancellationFee({
  nowMs,
  pickupMs,
  subtotal,
  discountAmount = 0,
  freeCancellationHours = 24,
  lateCancellationFeePercent = 20
}) {
  const hoursUntilPickup = (pickupMs - nowMs) / MS_PER_HOUR;
  if (hoursUntilPickup >= freeCancellationHours) {
    return {
      freeCancellation: true,
      cancellationFee: 0,
      hoursUntilPickup: Math.round(hoursUntilPickup * 10) / 10
    };
  }
  const netRental = Math.max(0, subtotal - discountAmount);
  const fee = roundCurrency(netRental * (Math.max(0, lateCancellationFeePercent) / 100));
  return {
    freeCancellation: false,
    cancellationFee: fee,
    hoursUntilPickup: Math.round(hoursUntilPickup * 10) / 10
  };
}

const VALID_TRANSITIONS = {
  pending: ["confirmed", "rejected", "cancelled"],
  confirmed: ["active", "cancelled"],
  active: ["completed"],
  completed: [],
  cancelled: [],
  rejected: []
};

function canTransitionStatus(currentStatus, nextStatus) {
  const allowed = VALID_TRANSITIONS[currentStatus] || [];
  return allowed.includes(nextStatus);
}

module.exports = {
  roundCurrency,
  calculateRentalDays,
  calculateQuote,
  datesOverlap,
  calculateCancellationFee,
  canTransitionStatus,
  VALID_TRANSITIONS
};
