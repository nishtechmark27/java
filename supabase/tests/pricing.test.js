const test = require("node:test");
const assert = require("node:assert/strict");
const { calculateRentalDays, calculateQuote, datesOverlap, calculateCancellationFee } = require("./pricing");

const DAY_MS = 24 * 60 * 60 * 1000;

test("calculateRentalDays handles exact days, grace window, and partial extra day", () => {
  const start = Date.UTC(2026, 6, 1, 10, 0, 0);
  assert.equal(calculateRentalDays(start, start + 3 * DAY_MS), 3);
  assert.equal(calculateRentalDays(start, start + 3 * DAY_MS + 60 * 60 * 1000), 3);
  assert.equal(calculateRentalDays(start, start + 3 * DAY_MS + 4 * 60 * 60 * 1000), 4);
});

test("calculateQuote computes INR rental, weekly discount, 18% GST, deposit, and total", () => {
  const start = Date.UTC(2026, 6, 1, 10, 0, 0);
  const q3 = calculateQuote({
    dailyRate: 3200,
    vehicleSecurityDeposit: 6000,
    pickupMs: start,
    returnMs: start + 3 * DAY_MS,
    taxRate: 0.18,
    weeklyDiscountPercent: 10,
    depositMultiplier: 1.1
  });
  assert.equal(q3.rentalDays, 3);
  assert.equal(q3.subtotal, 9600);
  assert.equal(q3.discountAmount, 0);
  assert.equal(q3.taxAmount, 1728);
  assert.equal(q3.securityDeposit, 6600);
  assert.equal(q3.totalAmount, 17928);

  const q7 = calculateQuote({
    dailyRate: 3200,
    vehicleSecurityDeposit: 6000,
    pickupMs: start,
    returnMs: start + 7 * DAY_MS,
    taxRate: 0.18,
    weeklyDiscountPercent: 10,
    depositMultiplier: 1.0
  });
  assert.equal(q7.discountAmount, 2240);
  assert.equal(q7.taxAmount, 3628.8);
  assert.equal(q7.totalAmount, 29788.8);
});

test("datesOverlap prevents conflicts while allowing back-to-back handovers", () => {
  const d1 = Date.UTC(2026, 6, 1, 10, 0, 0);
  const d3 = Date.UTC(2026, 6, 3, 10, 0, 0);
  const d2 = Date.UTC(2026, 6, 2, 10, 0, 0);
  const d5 = Date.UTC(2026, 6, 5, 10, 0, 0);
  assert.equal(datesOverlap(d1, d3, d2, d5), true);
  assert.equal(datesOverlap(d1, d3, d3, d5), false);
});

test("calculateCancellationFee enforces free window and late fee", () => {
  const pickup = Date.UTC(2026, 6, 10, 12, 0, 0);
  assert.equal(calculateCancellationFee({ nowMs: pickup - 48 * 3600000, pickupMs: pickup, subtotal: 10000 }).cancellationFee, 0);
  assert.equal(calculateCancellationFee({ nowMs: pickup - 4 * 3600000, pickupMs: pickup, subtotal: 10000 }).cancellationFee, 2000);
});
