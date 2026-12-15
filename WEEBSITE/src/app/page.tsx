import { cookies } from "next/headers";
import { createClient } from "@/utils/supabase/server";
import DriveRentPortal, { PortalCategory, PortalVehicle } from "@/components/DriveRentPortal";

const FALLBACK_CATEGORIES: PortalCategory[] = [
  { id: "electric", name: "Electric", depositMultiplier: 1.1 },
  { id: "suv", name: "SUV & MUV", depositMultiplier: 1.2 },
  { id: "sedan", name: "Sedan", depositMultiplier: 1.0 },
  { id: "hatchback", name: "Hatchback", depositMultiplier: 1.0 },
  { id: "van", name: "MPV & Van", depositMultiplier: 1.25 },
];

const FALLBACK_VEHICLES: PortalVehicle[] = [
  {
    id: "veh-tata-nexon-ev-2025",
    title: "2025 Tata Nexon.ev Empowered LR",
    categoryId: "electric",
    categoryName: "Electric",
    dailyRate: 3200,
    deposit: 6000,
    depositMult: 1.1,
    transmission: "Automatic",
    fuel: "Electric",
    seats: 5,
    plate: "KA-21-EV-9042",
    location: "Sullia Town Hub (KVG Circle), Karnataka 574239",
    image: "https://images.unsplash.com/photo-1560958089-b8a1929cea89?auto=format&fit=crop&w=900&q=80",
  },
  {
    id: "veh-mahindra-xuv700-2025",
    title: "2025 Mahindra XUV700 AX7L AWD",
    categoryId: "suv",
    categoryName: "SUV & MUV",
    dailyRate: 4800,
    deposit: 10000,
    depositMult: 1.2,
    transmission: "Automatic",
    fuel: "Diesel",
    seats: 7,
    plate: "KA-21-MC-4418",
    location: "Sullia Town Hub (KVG Circle), Karnataka 574239",
    image: "https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=900&q=80",
  },
  {
    id: "veh-honda-city-hybrid-2025",
    title: "2025 Honda City e:HEV ZX",
    categoryId: "sedan",
    categoryName: "Sedan",
    dailyRate: 2800,
    deposit: 5000,
    depositMult: 1.0,
    transmission: "Automatic",
    fuel: "Hybrid",
    seats: 5,
    plate: "KA-19-MD-1189",
    location: "Puttur Bus Stand Hub, Dakshina Kannada",
    image: "https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=900&q=80",
  },
  {
    id: "veh-maruti-swift-2025",
    title: "2025 Maruti Suzuki Swift ZXi+ AMT",
    categoryId: "hatchback",
    categoryName: "Hatchback",
    dailyRate: 1650,
    deposit: 3000,
    depositMult: 1.0,
    transmission: "Automatic",
    fuel: "Petrol",
    seats: 5,
    plate: "KA-21-MA-7701",
    location: "Sullia Town Hub (KVG Circle), Karnataka 574239",
    image: "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=900&q=80",
  },
  {
    id: "veh-toyota-innova-hycross-2025",
    title: "2025 Toyota Innova Hycross ZX(O)",
    categoryId: "van",
    categoryName: "MPV & Van",
    dailyRate: 4500,
    deposit: 9000,
    depositMult: 1.25,
    transmission: "Automatic",
    fuel: "Hybrid",
    seats: 7,
    plate: "KA-19-MG-3088",
    location: "Mangaluru International Airport (IXE), Karnataka",
    image: "https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=900&q=80",
  },
];

export const dynamic = "force-dynamic";

export default async function HomePage() {
  const cookieStore = await cookies();
  const supabase = createClient(cookieStore);

  let categories = FALLBACK_CATEGORIES;
  let vehicles = FALLBACK_VEHICLES;
  let isLiveSupabase = false;
  let userEmail: string | null = null;

  try {
    const { data: authData } = await supabase.auth.getUser();
    userEmail = authData?.user?.email ?? null;

    const [{ data: catRows }, { data: vehRows }] = await Promise.all([
      supabase.from("categories").select("id,name,deposit_multiplier").eq("active", true).order("sort_order"),
      supabase.from("vehicles").select("*").eq("archived", false).order("title"),
    ]);

    if (catRows && catRows.length > 0) {
      categories = catRows.map((c) => ({
        id: c.id,
        name: c.name,
        depositMultiplier: Number(c.deposit_multiplier ?? 1),
      }));
    }

    if (vehRows && vehRows.length > 0) {
      isLiveSupabase = true;
      const multByCat = new Map(categories.map((c) => [c.id, c.depositMultiplier]));
      vehicles = vehRows.map((v) => ({
        id: v.id,
        title: v.title,
        categoryId: v.category_id,
        categoryName: v.category_name,
        dailyRate: Number(v.daily_rate),
        deposit: Number(v.security_deposit),
        depositMult: multByCat.get(v.category_id) ?? 1.0,
        transmission: v.transmission,
        fuel: v.fuel_type,
        seats: Number(v.seats),
        plate: v.license_plate,
        location: v.location,
        image: Array.isArray(v.image_urls) && v.image_urls.length > 0 ? v.image_urls[0] : FALLBACK_VEHICLES[0].image,
      }));
    }
  } catch {
    // Graceful fallback before Supabase SQL migration is applied
  }

  return (
    <DriveRentPortal
      vehicles={vehicles}
      categories={categories}
      isLiveSupabase={isLiveSupabase}
      userEmail={userEmail}
    />
  );
}
