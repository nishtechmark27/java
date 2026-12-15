"use client";

import React, { useEffect, useRef, useState } from "react";

export interface ChapterItem {
  id: string;
  label: string;
}

export function useScrollMetrics(chapterIds: string[]) {
  const [progress, setProgress] = useState(0);
  const [activeId, setActiveId] = useState(chapterIds[0] ?? "top");

  useEffect(() => {
    let rafId = 0;

    const update = () => {
      const doc = document.documentElement;
      const maxScroll = Math.max(1, doc.scrollHeight - window.innerHeight);
      setProgress(Math.min(1, Math.max(0, window.scrollY / maxScroll)));

      const anchor = window.innerHeight * 0.35;
      let current = chapterIds[0] ?? "top";
      for (const id of chapterIds) {
        const el = document.getElementById(id);
        if (!el) continue;
        const rect = el.getBoundingClientRect();
        if (rect.top <= anchor) {
          current = id;
        }
      }
      setActiveId(current);
    };

    const onScroll = () => {
      cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(update);
    };

    update();
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", onScroll, { passive: true });
    return () => {
      cancelAnimationFrame(rafId);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", onScroll);
    };
  }, [chapterIds]);

  return { progress, activeId };
}

export function ScrollChapterRail({
  chapters,
  activeId,
}: {
  chapters: ChapterItem[];
  activeId: string;
}) {
  return (
    <aside className="chapter-rail" aria-label="Page sections">
      {chapters.map((c) => (
        <button
          key={c.id}
          type="button"
          className={`rail-dot ${activeId === c.id ? "active" : ""}`}
          aria-label={`Jump to ${c.label}`}
          onClick={() => document.getElementById(c.id)?.scrollIntoView({ behavior: "smooth" })}
        >
          <span className="rail-tooltip">{c.label}</span>
        </button>
      ))}
    </aside>
  );
}

export function Reveal({
  children,
  variant = "up",
  delayMs = 0,
  className = "",
  style,
}: {
  children: React.ReactNode;
  variant?: "up" | "left" | "right" | "scale";
  delayMs?: number;
  className?: string;
  style?: React.CSSProperties;
}) {
  const ref = useRef<HTMLDivElement>(null);
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const el = ref.current;
    if (!el) return;

    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            setVisible(true);
            observer.unobserve(el);
          }
        }
      },
      { threshold: 0.12, rootMargin: "0px 0px -36px 0px" }
    );
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  return (
    <div
      ref={ref}
      data-reveal={variant}
      className={`${visible ? "is-visible" : ""} ${className}`.trim()}
      style={{ transitionDelay: `${delayMs}ms`, ...style }}
    >
      {children}
    </div>
  );
}

