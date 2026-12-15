import { createBrowserClient } from "@supabase/ssr";

const supabaseUrl =
  process.env.NEXT_PUBLIC_SUPABASE_URL ?? "https://dzstfpcfhiygahcalkkc.supabase.co";
const supabaseKey =
  process.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY ??
  "sb_publishable_Sk7NSgjbEuGSNxJacXaB2A_ByLrWeL3";

export const createClient = () => createBrowserClient(supabaseUrl, supabaseKey);
