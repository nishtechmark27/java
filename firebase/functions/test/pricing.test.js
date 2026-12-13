const test = require("node:test");
const assert = require("node:assert/strict");
const {
  calculateRentalDays,
  calculateQuote,
  datesOverlap,
  calculateCancellationFee,
  canTransitionStatus
} = require("../src/pricing");

const DAY_MS = 24 * 60 * 60 * 1000;

test("calculateRentalDays handles exact days, grace period, and extra partial day", () => {
  const start = Date.UTC(2026, 5, 1, 10, 0, 0);
  assert.equal(calculateRentalDays(start, start + 3 * DAY_MS), 3);
  // 1 hour grace does not add a day
  assert.equal(calculateRentalDays(start, start + 3 * DAY_MS + 60 * 60 * 1000), 3);
  // 4 hours adds a day
  assert.equal(calculateRentalDays(start, start + 3 * DAY_MS + 4 * 60 * 60 * 1000), 4);
  // Less than 24h charges minimum 1 day
  assert.equal(calculateRentalDays(start, start + 5 * 60 * 60 * 1000), 1);
  assert.throws(() => calculateRentalDays(start, start), /after pickup/);
});

test("calculateQuote computes subtotal, weekly discount, tax, deposit, and total", () => {
  const start = Date.UTC(2026, 5, 1, 10, 0, 0);
  // 3-day rental: no weekly discount
  const q3 = calculateQuote({
    dailyRate: 100,
    vehicleSecurityDeposit: 300,
    pickupMs: start,
    returnMs: start + 3 * DAY_MS,
    taxRate: 0.1,
    weeklyDiscountPercent: 10,
    depositMultiplier: 1.0
  });
  assert.equal(q3.rentalDays, 3);
  assert.equal(q3.subtotal, 300);
  assert.equal(q3.discountAmount, 0);
  assert.equal(q3.taxAmount, 30);
  assert.equal(q3.securityDeposit, 300);
  assert.equal(q3.totalAmount, 630);

  // 7-day rental: 10% weekly discount applies
  const q7 = calculateQuote({
    dailyRate: 100,
    vehicleSecurityDeposit: 300,
    pickupMs: start,
    returnMs: start + 7 * DAY_MS,
    taxRate: 0.1,
    weeklyDiscountPercent: 10,
    depositMultiplier: 1.5
  });
  assert.equal(q7.rentalDays, 7);
  assert.equal(q7.subtotal, 700);
  assert.equal(q7.discountAmount, 70);
  assert.equal(q7.taxAmount, 63);
  assert.equal(q7.securityDeposit, 450);
  assert.equal(q7.totalAmount, 1143);
});

test("datesOverlap prevents conflicting bookings while allowing back-to-back handovers", () => {
  const d1 = Date.UTC(2026, 6, 1, 10, 0, 0);
  const d3 = Date.UTC(2026, 6, 3, 10, 0, 0);
  const d2 = Date.UTC(2026, 6, 2, 10, 0, 0);
  const d5 = Date.UTC(2026, 6, 5, 10, 0, 0);

  assert.equal(datesOverlap(d1, d3, d2, d5), true);
  // Exact boundary (return 10:00 == next pickup 10:00) does NOT overlap
  assert.equal(datesOverlap(d1, d3, d3, d5), false);
});

test("calculateCancellationFee enforces free window and late cancellation fee", () => {
  const pickup = Date.UTC(2026, 6, 10, 12, 0, 0);
  const early = calculateCancellationFee({
    nowMs: pickup - 48 * 60 * 60 * 1000,
    pickupMs: pickup,
    subtotal: 500,
    discountAmount: 0,
    freeCancellationHours: 24,
    lateCancellationFeePercent: 20
  });
  assert.equal(early.freeCancellation, true);
  assert.equal(early.cancellationFee, 0);

  const late = calculateCancellationFee({
    nowMs: pickup - 6 * 60 * 60 * 1000,
    pickupMs: pickup,
    subtotal: 500,
    discountAmount: 50,
    freeCancellationHours: 24,
    lateCancellationFeePercent: 20
  });
  assert.equal(late.freeCancellation, false);
  assert.equal(late.cancellationFee, 90);
});

test("canTransitionStatus enforces booking state machine", () => {
  assert.equal(canTransitionStatus("pending", "confirmed"), true);
  assert.equal(canTransitionStatus("pending", "completed"), false);
  assert.equal(canTransitionStatus("confirmed", "active"), true);
  assert.equal(canTransitionStatus("active", "cancelled"), false);
  assert.equal(canTransitionStatus("completed", "cancelled"), false);
});
