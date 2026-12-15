require("dotenv").config();
const express = require("express");
const cors = require("cors");
const supabase = require("./config/supabase");

const app = express();
const port = Number(process.env.PORT || 4000);

app.use(
  cors({
    origin: process.env.FRONTEND_ORIGIN ? process.env.FRONTEND_ORIGIN.split(",") : "*",
  })
);
app.use(express.json());

app.get("/api/health", (_req, res) => {
  res.json({
    ok: true,
    service: "driverent-backend",
    supabaseConfigured: Boolean(supabase),
    timezone: "Asia/Kolkata",
    currency: "INR",
    defaultHub: "Sullia, Dakshina Kannada, Karnataka 574239",
  });
});

app.get("/api/db-test", async (_req, res) => {
  if (!supabase) {
    return res.status(500).json({
      connected: false,
      error: "Missing SUPABASE_URL or SUPABASE_SECRET_KEY environment variable.",
    });
  }

  const { data, error } = await supabase
    .from("connection_test")
    .select("*")
    .limit(5);

  if (error) {
    return res.status(500).json({ connected: false, error: error.message });
  }

  res.json({ connected: true, data });
});

if (require.main === module) {
  app.listen(port, () => {
    console.log(`DriveRent Express backend listening on http://localhost:${port}`);
  });
}

module.exports = app;