export function AnimatedNumber({
  value,
  formatter,
}: {
  value: number;
  formatter?: (n: number) => string;
}) {
  const [display, setDisplay] = useState(value);
  const prevRef = useRef(value);

  useEffect(() => {
    const startVal = prevRef.current;
    const endVal = value;
    if (startVal === endVal) return;

    const duration = 380;
    const startTime = performance.now();
    let raf = 0;

    const tick = (now: number) => {
      const t = Math.min(1, (now - startTime) / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      setDisplay(Math.round(startVal + (endVal - startVal) * eased));
      if (t < 1) {
        raf = requestAnimationFrame(tick);
      } else {
        prevRef.current = endVal;
      }
    };

    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [value]);

  return <>{formatter ? formatter(display) : display}</>;
}

/**
 * Animated SVG Route Corridor showing live pickup hubs in Dakshina Kannada & IXE.
 */
export function SulliaRouteGraphic({ activeHubLabel }: { activeHubLabel?: string }) {
  return (
    <div
      style={{
        borderRadius: 16,
        border: "1px solid #DBEAFE",
        background: "linear-gradient(135deg, #EFF6FF 0%, #FFFFFF 55%, #ECFDF5 100%)",
        padding: 14,
        marginTop: 14,
      }}
    >
      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          fontSize: 11.5,
          fontWeight: 800,
          color: "#1E40AF",
          marginBottom: 8,
        }}
      >
        <span>LIVE CORRIDOR • DAKSHINA KANNADA</span>
        <span style={{ color: "#059669" }}>
          {activeHubLabel ? activeHubLabel.split("(")[0].trim() : "Sullia HQ (574239)"}
        </span>
      </div>

      <svg viewBox="0 0 420 112" style={{ width: "100%", height: "auto", display: "block" }}>
        <defs>
          <linearGradient id="routeGrad" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stopColor="#2563EB" />
            <stop offset="55%" stopColor="#0EA5E9" />
            <stop offset="100%" stopColor="#059669" />
          </linearGradient>
        </defs>

        {/* Subtle topographic arcs */}
        <path
          d="M 10 92 Q 115 48 210 72 T 410 38"
          fill="none"
          stroke="rgba(37,99,235,0.12)"
          strokeWidth="12"
          strokeLinecap="round"
        />

        {/* Highway Route Path */}
        <path
          id="dkCorridor"
          d="M 28 74 C 110 28, 175 84, 255 48 C 315 22, 355 56, 392 34"
          fill="none"
          stroke="url(#routeGrad)"
          strokeWidth="3"
          strokeLinecap="round"
        />
        <path
          d="M 28 74 C 110 28, 175 84, 255 48 C 315 22, 355 56, 392 34"
          fill="none"
          stroke="#FFFFFF"
          strokeWidth="2"
          className="svg-dash-flow"
        />

        {/* Animated vehicle telemetry beacon moving smoothly along corridor */}
        <circle r="6" fill="#2563EB" stroke="#FFFFFF" strokeWidth="2">
          <animateMotion
            dur="6s"
            repeatCount="indefinite"
            path="M 28 74 C 110 28, 175 84, 255 48 C 315 22, 355 56, 392 34"
          />
        </circle>

        {/* Hub 1: Sullia */}
        <g transform="translate(28,74)">
          <circle r="10" fill="rgba(37,99,235,0.22)" className="svg-pulse-ring" />
          <circle r="5.5" fill="#2563EB" stroke="#FFFFFF" strokeWidth="2" />
          <text x="-10" y="21" fontSize="9.5" fontWeight="800" fill="#0F172A">
            Sullia
          </text>
        </g>

        {/* Hub 2: Subrahmanya */}
        <g transform="translate(148,54)">
          <circle r="4.5" fill="#0EA5E9" stroke="#FFFFFF" strokeWidth="2" />
          <text x="-28" y="-11" fontSize="9" fontWeight="700" fill="#475569">
            Subrahmanya
          </text>
        </g>

        {/* Hub 3: Puttur */}
        <g transform="translate(255,48)">
          <circle r="5" fill="#0EA5E9" stroke="#FFFFFF" strokeWidth="2" />
          <text x="-14" y="20" fontSize="9" fontWeight="700" fill="#475569">
            Puttur
          </text>
        </g>

        {/* Hub 4: Mangaluru IXE */}
        <g transform="translate(392,34)">
          <circle r="10" fill="rgba(5,150,105,0.22)" className="svg-pulse-ring" />
          <circle r="5.5" fill="#059669" stroke="#FFFFFF" strokeWidth="2" />
          <text x="-68" y="-11" fontSize="9.5" fontWeight="800" fill="#059669">
            Mangaluru (IXE)
          </text>
        </g>
      </svg>
    </div>
  );
}

const WORKFLOW_STEPS = [
  {
    step: "01",
    title: "Select Vehicle & Dates",
    tag: "Android / Expo / Web",
    summary:
      "Customer selects pickup hub (Sullia KVG Circle, Puttur, or IXE) and date window validated in Asia/Kolkata IST.",
    detail: "Reads live blocked ranges from public.booked_slots before enabling checkout.",
  },
  {
    step: "02",
    title: "GIST Overlap Guard",
    tag: "PostgreSQL Constraint",
    summary:
      "Exclusion constraint bookings_no_overlap atomically rejects any concurrent overlapping reservation window.",
    detail: "Zero double-bookings even when mobile & desktop users click submit in the same millisecond.",
  },
  {
    step: "03",
    title: "Server Quote & 18% GST",
    tag: "SECURITY DEFINER RPC",
    summary:
      "create_booking RPC recomputes base rate, 10% weekly discount (7+ days), 18% GST, and category deposit server-side.",
    detail: "Client totals are advisory only; trusted invoice columns come straight from Postgres.",
  },
  {
    step: "04",
    title: "JavaFX Admin Approval",
    tag: "Desktop Console",
    summary:
      "Sullia fleet operators review license details, approve/reject with reason, assign pickup prep, or log maintenance.",
    detail: "Authorized strictly against public.admins + is_active_admin() RLS.",
  },
  {
    step: "05",
    title: "Key Handover & Receipt",
    tag: "Audit & Notifications",
    summary:
      "Booking transitions confirmed -> active -> completed with immutable audit_logs and INR payment records.",
    detail: "Customer sees live status updates across Android APK, Expo Go, and /bookings.",
  },
];

