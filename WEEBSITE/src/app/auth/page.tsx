"use client";

import React, { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { createClient } from "@/utils/supabase/client";

export default function AuthPage() {
  const router = useRouter();
  const supabase = createClient();

  const [isRegister, setIsRegister] = useState(false);
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("+91 ");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setMessage(null);
    try {
      if (isRegister) {
        const { error } = await supabase.auth.signUp({
          email,
          password,
          options: {
            data: {
              full_name: fullName,
              phone,
              city: "Sullia",
              district: "Dakshina Kannada",
              state: "Karnataka",
              pin_code: "574239",
            },
          },
        });
        if (error) throw error;
        setMessage("Account created! Check your email if confirmation is enabled, or sign in.");
      } else {
        const { error } = await supabase.auth.signInWithPassword({ email, password });
        if (error) throw error;
        router.push("/bookings");
        router.refresh();
      }
    } catch (err: any) {
      setMessage(err?.message ?? "Authentication failed.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container" style={{ maxWidth: 460, paddingTop: 56 }}>
      <Link href="/" style={{ color: "#2563EB", fontWeight: 700, textDecoration: "none" }}>
        ← Back to DriveRent Portal
      </Link>
      <div className="card" style={{ marginTop: 16 }}>
        <h2 style={{ margin: "0 0 6px" }}>{isRegister ? "Create DriveRent Account" : "Sign In to DriveRent"}</h2>
        <p style={{ margin: "0 0 16px", color: "#475569", fontSize: 13 }}>
          Connected to Supabase Auth (Sullia, Dakshina Kannada, Karnataka • INR ₹).
        </p>

        <form onSubmit={handleSubmit}>
          {isRegister && (
            <>
              <label className="field-label">Full Name</label>
              <input className="input" required value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Karthik Gowda" />
              <label className="field-label">Phone (+91)</label>
              <input className="input" value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+91 94480 12345" />
            </>
          )}
          <label className="field-label">Email Address</label>
          <input className="input" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@example.in" />
          <label className="field-label">Password</label>
          <input className="input" type="password" required minLength={6} value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Minimum 6 characters" />

          {message && <p style={{ color: "#2563EB", fontSize: 13, marginTop: 12 }}>{message}</p>}

          <button className="btn btn-primary" style={{ width: "100%", marginTop: 16 }} disabled={loading} type="submit">
            {loading ? "Please wait..." : isRegister ? "Create Account" : "Sign In"}
          </button>
        </form>

        <button
          className="btn btn-soft"
          style={{ width: "100%", marginTop: 10 }}
          onClick={() => {
            setIsRegister(!isRegister);
            setMessage(null);
          }}
        >
          {isRegister ? "Already have an account? Sign In" : "New to DriveRent? Create Account"}
        </button>
      </div>
    </div>
  );
}
