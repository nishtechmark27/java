"use client";

import React, { useMemo, useState } from "react";
import Link from "next/link";
import {
  AnimatedNumber,
  ChapterItem,
  PlatformShowcaseVisuals,
  Reveal,
  ScrollChapterRail,
  SulliaRouteGraphic,
  WorkflowPipelineGraphic,
  useScrollMetrics,
} from "./MotionGraphics";

export interface PortalVehicle {
  id: string;
  title: string;
  categoryId: string;
  categoryName: string;
  dailyRate: number;
  deposit: number;
  depositMult: number;
  transmission: string;
  fuel: string;
  seats: number;
  plate: string;
  location: string;
  image: string;
}

export interface PortalCategory {
  id: string;
  name: string;
  depositMultiplier: number;
}

interface Props {
  vehicles: PortalVehicle[];
  categories: PortalCategory[];
  isLiveSupabase: boolean;
  userEmail: string | null;
}

const CHAPTERS: ChapterItem[] = [
  { id: "top", label: "Overview" },
  { id: "fleet", label: "Sullia Fleet" },
  { id: "workflow", label: "Booking Pipeline" },
  { id: "apps", label: "Android & Desktop" },
  { id: "screenshots", label: "Screenshots" },
  { id: "architecture", label: "Supabase RLS" },
  { id: "downloads", label: "Downloads" },
  { id: "faq", label: "FAQ" },
];

const CHAPTER_IDS = CHAPTERS.map((c) => c.id);

const SQL_SETUP_SNIPPET = `1. supabase/migrations/202612150001_initial_schema.sql
2. supabase/seed.sql
3. supabase/scripts/bootstrap-admin.sql`;

function formatInr(amount: number): string {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(Math.round(amount));
}