export function WorkflowPipelineGraphic() {
  const [activeStep, setActiveStep] = useState(0);
  const [autoPlay, setAutoPlay] = useState(true);

  useEffect(() => {
    if (!autoPlay) return;
    const timer = setInterval(() => {
      setActiveStep((prev) => (prev + 1) % WORKFLOW_STEPS.length);
    }, 3400);
    return () => clearInterval(timer);
  }, [autoPlay]);

  const current = WORKFLOW_STEPS[activeStep];
  const progressPct = ((activeStep + 0.5) / WORKFLOW_STEPS.length) * 100;

  return (
    <div className="card" style={{ padding: "28px", borderColor: "#DBEAFE" }}>
      {/* Animated Telemetry Beam */}
      <div style={{ position: "relative", marginBottom: 24 }}>
        <div
          style={{
            height: 6,
            borderRadius: 999,
            background: "#E2E8F0",
            overflow: "hidden",
          }}
        >
          <div
            style={{
              height: "100%",
              width: `${progressPct}%`,
              background: "linear-gradient(90deg, #2563EB, #0EA5E9, #059669)",
              borderRadius: 999,
              transition: "width 0.55s cubic-bezier(0.16, 1, 0.3, 1)",
            }}
          />
        </div>
      </div>

      {/* 5 Clickable Stage Nodes */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(170px, 1fr))",
          gap: 12,
        }}
      >
        {WORKFLOW_STEPS.map((item, idx) => {
          const isActive = idx === activeStep;
          return (
            <button
              key={item.step}
              type="button"
              onClick={() => {
                setAutoPlay(false);
                setActiveStep(idx);
              }}
              style={{
                textAlign: "left",
                padding: 16,
                borderRadius: 16,
                cursor: "pointer",
                border: isActive ? "1.5px solid #2563EB" : "1px solid #E2E8F0",
                background: isActive ? "#EFF6FF" : "#FFFFFF",
                boxShadow: isActive ? "0 10px 24px rgba(37, 99, 235, 0.14)" : "none",
                transform: isActive ? "translateY(-3px)" : "translateY(0)",
                transition: "all 0.3s cubic-bezier(0.16, 1, 0.3, 1)",
              }}
            >
              <div
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  marginBottom: 8,
                }}
              >
                <span
                  className="mono"
                  style={{
                    fontSize: 12,
                    fontWeight: 700,
                    padding: "3px 8px",
                    borderRadius: 8,
                    background: isActive ? "#2563EB" : "#F1F5F9",
                    color: isActive ? "#FFFFFF" : "#475569",
                  }}
                >
                  {item.step}
                </span>
                <span style={{ fontSize: 10.5, fontWeight: 700, color: isActive ? "#2563EB" : "#64748B" }}>
                  {item.tag}
                </span>
              </div>
              <div style={{ fontWeight: 800, fontSize: 14.5, color: "#0F172A" }}>{item.title}</div>
            </button>
          );
        })}
      </div>

      {/* Active Stage Detail Readout */}
      <div
        style={{
          marginTop: 20,
          padding: 20,
          borderRadius: 16,
          background: "#0F172A",
          color: "#F8FAFC",
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          flexWrap: "wrap",
          gap: 16,
        }}
      >
        <div style={{ maxWidth: 760 }}>
          <div style={{ fontSize: 11.5, fontWeight: 800, color: "#38BDF8", letterSpacing: "0.06em" }}>
            STAGE {current.step} • {current.tag.toUpperCase()}
          </div>
          <div style={{ fontSize: 18, fontWeight: 800, marginTop: 4 }}>{current.title}</div>
          <p style={{ margin: "6px 0 4px", color: "#CBD5E1", fontSize: 14 }}>{current.summary}</p>
          <div className="mono" style={{ fontSize: 12, color: "#34D399" }}>
            → {current.detail}
          </div>
        </div>
        <button
          type="button"
          className="btn btn-secondary"
          onClick={() => setAutoPlay((p) => !p)}
          style={{ minWidth: 132 }}
        >
          {autoPlay ? "Pause Cycle" : "Auto-Play"}
        </button>
      </div>
    </div>
  );
}

