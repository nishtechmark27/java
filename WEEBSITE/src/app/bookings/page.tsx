import { cookies } from "next/headers";
import Link from "next/link";
import { createClient } from "@/utils/supabase/server";

export const dynamic = "force-dynamic";

function formatInr(amount: number): string {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 }).format(
    Math.round(amount)
  );
}

export default async function BookingsPage() {
  const cookieStore = await cookies();
  const supabase = createClient(cookieStore);
  const { data: userData } = await supabase.auth.getUser();
  const user = userData?.user;

  if (!user) {
    return (
      <div className="container" style={{ maxWidth: 640, paddingTop: 56 }}>
        <div className="card">
          <h2 style={{ margin: "0 0 8px" }}>My Bookings</h2>
          <p style={{ color: "#475569", margin: "0 0 16px" }}>
            Sign in with your Supabase DriveRent account to view your reservations and invoices in INR (₹).
          </p>
          <div style={{ display: "flex", gap: 10 }}>
            <Link className="btn btn-primary" href="/auth">
              Sign In
            </Link>
            <Link className="btn btn-secondary" href="/">
              Back Home
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const { data: bookings } = await supabase
    .from("bookings")
    .select("*")
    .eq("user_id", user.id)
    .order("created_at", { ascending: false });

  return (
    <div className="container" style={{ maxWidth: 820, paddingTop: 40 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 18 }}>
        <div>
          <h2 style={{ margin: 0 }}>My Bookings</h2>
          <p style={{ margin: "4px 0 0", color: "#64748B", fontSize: 13 }}>Signed in as {user.email}</p>
        </div>
        <Link className="btn btn-secondary" href="/">
          ← Back to Portal
        </Link>
      </div>

      {!bookings || bookings.length === 0 ? (
        <div className="card">
          <p style={{ margin: 0, color: "#475569" }}>
            No bookings found yet. Reserve any vehicle from the Android or Expo Go mobile app.
          </p>
        </div>
      ) : (
        <div style={{ display: "grid", gap: 14 }}>
          {bookings.map((b) => (
            <div key={b.id} className="card">
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <strong style={{ fontSize: 13, color: "#64748B" }}>{b.booking_code}</strong>
                <span className="pill-green">{String(b.status).toUpperCase()}</span>
              </div>
              <h3 style={{ margin: "6px 0 4px" }}>{b.vehicle_title}</h3>
              <p style={{ margin: 0, fontSize: 13, color: "#475569" }}>
                Pickup: {b.pickup_location} ({new Date(b.pickup_date).toLocaleDateString("en-IN")})
              </p>
              <div style={{ marginTop: 10, fontWeight: 800, color: "#2563EB" }}>
                Total: {formatInr(Number(b.total_amount))} ({b.rental_days} days)
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