export default function DriveRentPortal({ vehicles, categories, isLiveSupabase, userEmail }: Props) {
  const { progress, activeId } = useScrollMetrics(CHAPTER_IDS);

  const [selectedCat, setSelectedCat] = useState("all");
  const [searchQuery, setSearchQuery] = useState("");
  const [sortBy, setSortBy] = useState<"featured" | "price_asc" | "price_desc">("featured");
  const [quoteVehicleId, setQuoteVehicleId] = useState(vehicles[0]?.id ?? "");
  const [quoteDays, setQuoteDays] = useState(4);
  const [inspectedVehicle, setInspectedVehicle] = useState<PortalVehicle | null>(null);
  const [lightboxShot, setLightboxShot] = useState<{ src: string; title: string; subtitle: string } | null>(null);
  const [sqlCopied, setSqlCopied] = useState(false);

  const filteredVehicles = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const filtered = vehicles.filter((v) => {
      if (selectedCat !== "all" && v.categoryId !== selectedCat) return false;
      if (!q) return true;
      return (
        v.title.toLowerCase().includes(q) ||
        v.location.toLowerCase().includes(q) ||
        v.plate.toLowerCase().includes(q) ||
        v.fuel.toLowerCase().includes(q)
      );
    });
    if (sortBy === "price_asc") return [...filtered].sort((a, b) => a.dailyRate - b.dailyRate);
    if (sortBy === "price_desc") return [...filtered].sort((a, b) => b.dailyRate - a.dailyRate);
    return filtered;
  }, [vehicles, selectedCat, searchQuery, sortBy]);

  const quote = useMemo(() => {
    const v = vehicles.find((x) => x.id === quoteVehicleId) ?? vehicles[0];
    if (!v) return null;
    const days = Math.max(1, Math.min(60, quoteDays || 1));
    const subtotal = v.dailyRate * days;
    const discount = days >= 7 ? Math.round(subtotal * 0.1) : 0;
    const taxable = subtotal - discount;
    const gst = Math.round(taxable * 0.18);
    const deposit = Math.round(v.deposit * (v.depositMult || 1));
    const total = taxable + gst + deposit;
    return { v, days, subtotal, discount, gst, deposit, total };
  }, [vehicles, quoteVehicleId, quoteDays]);

  const minRate = useMemo(
    () => (vehicles.length > 0 ? Math.min(...vehicles.map((v) => v.dailyRate)) : 1650),
    [vehicles]
  );

  const handleCopySql = async () => {
    try {
      await navigator.clipboard.writeText(SQL_SETUP_SNIPPET);
      setSqlCopied(true);
      setTimeout(() => setSqlCopied(false), 2200);
    } catch {
      // Clipboard blocked in restricted context; ignore safely
    }
  };

  return (
    <>
      {/* Sticky Navbar + Live Scroll Hairline */}
      <nav className="navbar">
        <div className="container nav-inner">
          <a className="brand" href="#top">
            <span className="brand-mark">D</span>
            <span>
              Drive<span className="accent">Rent</span>
            </span>
            <span className="brand-badge">INDIA • SULLIA</span>
          </a>

          <div className="nav-links">
            <a href="#fleet" className={activeId === "fleet" ? "active" : ""}>
              Fleet &amp; Rates
            </a>
            <a href="#workflow" className={activeId === "workflow" ? "active" : ""}>
              Workflow
            </a>
            <a href="#apps" className={activeId === "apps" ? "active" : ""}>
              Apps
            </a>
            <a href="#screenshots" className={activeId === "screenshots" ? "active" : ""}>
              Screenshots
            </a>
            <a href="#architecture" className={activeId === "architecture" ? "active" : ""}>
              Supabase
            </a>
            <a href="#downloads" className={activeId === "downloads" ? "active" : ""}>
              Downloads
            </a>
            <Link href="/bookings">My Bookings</Link>
          </div>

          <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
            <Link className="btn btn-secondary" href="/auth">
              {userEmail ? userEmail.split("@")[0] : "Sign In"}
            </Link>
            <a className="btn btn-primary" href="#downloads">
              Get Apps
            </a>
          </div>
        </div>
        <div className="scroll-progress-track" aria-hidden="true">
          <div className="scroll-progress-bar" style={{ transform: `scaleX(${progress})` }} />
        </div>
      </nav>

      {/* Right Chapter Navigation Dots */}
      <ScrollChapterRail chapters={CHAPTERS} activeId={activeId} />

      <main>
        {/* CHAPTER 1: FULL-VIEWPORT HERO WITH LIVE ROUTE MOTION & CALCULATOR */}
        <section id="top" className="hero-full">
          <div className="hero-grid-bg" aria-hidden="true" />
          <div className="hero-orb hero-orb-1" aria-hidden="true" />
          <div className="hero-orb hero-orb-2" aria-hidden="true" />

          <div className="container hero-grid">
            <Reveal variant="up">
              <div className="region-pill">
                <span className="pulse-dot" />
                <span>
                  Default Hub: Sullia, Dakshina Kannada 574239 • INR (₹) • IST •{" "}
                  {isLiveSupabase ? "Supabase Live" : "Demo Preview"}
                </span>
              </div>

              <h1>
                Full-Stack Vehicle Rental Ecosystem for{" "}
                <span className="hero-gradient-text">Sullia &amp; Karnataka</span>
              </h1>

              <p className="hero-sub">
                DriveRent unites a native <strong>Customer Android APK</strong>, an <strong>Expo Go Companion</strong>,
                a <strong>JavaFX Admin Desktop Console</strong>, and this <strong>Next.js Web Portal</strong> on one
                shared <strong>Supabase PostgreSQL</strong> backend with transactional overlap prevention and 18% GST
                billing.
              </p>

              <div className="hero-actions">
                <a className="btn btn-primary" href="/downloads/DriveRent-Customer.apk" download>
                  Download Android APK (8 MB)
                </a>
                <a className="btn btn-secondary" href="/downloads/DriveRent-Admin-Windows.zip" download>
                  Windows Admin (.zip)
                </a>
                <a className="btn btn-soft" href="#fleet">
                  Browse Live Fleet ↓
                </a>
              </div>

              <div className="hero-kpi-strip">
                <div className="kpi-mini">
                  <div className="kpi-mini-val">{vehicles.length}</div>
                  <div className="kpi-mini-label">Active DK Vehicles</div>
                </div>
                <div className="kpi-mini">
                  <div className="kpi-mini-val">{formatInr(minRate)}</div>
                  <div className="kpi-mini-label">Starting Daily Rate</div>
                </div>
                <div className="kpi-mini">
                  <div className="kpi-mini-val">12 Tables</div>
                  <div className="kpi-mini-label">Strict Postgres RLS</div>
                </div>
                <div className="kpi-mini">
                  <div className="kpi-mini-val" style={{ color: "#059669" }}>
                    GIST Lock
                  </div>
                  <div className="kpi-mini-label">0 Double Bookings</div>
                </div>
              </div>
            </Reveal>

            {quote && (
              <Reveal variant="right" delayMs={120}>
                <div className="card quote-card float-slow">
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                    <h3 style={{ margin: 0, fontSize: 18, fontWeight: 800 }}>Instant INR Quote Studio</h3>
                    <span className="pill-green">18% GST Engine</span>
                  </div>

                  <label className="field-label" htmlFor="quoteVehicle">
                    Selected Vehicle ({quote.v.plate})
                  </label>
                  <select
                    id="quoteVehicle"
                    value={quoteVehicleId}
                    onChange={(e) => setQuoteVehicleId(e.target.value)}
                  >
                    {vehicles.map((v) => (
                      <option key={v.id} value={v.id}>
                        {v.title} ({formatInr(v.dailyRate)}/day)
                      </option>
                    ))}
                  </select>

                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: 12 }}>
                    <label className="field-label" htmlFor="quoteDays" style={{ margin: 0 }}>
                      Duration: <strong>{quote.days} Days</strong> {quote.days >= 7 && "• 10% Weekly Off Applied"}
                    </label>
                    <div style={{ display: "flex", gap: 6 }}>
                      {[2, 4, 7, 14].map((d) => (
                        <button
                          key={d}
                          type="button"
                          onClick={() => setQuoteDays(d)}
                          style={{
                            padding: "4px 9px",
                            borderRadius: 8,
                            fontSize: 11.5,
                            fontWeight: 700,
                            cursor: "pointer",
                            border: quoteDays === d ? "1px solid #2563EB" : "1px solid #CBD5E1",
                            background: quoteDays === d ? "#2563EB" : "#FFFFFF",
                            color: quoteDays === d ? "#FFFFFF" : "#475569",
                          }}
                        >
                          {d}d
                        </button>
                      ))}
                    </div>
                  </div>

                  <input
                    id="quoteDays"
                    type="range"
                    min={1}
                    max={30}
                    value={Math.min(30, quoteDays || 1)}
                    onChange={(e) => setQuoteDays(Number(e.target.value))}
                    style={{ width: "100%", marginTop: 8, accentColor: "#2563EB" }}
                  />

                  <div className="quote-breakdown">
                    <div className="quote-row">
                      <span>Base Rental ({quote.days}d × {formatInr(quote.v.dailyRate)})</span>
                      <strong>
                        <AnimatedNumber value={quote.subtotal} formatter={formatInr} />
                      </strong>
                    </div>
                    <div className="quote-row">
                      <span>Weekly Discount (7+ Days)</span>
                      <strong style={{ color: quote.discount > 0 ? "#059669" : undefined }}>
                        {quote.discount > 0 ? `-${formatInr(quote.discount)} (10%)` : "₹0"}
                      </strong>
                    </div>
                    <div className="quote-row">
                      <span>GST (18%)</span>
                      <strong>
                        <AnimatedNumber value={quote.gst} formatter={formatInr} />
                      </strong>
                    </div>
                    <div className="quote-row">
                      <span>Refundable Deposit</span>
                      <strong>
                        <AnimatedNumber value={quote.deposit} formatter={formatInr} />
                      </strong>
                    </div>
                    <div className="quote-total">
                      <span>Estimated Total</span>
                      <span>
                        <AnimatedNumber value={quote.total} formatter={formatInr} />
                      </span>
                    </div>
                  </div>

                  {/* Animated Dakshina Kannada Corridor Graphic */}
                  <SulliaRouteGraphic activeHubLabel={quote.v.location} />
                </div>
              </Reveal>
            )}
          </div>
        </section>

        {/* FULL-BLEED KINETIC MARQUEE */}
        <div className="marquee-wrap" aria-label="Platform highlights">
          <div className="marquee-track">
            {[0, 1].map((dup) => (
              <React.Fragment key={dup}>
                <span className="marquee-item"><span className="marquee-sep" /> Sullia Town Hub (KVG Circle 574239)</span>
                <span className="marquee-item"><span className="marquee-sep" /> Puttur Bus Stand Hub</span>
                <span className="marquee-item"><span className="marquee-sep" /> Kukke Subrahmanya Corridor</span>
                <span className="marquee-item"><span className="marquee-sep" /> Mangaluru International Airport (IXE)</span>
                <span className="marquee-item"><span className="marquee-sep" /> PostgreSQL GIST Overlap Lock</span>
                <span className="marquee-item"><span className="marquee-sep" /> Indian Rupee (₹) + 18% GST Engine</span>
                <span className="marquee-item"><span className="marquee-sep" /> Asia/Kolkata (DD/MM/YYYY) • +91 Support</span>
                <span className="marquee-item"><span className="marquee-sep" /> Native Android APK + JavaFX 25 Console</span>
              </React.Fragment>
            ))}
          </div>
        </div>

        {/* CHAPTER 2: FULL-WIDTH FLEET SHOWCASE WITH SEARCH, FILTER & SORT */}
        <section id="fleet" className="band band-white">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 02 • Real-Time Catalog</span>
                  <h2>Sullia &amp; Dakshina Kannada Fleet</h2>
                  <p>
                    Prioritized hubs in Sullia, Puttur, and Mangaluru Airport (IXE). Filter by category, search plates
                    or hubs, or load any car straight into the quote calculator.
                  </p>
                </div>
                <Link className="btn btn-soft" href="/bookings">
                  View My Bookings →
                </Link>
              </div>
            </Reveal>

            <Reveal delayMs={70}>
              <div className="fleet-toolbar">
                <div className="chips">
                  <button
                    type="button"
                    className={`chip ${selectedCat === "all" ? "active" : ""}`}
                    onClick={() => setSelectedCat("all")}
                  >
                    All ({vehicles.length})
                  </button>
                  {categories.map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      className={`chip ${selectedCat === c.id ? "active" : ""}`}
                      onClick={() => setSelectedCat(c.id)}
                    >
                      {c.name}
                    </button>
                  ))}
                </div>

                <div style={{ display: "flex", gap: 10, flexWrap: "wrap", flex: "1 1 320px", justifyContent: "flex-end" }}>
                  <input
                    className="input"
                    style={{ maxWidth: 260 }}
                    type="search"
                    placeholder="Search model, Sullia, KA-21..."
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                  />
                  <select
                    style={{ maxWidth: 190 }}
                    value={sortBy}
                    onChange={(e) => setSortBy(e.target.value as "featured" | "price_asc" | "price_desc")}
                  >
                    <option value="featured">Sort: Featured</option>
                    <option value="price_asc">Rate: Low to High (₹)</option>
                    <option value="price_desc">Rate: High to Low (₹)</option>
                  </select>
                </div>
              </div>
            </Reveal>

            {filteredVehicles.length === 0 ? (
              <div className="card" style={{ textAlign: "center", padding: 40 }}>
                <h3 style={{ margin: "0 0 8px" }}>No matching vehicles found</h3>
                <p style={{ margin: "0 0 16px", color: "#475569" }}>
                  Try clearing your search filter or switching back to All Categories.
                </p>
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => {
                    setSelectedCat("all");
                    setSearchQuery("");
                  }}
                >
                  Reset Filters
                </button>
              </div>
            ) : (
              <div className="grid-3">
                {filteredVehicles.map((v, idx) => (
                  <Reveal key={v.id} delayMs={Math.min(idx * 70, 280)}>
                    <div className="card card-interactive vehicle-card">
                      <div className="vehicle-img-wrap">
                        <img className="vehicle-img" src={v.image} alt={v.title} />
                        <span className="vehicle-img-badge">{v.plate}</span>
                      </div>
                      <div className="vehicle-body">
                        <div className="vehicle-cat">
                          {v.categoryName} • {v.fuel} • {v.seats} Seats
                        </div>
                        <div className="vehicle-title">{v.title}</div>
                        <div className="vehicle-loc">{v.location}</div>
                        <div style={{ fontSize: 12.5, color: "#475569" }}>
                          {v.transmission} • Deposit {formatInr(v.deposit)}
                        </div>
                        <div className="vehicle-footer">
                          <div>
                            <span className="vehicle-rate">{formatInr(v.dailyRate)}</span>
                            <span style={{ fontSize: 12, color: "#64748B", fontWeight: 600 }}>/day</span>
                          </div>
                          <div style={{ display: "flex", gap: 6 }}>
                            <button
                              type="button"
                              className="btn btn-soft"
                              style={{ padding: "7px 11px", fontSize: 12, borderRadius: 10 }}
                              onClick={() => {
                                setQuoteVehicleId(v.id);
                                document.getElementById("top")?.scrollIntoView({ behavior: "smooth" });
                              }}
                            >
                              Quote
                            </button>
                            <button
                              type="button"
                              className="btn btn-secondary"
                              style={{ padding: "7px 11px", fontSize: 12, borderRadius: 10 }}
                              onClick={() => setInspectedVehicle(v)}
                            >
                              Inspect
                            </button>
                          </div>
                        </div>
                      </div>
                    </div>
                  </Reveal>
                ))}
              </div>
            )}
          </div>
        </section>

        {/* CHAPTER 3: MOTION-GRAPHIC 5-STAGE BOOKING PIPELINE */}
        <section id="workflow" className="band band-soft">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 03 • Animated System Flow</span>
                  <h2>Zero-Conflict Booking Lifecycle</h2>
                  <p>
                    Click any node below to inspect how DriveRent enforces server-calculated INR pricing and GIST
                    overlap exclusion across mobile, web, and desktop.
                  </p>
                </div>
              </div>
            </Reveal>

            <Reveal delayMs={90}>
              <WorkflowPipelineGraphic />
            </Reveal>
          </div>
        </section>

        {/* CHAPTER 4: INTERACTIVE MOBILE & DESKTOP PLATFORM SHOWCASE */}
        <section id="apps" className="band band-white">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 04 • Connected Clients</span>
                  <h2>Mobile APK, Expo Go &amp; JavaFX Desktop</h2>
                  <p>
                    Consistent DriveRent design language across Android (Java + XML), Expo Go (React Native), Next.js
                    15 Web, and Windows/macOS Desktop.
                  </p>
                </div>
              </div>
            </Reveal>

            <Reveal delayMs={90}>
              <PlatformShowcaseVisuals />
            </Reveal>
          </div>
        </section>

        {/* CHAPTER 5: FULL-WIDTH SCREENSHOT GALLERY WITH LIGHTBOX */}
        <section id="screenshots" className="band band-slate">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 05 • Visual Captures</span>
                  <h2>Application Screenshots</h2>
                  <p>Click either capture to open full-resolution inspection mode.</p>
                </div>
              </div>
            </Reveal>

            <div className="grid-2">
              <Reveal variant="left">
                <div
                  className="card card-interactive"
                  onClick={() =>
                    setLightboxShot({
                      src: "/assets/driverent-website-main.png",
                      title: "DriveRent Web Portal",
                      subtitle: "INR quote calculator, Sullia fleet catalog, and direct installer downloads.",
                    })
                  }
                >
                  <div className="shot-frame">
                    <img
                      className="shot-img"
                      src="/assets/driverent-website-main.png"
                      alt="DriveRent Website Main Screen"
                    />
                  </div>
                  <h4 style={{ margin: "14px 0 4px", fontSize: 17 }}>DriveRent Web Portal (Click to Zoom)</h4>
                  <p style={{ margin: 0, color: "#475569", fontSize: 13.5 }}>
                    Connected to Supabase SSR auth, Sullia fleet records, and direct downloads.
                  </p>
                </div>
              </Reveal>

              <Reveal variant="right" delayMs={100}>
                <div
                  className="card card-interactive"
                  onClick={() =>
                    setLightboxShot({
                      src: "/assets/driverent-admin-main.png",
                      title: "JavaFX Admin Desktop Console",
                      subtitle: "Administrator sign-in, fleet management, maintenance records, and audit logs.",
                    })
                  }
                >
                  <div className="shot-frame">
                    <img
                      className="shot-img"
                      src="/assets/driverent-admin-main.png"
                      alt="DriveRent Admin Desktop Console"
                    />
                  </div>
                  <h4 style={{ margin: "14px 0 4px", fontSize: 17 }}>JavaFX Admin Desktop Console (Click to Zoom)</h4>
                  <p style={{ margin: 0, color: "#475569", fontSize: 13.5 }}>
                    Packaged via jpackage with embedded Java 25 runtime for zero-dependency Windows launch.
                  </p>
                </div>
              </Reveal>
            </div>
          </div>
        </section>

        {/* CHAPTER 6: SUPABASE ARCHITECTURE & SECURITY BENTO GRID */}
        <section id="architecture" className="band band-white">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 06 • PostgreSQL Security</span>
                  <h2>Supabase Backend &amp; Row-Level Security</h2>
                  <p>
                    Database-level overlap constraints, role-checked admin actions, and zero secret keys inside client
                    apps.
                  </p>
                </div>
              </div>
            </Reveal>

            <div className="grid-4">
              {[
                {
                  title: "12 Postgres Tables",
                  desc: "profiles, admins, categories, vehicles, booked_slots, bookings, payments, maintenance, notifications, settings, audit_logs, support_tickets.",
                },
                {
                  title: "GIST Overlap Guard",
                  desc: "bookings_no_overlap exclusion constraint + create_booking RPC prevents double-booking atomically.",
                },
                {
                  title: "Strict RLS Policies",
                  desc: "Every table enforces auth.uid() ownership or is_active_admin(). Service keys are never embedded in clients.",
                },
                {
                  title: "Supabase Storage",
                  desc: "Public-read + admin-write vehicle-images bucket and owner-scoped user-avatars storage policies.",
                },
              ].map((item, i) => (
                <Reveal key={item.title} delayMs={i * 75}>
                  <div className="card card-interactive" style={{ height: "100%" }}>
                    <span className="pill-green" style={{ marginBottom: 10 }}>
                      VERIFIED SQL
                    </span>
                    <h4 style={{ margin: "0 0 8px", fontSize: 17 }}>{item.title}</h4>
                    <p style={{ margin: 0, color: "#475569", fontSize: 13.5 }}>{item.desc}</p>
                  </div>
                </Reveal>
              ))}
            </div>
          </div>
        </section>

        {/* CHAPTER 7: DOWNLOAD CENTER & SQL RUNBOOK */}
        <section id="downloads" className="band band-soft">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 07 • Installers &amp; SQL Setup</span>
                  <h2>Download Applications</h2>
                  <p>Direct installers for Android phones, Windows laptops, and macOS desktops.</p>
                </div>
              </div>
            </Reveal>

            <div className="grid-3">
              <Reveal delayMs={0}>
                <div className="card card-interactive" style={{ height: "100%", display: "flex", flexDirection: "column" }}>
                  <span className="pill-green" style={{ alignSelf: "flex-start" }}>
                    ANDROID APK • 8 MB
                  </span>
                  <h3 style={{ margin: "12px 0 6px" }}>Customer Mobile App</h3>
                  <p style={{ color: "#475569", fontSize: 13.5, flex: 1 }}>
                    Installable Android APK connected directly to Supabase Auth, PostgREST, Storage &amp; RPCs.
                  </p>
                  <a className="btn btn-primary" style={{ width: "100%", marginTop: 14 }} href="/downloads/DriveRent-Customer.apk" download>
                    Download DriveRent-Customer.apk
                  </a>
                </div>
              </Reveal>

              <Reveal delayMs={90}>
                <div className="card card-interactive" style={{ height: "100%", display: "flex", flexDirection: "column" }}>
                  <span className="pill-green" style={{ alignSelf: "flex-start" }}>
                    WINDOWS EXE • 54.39 MB
                  </span>
                  <h3 style={{ margin: "12px 0 6px" }}>Admin Desktop (Windows)</h3>
                  <p style={{ color: "#475569", fontSize: 13.5, flex: 1 }}>
                    Self-contained bundle with embedded Java runtime. Unzip and launch <code>DriveRentAdmin.exe</code>.
                  </p>
                  <a className="btn btn-primary" style={{ width: "100%", marginTop: 14 }} href="/downloads/DriveRent-Admin-Windows.zip" download>
                    Download DriveRent-Admin-Windows.zip
                  </a>
                </div>
              </Reveal>

              <Reveal delayMs={180}>
                <div className="card card-interactive" style={{ height: "100%", display: "flex", flexDirection: "column" }}>
                  <span className="pill-green" style={{ alignSelf: "flex-start" }}>
                    CROSS-PLATFORM • 8.81 MB
                  </span>
                  <h3 style={{ margin: "12px 0 6px" }}>Admin Desktop (Win &amp; macOS)</h3>
                  <p style={{ color: "#475569", fontSize: 13.5, flex: 1 }}>
                    Portable Gradle distribution with launch scripts for Windows and macOS (JDK 25).
                  </p>
                  <a className="btn btn-soft" style={{ width: "100%", marginTop: 14 }} href="/downloads/DriveRent-Admin-CrossPlatform.zip" download>
                    Download Cross-Platform ZIP
                  </a>
                </div>
              </Reveal>
            </div>

            <Reveal delayMs={120}>
              <div className="card" style={{ marginTop: 22 }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
                  <div>
                    <h4 style={{ margin: "0 0 4px" }}>Apply Supabase SQL Schema &amp; Seed Data</h4>
                    <p style={{ margin: 0, color: "#475569", fontSize: 13.5 }}>
                      Run these three files inside your Supabase Dashboard → SQL Editor in exact order:
                    </p>
                  </div>
                  <button type="button" className="btn btn-secondary" onClick={handleCopySql}>
                    {sqlCopied ? "Copied Order ✓" : "Copy File Order"}
                  </button>
                </div>
                <pre>{SQL_SETUP_SNIPPET}</pre>
              </div>
            </Reveal>
          </div>
        </section>

        {/* CHAPTER 8: FAQ */}
        <section id="faq" className="band band-white">
          <div className="container">
            <Reveal>
              <div className="section-head">
                <div>
                  <span className="eyebrow">Chapter 08 • Quick Answers</span>
                  <h2>Frequently Asked Questions</h2>
                </div>
              </div>
            </Reveal>

            <Reveal delayMs={80}>
              <details className="card" open>
                <summary>How do I install DriveRent-Customer.apk on my Android phone?</summary>
                <p>
                  Download <code>DriveRent-Customer.apk</code> above, tap it in your phone&apos;s Downloads app, and
                  allow &quot;Install unknown apps&quot; when prompted.
                </p>
              </details>
              <details className="card">
                <summary>How do I run the Laptop Admin Console on Windows?</summary>
                <p>
                  Download <code>DriveRent-Admin-Windows.zip</code>, extract it, and double-click{" "}
                  <code>DriveRentAdmin.exe</code>. No separate Java installation is required.
                </p>
              </details>
              <details className="card">
                <summary>Can customers change their city from Sullia?</summary>
                <p>
                  Yes. Sullia, Dakshina Kannada, Karnataka (PIN 574239) is the default regional hub, and each user can
                  update their city, district, state, PIN code, and +91 phone number anytime in Profile settings.
                </p>
              </details>
            </Reveal>
          </div>
        </section>
      </main>

      <footer>
        <div
          className="container"
          style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 14 }}
        >
          <div>
            <strong style={{ color: "#0F172A" }}>DriveRent India</strong> — Sullia, Dakshina Kannada, Karnataka 574239
          </div>
          <div>support@driverent.in • +91 8257 230199 • Timezone: Asia/Kolkata (DD/MM/YYYY)</div>
        </div>
      </footer>

      {/* VEHICLE INSPECT MODAL */}
      {inspectedVehicle && (
        <div className="modal-backdrop" onClick={() => setInspectedVehicle(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <img
              src={inspectedVehicle.image}
              alt={inspectedVehicle.title}
              style={{ width: "100%", height: 260, objectFit: "cover", display: "block" }}
            />
            <div style={{ padding: 24 }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
                <span className="vehicle-cat">
                  {inspectedVehicle.categoryName} • {inspectedVehicle.plate}
                </span>
                <span className="pill-green">Ready @ Hub</span>
              </div>
              <h3 style={{ margin: "6px 0 4px", fontSize: 22 }}>{inspectedVehicle.title}</h3>
              <p style={{ margin: "0 0 14px", color: "#475569", fontSize: 13.5 }}>{inspectedVehicle.location}</p>
              <div className="grid-2" style={{ gap: 12 }}>
                <div style={{ padding: 12, borderRadius: 12, background: "#F8FAFC", border: "1px solid #E2E8F0" }}>
                  <div style={{ fontSize: 11, color: "#64748B", fontWeight: 700 }}>DAILY RATE (INR)</div>
                  <div style={{ fontSize: 20, fontWeight: 800, color: "#2563EB" }}>
                    {formatInr(inspectedVehicle.dailyRate)}/day
                  </div>
                </div>
                <div style={{ padding: 12, borderRadius: 12, background: "#F8FAFC", border: "1px solid #E2E8F0" }}>
                  <div style={{ fontSize: 11, color: "#64748B", fontWeight: 700 }}>REFUNDABLE DEPOSIT</div>
                  <div style={{ fontSize: 20, fontWeight: 800 }}>
                    {formatInr(inspectedVehicle.deposit)}
                  </div>
                </div>
              </div>
              <div style={{ marginTop: 14, fontSize: 13.5, color: "#475569" }}>
                Specs: <strong>{inspectedVehicle.transmission}</strong> • <strong>{inspectedVehicle.fuel}</strong> •{" "}
                <strong>{inspectedVehicle.seats} Seats</strong> • 18% GST &amp; 10% weekly discount calculated in
                Postgres.
              </div>
              <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, marginTop: 20 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setInspectedVehicle(null)}>
                  Close
                </button>
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => {
                    setQuoteVehicleId(inspectedVehicle.id);
                    setInspectedVehicle(null);
                    document.getElementById("top")?.scrollIntoView({ behavior: "smooth" });
                  }}
                >
                  Calculate Quote in ₹
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* SCREENSHOT LIGHTBOX MODAL */}
      {lightboxShot && (
        <div className="modal-backdrop" onClick={() => setLightboxShot(null)}>
          <div className="modal-card" style={{ maxWidth: 980 }} onClick={(e) => e.stopPropagation()}>
            <img
              src={lightboxShot.src}
              alt={lightboxShot.title}
              style={{ width: "100%", maxHeight: "74vh", objectFit: "contain", background: "#0F172A", display: "block" }}
            />
            <div
              style={{
                padding: "16px 22px",
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                gap: 12,
              }}
            >
              <div>
                <h4 style={{ margin: 0 }}>{lightboxShot.title}</h4>
                <p style={{ margin: "2px 0 0", fontSize: 13, color: "#475569" }}>{lightboxShot.subtitle}</p>
              </div>
              <button type="button" className="btn btn-primary" onClick={() => setLightboxShot(null)}>
                Close Preview
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