export function PlatformShowcaseVisuals() {
  const [desktopTab, setDesktopTab] = useState<"revenue" | "fleet" | "audit">("revenue");

  return (
    <div className="grid-2" style={{ alignItems: "stretch" }}>
      {/* Mobile Animated Mockup Card */}
      <div className="card card-interactive" style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
          <span className="pill-green">MOBILE • ANDROID APK &amp; EXPO GO</span>
          <span style={{ fontSize: 12, fontWeight: 700, color: "#64748B" }}>Java 17 + Material 3</span>
        </div>
        <div>
          <h3 style={{ margin: "0 0 6px", fontSize: 22 }}>Customer Mobile Application</h3>
          <p style={{ color: "#475569", fontSize: 14, margin: 0 }}>
            Native Android &amp; Expo Go companion connected to Supabase Auth, PostgREST, Storage &amp; RPCs.
          </p>
        </div>

        {/* Interactive Phone HUD */}
        <div
          style={{
            marginTop: 6,
            padding: 16,
            borderRadius: 20,
            background: "linear-gradient(145deg, #F8FAFC 0%, #EFF6FF 100%)",
            border: "1px solid #DBEAFE",
          }}
        >
          <div
            style={{
              maxWidth: 340,
              margin: "0 auto",
              background: "#FFFFFF",
              borderRadius: 22,
              border: "1px solid #CBD5E1",
              padding: 16,
              boxShadow: "0 16px 32px rgba(15,23,42,0.08)",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", fontSize: 11, fontWeight: 800, color: "#2563EB" }}>
              <span>SULLIA HUB • 574239</span>
              <span style={{ color: "#059669" }}>● IST LIVE</span>
            </div>
            <div style={{ marginTop: 10, padding: 12, borderRadius: 14, background: "#F8FAFC", border: "1px solid #E2E8F0" }}>
              <div style={{ fontSize: 13, fontWeight: 800 }}>2025 Tata Nexon.ev LR</div>
              <div style={{ fontSize: 11.5, color: "#64748B", marginTop: 2 }}>
                KA-21-EV-9042 • 5 Seats • Automatic
              </div>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: 10 }}>
                <span style={{ fontSize: 16, fontWeight: 800, color: "#2563EB" }}>₹3,200/day</span>
                <span className="pill-green">Available</span>
              </div>
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8, marginTop: 10 }}>
              <div style={{ padding: 10, borderRadius: 12, background: "#EFF6FF", fontSize: 11, fontWeight: 700, color: "#1E40AF" }}>
                18% GST Auto Quote
              </div>
              <div style={{ padding: 10, borderRadius: 12, background: "#ECFDF5", fontSize: 11, fontWeight: 700, color: "#047857" }}>
                GIST Slot Check
              </div>
            </div>
          </div>
        </div>

        <ul className="feature-list">
          <li>Supabase GoTrue Sign-In, Registration, Password Reset &amp; Editable Profile</li>
          <li>Instant Search, Category Chips, ₹1,000–₹10,000 Price Filter &amp; Sort</li>
          <li>Server-verified booking quotes &amp; overlap protection via PostgreSQL RPC</li>
        </ul>
      </div>

      {/* Desktop Console Animated Mockup Card */}
      <div className="card card-interactive" style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
          <span className="pill-green">DESKTOP • WINDOWS EXE &amp; MACOS</span>
          <span style={{ fontSize: 12, fontWeight: 700, color: "#64748B" }}>JavaFX 25 + jpackage</span>
        </div>
        <div>
          <h3 style={{ margin: "0 0 6px", fontSize: 22 }}>Administrator Desktop Console</h3>
          <p style={{ color: "#475569", fontSize: 14, margin: 0 }}>
            Operations dashboard verified against <code>public.admins</code> with fleet CRUD, image uploads &amp; audit logs.
          </p>
        </div>

        {/* Interactive Desktop HUD */}
        <div
          style={{
            marginTop: 6,
            padding: 16,
            borderRadius: 20,
            background: "#0F172A",
            color: "#F8FAFC",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12, flexWrap: "wrap", gap: 8 }}>
            <div style={{ display: "flex", gap: 6 }}>
              {(["revenue", "fleet", "audit"] as const).map((tab) => (
                <button
                  key={tab}
                  type="button"
                  onClick={() => setDesktopTab(tab)}
                  style={{
                    border: "none",
                    borderRadius: 8,
                    padding: "5px 10px",
                    fontSize: 11,
                    fontWeight: 700,
                    cursor: "pointer",
                    background: desktopTab === tab ? "#2563EB" : "#1E293B",
                    color: desktopTab === tab ? "#FFFFFF" : "#94A3B8",
                  }}
                >
                  {tab === "revenue" ? "KPIs (₹)" : tab === "fleet" ? "Fleet Status" : "Audit Stream"}
                </button>
              ))}
            </div>
            <span className="mono" style={{ fontSize: 11, color: "#34D399" }}>
              admin@driverent.in
            </span>
          </div>

          {desktopTab === "revenue" && (
            <div>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(3, 1fr)", gap: 8, marginBottom: 12 }}>
                <div style={{ background: "#1E293B", padding: 10, borderRadius: 12 }}>
                  <div style={{ fontSize: 10, color: "#94A3B8" }}>NET REVENUE</div>
                  <div style={{ fontSize: 15, fontWeight: 800, color: "#38BDF8" }}>₹1,84,200</div>
                </div>
                <div style={{ background: "#1E293B", padding: 10, borderRadius: 12 }}>
                  <div style={{ fontSize: 10, color: "#94A3B8" }}>UTILIZATION</div>
                  <div style={{ fontSize: 15, fontWeight: 800, color: "#34D399" }}>84%</div>
                </div>
                <div style={{ background: "#1E293B", padding: 10, borderRadius: 12 }}>
                  <div style={{ fontSize: 10, color: "#94A3B8" }}>CONFLICTS</div>
                  <div style={{ fontSize: 15, fontWeight: 800 }}>0 Blocked</div>
                </div>
              </div>
              <div style={{ display: "flex", alignItems: "flex-end", gap: 8, height: 64, paddingTop: 6 }}>
                {[42, 68, 54, 86, 72, 95, 81].map((h, i) => (
                  <div
                    key={i}
                    style={{
                      flex: 1,
                      height: `${h}%`,
                      borderRadius: "6px 6px 2px 2px",
                      background: i === 5 ? "linear-gradient(180deg, #38BDF8, #2563EB)" : "#334155",
                      transition: "height 0.4s ease",
                    }}
                  />
                ))}
              </div>
            </div>
          )}

          {desktopTab === "fleet" && (
            <div style={{ display: "grid", gap: 8, fontSize: 12 }}>
              <div style={{ display: "flex", justifyContent: "space-between", padding: 10, borderRadius: 10, background: "#1E293B" }}>
                <span>Mahindra XUV700 • KA-21-MC-4418</span>
                <span style={{ color: "#34D399", fontWeight: 700 }}>Active Rental</span>
              </div>
              <div style={{ display: "flex", justifyContent: "space-between", padding: 10, borderRadius: 10, background: "#1E293B" }}>
                <span>Tata Nexon.ev LR • KA-21-EV-9042</span>
                <span style={{ color: "#38BDF8", fontWeight: 700 }}>Ready @ Sullia</span>
              </div>
            </div>
          )}

          {desktopTab === "audit" && (
            <div className="mono" style={{ fontSize: 11.5, color: "#CBD5E1", display: "grid", gap: 6 }}>
              <div>[19:15 IST] RPC create_booking → DR-2026-SULLIA (₹15,104)</div>
              <div>[19:18 IST] ADMIN approved booking + Storage sync OK</div>
            </div>
          )}
        </div>

        <ul className="feature-list">
          <li>Fleet CRUD, Supabase Storage photo uploads, Archive &amp; guarded Delete</li>
          <li>Booking approval/rejection workflow, Maintenance logs &amp; Refund records</li>
          <li>CSV analytics export, Customer DL verification &amp; Immutable Audit Logs</li>
        </ul>
      </div>
    </div>
  );
}
