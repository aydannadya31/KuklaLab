// KuklaLab Web — 52 One-Tap Outfits & Costume Palettes + Articulated 2D Wardrobe Renderer + Optional User-Key Gemini AI Helper

const OUTFIT_CATALOG = [
  // =========================================================
  // 26 HAZIR KIYAFET (READY_WEAR)
  // =========================================================
  { id: "STREETWEAR", title: "Sokak Stili", subtitle: "Hoodie & Kargo", category: "READY_WEAR", colors: ["#FF6B35", "#1F2430", "#F4F6FA"], style: "hoodie", prompt: "a modern urban streetwear outfit: oversized tangerine-orange and charcoal graphic hoodie, tailored black cargo joggers, and crisp white high-top sneakers" },
  { id: "SPORT", title: "Spor Kombin", subtitle: "Atletik Eşofman", category: "READY_WEAR", colors: ["#2DD4BF", "#141B29", "#E2E8F0"], style: "sport", prompt: "a sleek athletic sportswear outfit: fitted zip-up teal and obsidian track jacket, matching athletic running pants with side stripes, and modern running sneakers" },
  { id: "FORMAL", title: "Şık Takım", subtitle: "Blazer & Pantolon", category: "READY_WEAR", colors: ["#1E3A5F", "#F8FAFC", "#8B5E3C"], style: "blazer", prompt: "a sharp modern tailored suit: structured navy blue blazer over a crisp white crew-neck top, matching slim tailored trousers, and polished brown leather loafers" },
  { id: "WINTER", title: "Kışlık Stil", subtitle: "Şişme Mont & Atkı", category: "READY_WEAR", colors: ["#D97706", "#78350F", "#2563EB"], style: "puffer", prompt: "a cozy winter fashion outfit: warm caramel puffer jacket, chunky cream knit scarf, dark blue denim jeans, and sturdy winter lace-up boots" },
  { id: "DENIM_LEATHER", title: "Deri & Kot", subtitle: "Motorcu Ceketi", category: "READY_WEAR", colors: ["#18181B", "#3B82F6", "#CBD5E1"], style: "leather", prompt: "a classic biker-chic casual outfit: matte black leather moto jacket over a clean white t-shirt, medium-wash straight blue jeans, and black ankle boots" },
  { id: "BEIGE_MINIMAL", title: "Minimalist Bej", subtitle: "Sade Şıklık", category: "READY_WEAR", colors: ["#D6C7B2", "#F5EFE6", "#8C7A6B"], style: "knit", prompt: "a refined minimalist monochrome outfit: soft sand-beige knit sweater, tailored warm cream wide-leg trousers, and clean beige minimalist leather sneakers" },
  { id: "COLLEGE_VARSITY", title: "Kolej Stili", subtitle: "Varsity Ceket", category: "READY_WEAR", colors: ["#991B1B", "#FEF3C7", "#1E293B"], style: "varsity", prompt: "a retro collegiate outfit: burgundy and cream wool-and-leather varsity letterman jacket over a grey tee, dark indigo jeans, and classic low-top sneakers" },
  { id: "TRENCH_CLASSIC", title: "Trençkot Klasik", subtitle: "Sonbahar Şıklığı", category: "READY_WEAR", colors: ["#C2A378", "#1C1917", "#E7E5E4"], style: "trench", prompt: "a timeless autumn city outfit: belted camel trench coat worn over a black turtleneck sweater, tailored charcoal pants, and sleek black leather boots" },
  { id: "SUMMER_LINEN", title: "Yazlık Keten", subtitle: "Ferah Takım", category: "READY_WEAR", colors: ["#7DD3FC", "#F1F5F9", "#D4A373"], style: "linen", prompt: "a breezy summer resort outfit: relaxed sky-blue buttoned linen shirt with rolled sleeves, crisp white linen trousers, and woven tan espadrille shoes" },
  { id: "ROCK_PUNK", title: "Rock & Punk", subtitle: "Ekose & Siyah", category: "READY_WEAR", colors: ["#DC2626", "#111827", "#94A3B8"], style: "punk", prompt: "an edgy concert rock outfit: charcoal graphic band t-shirt layered with a dark denim vest, red-and-black plaid trousers, and chunky black combat boots" },
  { id: "SKATER_VIBE", title: "Kaykaycı", subtitle: "Geniş Kesim", category: "READY_WEAR", colors: ["#10B981", "#1E293B", "#FBBF24"], style: "skater", prompt: "a relaxed skater street outfit: emerald green and white striped long-sleeve tee under a dark work overshirt, loose khaki skate pants, and checkerboard canvas sneakers" },
  { id: "BOMBER_PILOT", title: "Pilot Ceketi", subtitle: "Haki Bomber", category: "READY_WEAR", colors: ["#4D6B4A", "#FF6B35", "#1F2937"], style: "bomber", prompt: "an aviation-inspired casual outfit: olive-green nylon bomber jacket with orange lining detail over a heather-grey shirt, slim black denim, and dark suede boots" },
  { id: "PREPPY_ACADEMIC", title: "Akademik Stil", subtitle: "Süveter & Gömlek", category: "READY_WEAR", colors: ["#14532D", "#F8FAFC", "#78716C"], style: "preppy", prompt: "a neat dark-academia preppy outfit: forest green cable-knit sweater vest over a crisp white collared shirt, tailored brown houndstooth trousers, and classic oxford shoes" },
  { id: "GALA_TUXEDO", title: "Gece Şıklığı", subtitle: "Smokin & Saten", category: "READY_WEAR", colors: ["#0F172A", "#F8FAFC", "#FBBF24"], style: "tuxedo", prompt: "a formal red-carpet evening outfit: tailored black tuxedo jacket with satin lapels, crisp white dress shirt with bow tie, matching black formal trousers, and patent dress shoes" },
  { id: "NAUTICAL_SAILOR", title: "Denizci Stili", subtitle: "Lacivert Çizgili", category: "READY_WEAR", colors: ["#1D4ED8", "#FFFFFF", "#EF4444"], style: "sailor", prompt: "a crisp coastal nautical outfit: navy-and-white Breton striped long-sleeve top, dark navy tailored chinos with gold button detail, and clean white deck sneakers" },
  { id: "SAFARI_UTILITY", title: "Safari Kombin", subtitle: "Çok Cepli Haki", category: "READY_WEAR", colors: ["#B59B6D", "#5C4B32", "#EADBC8"], style: "safari", prompt: "a stylish safari utility outfit: structured khaki belted safari jacket with utility pockets, matching olive-tan cargo pants, and rugged brown leather hiking boots" },
  { id: "PASTEL_CARDIGAN", title: "Pastel Hırka", subtitle: "Lavanta & Krem", category: "READY_WEAR", colors: ["#C4B5FD", "#FDE68A", "#F8FAFC"], style: "cardigan", prompt: "a soft pastel casual outfit: cozy lavender knit button cardigan over a white top, light-wash relaxed denim jeans, and pastel cream sneakers" },
  { id: "RETRO_90S", title: "Vintage 90'lar", subtitle: "Renkli Rüzgarlık", category: "READY_WEAR", colors: ["#7C3AED", "#06B6D4", "#F43F5E"], style: "retro", prompt: "a vibrant 1990s retro streetwear outfit: purple, turquoise, and magenta color-block windbreaker jacket, classic light-blue straight jeans, and chunky 90s white trainers" },
  { id: "BOHO_CHIC", title: "Bohem Stil", subtitle: "Desenli Tunik", category: "READY_WEAR", colors: ["#D97757", "#3F6212", "#F3E5D8"], style: "boho", prompt: "a modest bohemian fashion outfit: terracotta embroidered long-sleeve blouse, flowing earthy olive-patterned wide trousers, and tan suede boots" },
  { id: "OVERSIZE_SWEAT", title: "Eşofman Takım", subtitle: "Rahat Günlük", category: "READY_WEAR", colors: ["#64748B", "#CBD5E1", "#0F172A"], style: "sweat", prompt: "a clean modern athleisure loungewear set: matching slate-grey heavyweight crewneck sweatshirt and tapered fleece sweatpants with crisp white athletic sneakers" },
  { id: "RAIN_CITY", title: "Yağmurluk", subtitle: "Sarı Parka", category: "READY_WEAR", colors: ["#EAB308", "#1E293B", "#38BDF8"], style: "rain", prompt: "a bright rainy-day city outfit: waterproof mustard-yellow rain parka (hood down), dark waterproof pants, and matte navy rain boots" },
  { id: "DENIM_ON_DENIM", title: "Çift Kot", subtitle: "İndigo Takım", category: "READY_WEAR", colors: ["#1E40AF", "#60A5FA", "#F8FAFC"], style: "denim", prompt: "a trendy double-denim outfit: structured medium-blue denim trucker jacket over a crisp white tee, matching dark indigo straight jeans, and tan leather boots" },
  { id: "EXECUTIVE_CHIC", title: "Ofis Şıklığı", subtitle: "Bordo Blazer", category: "READY_WEAR", colors: ["#881337", "#FCE7F3", "#1F2937"], style: "blazer", prompt: "a polished modern business outfit: tailored burgundy wine blazer over a cream silk blouse, slim charcoal dress trousers, and sleek black closed-toe loafers" },
  { id: "RETRO_DISCO", title: "Sahne Işığı", subtitle: "Parıltılı Ceket", category: "READY_WEAR", colors: ["#FBBF24", "#18181B", "#F472B6"], style: "disco", prompt: "a glamorous stage performance outfit: shimmering metallic gold-and-black sequined bomber jacket, fitted dark high-waisted pants, and stylish metallic stage boots" },
  { id: "TENNIS_CLUB", title: "Tenis Kulübü", subtitle: "Beyaz & Yeşil", category: "READY_WEAR", colors: ["#F8FAFC", "#16A34A", "#1E3A8A"], style: "polo", prompt: "a crisp country-club athletic outfit: classic white collared polo shirt with green trim, tailored navy athletic pants, and clean white court sneakers" },
  { id: "URBAN_TECH", title: "Şehir Utility", subtitle: "Anorak & Kargo", category: "READY_WEAR", colors: ["#334155", "#22D3EE", "#0F172A"], style: "tech", prompt: "a sleek modern urban utility outfit: matte charcoal half-zip technical anorak jacket with cyan zippers, articulated black utility pants, and modern trail sneakers" },

  // =========================================================
  // 26 KOSTÜM PALETİ (COSTUME_PALETTE)
  // =========================================================
  { id: "SPACE_SUIT", title: "Uzay Giysisi", subtitle: "Astronot Kostümü", category: "COSTUME_PALETTE", colors: ["#F8FAFC", "#FF6B35", "#334155"], style: "space", prompt: "a futuristic white, graphite, and bright tangerine astronaut flight suit with mission patches, utility belt, and sturdy space boots (no helmet)" },
  { id: "CYBER_NEON", title: "Siber Neon", subtitle: "Techwear Zırh", category: "COSTUME_PALETTE", colors: ["#0F172A", "#06B6D4", "#D946EF"], style: "cyber", prompt: "a futuristic cyberpunk techwear costume: matte-black armored jacket with glowing cyan and magenta neon light strips, futuristic tactical pants, and glowing combat boots" },
  { id: "SUPERHERO", title: "Süper Kahraman", subtitle: "Kızıl & Altın", category: "COSTUME_PALETTE", colors: ["#DC2626", "#1D4ED8", "#FBBF24"], style: "superhero", prompt: "a vibrant, modest full-body superhero costume in crimson red, royal blue, and gold emblem accents with armored gauntlets and heroic boots (no mask)" },
  { id: "MEDIEVAL_KNIGHT", title: "Şövalye Zırhı", subtitle: "Çelik & Bordo", category: "COSTUME_PALETTE", colors: ["#94A3B8", "#991B1B", "#FBBF24"], style: "knight", prompt: "a detailed medieval fantasy knight armor costume: polished silver steel breastplate and pauldrons over a crimson tabard, chainmail sleeves, armored greaves, and steel boots (no helmet)" },
  { id: "PIRATE_CAPTAIN", title: "Korsan Kaptanı", subtitle: "Okyanus Paleti", category: "COSTUME_PALETTE", colors: ["#7F1D1D", "#1C1917", "#F59E0B"], style: "pirate", prompt: "a swashbuckling pirate captain costume: ornate deep-crimson coat with gold buttons over a white ruffled shirt, wide brown leather belt, dark breeches, and tall pirate boots (no hat)" },
  { id: "NINJA_SHADOW", title: "Gölge Ninja", subtitle: "Gece Savaşçısı", category: "COSTUME_PALETTE", colors: ["#111827", "#4F46E5", "#E11D48"], style: "ninja", prompt: "a sleek martial-arts ninja costume: midnight-black and indigo shinobi tunic with crimson sash wrap, arm bracers, shin wraps, and flexible tabi boots (no mask)" },
  { id: "SAMURAI_GOLD", title: "Samuray Zırhı", subtitle: "Altın & Lacivert", category: "COSTUME_PALETTE", colors: ["#1E3A8A", "#F59E0B", "#DC2626"], style: "samurai", prompt: "a noble traditional samurai armor costume: lacquered dark-blue and gold layered plates over a kimono tunic, crimson silk cord ties, armored shin guards, and sandals (no helmet)" },
  { id: "WIZARD_ARCANE", title: "Büyücü Cübbesi", subtitle: "Yıldızlı Mor", category: "COSTUME_PALETTE", colors: ["#5B21B6", "#FBBF24", "#38BDF8"], style: "wizard", prompt: "a magical fantasy wizard costume: deep royal-purple robe decorated with subtle gold celestial star embroidery, wide ornate sash belt, fitted dark trousers, and buckled boots (no hat)" },
  { id: "STEAMPUNK_INVENTOR", title: "Steampunk", subtitle: "Bakır & Deri", category: "COSTUME_PALETTE", colors: ["#78350F", "#D97706", "#14B8A6"], style: "steampunk", prompt: "a Victorian steampunk inventor costume: tailored chocolate-brown waistcoat with brass gear buttons, crisp cream shirt with leather wrist straps, striped trousers, and laced boots" },
  { id: "COWBOY_WESTERN", title: "Vahşi Batı", subtitle: "Kovboy Paleti", category: "COSTUME_PALETTE", colors: ["#92400E", "#DC2626", "#1E40AF"], style: "cowboy", prompt: "a classic Western cowboy costume: suede tan fringed vest over a red-and-white checkered shirt, red bandana scarf around neck, dark denim jeans with silver buckle belt, and Western boots (no hat)" },
  { id: "ROYAL_MONARCH", title: "Kraliyet", subtitle: "Kadife & Altın", category: "COSTUME_PALETTE", colors: ["#1D4ED8", "#FBBF24", "#F8FAFC"], style: "royal", prompt: "a regal royal monarch costume: embroidered royal-blue velvet tunic with gold brocade trim, ceremonial sash, white trim collar, tailored white-and-gold trousers, and royal boots" },
  { id: "MECHA_PILOT", title: "Meka Pilotu", subtitle: "Bilim Kurgu", category: "COSTUME_PALETTE", colors: ["#0EA5E9", "#F8FAFC", "#FF6B35"], style: "mecha", prompt: "an anime-inspired sci-fi mecha pilot flight suit: sleek white, sky-blue, and tangerine paneled armored plugsuit with geometric seams and cybernetic boots (no helmet)" },
  { id: "SECRET_AGENT", title: "Gizli Ajan", subtitle: "Taktik Siyah", category: "COSTUME_PALETTE", colors: ["#09090B", "#52525B", "#10B981"], style: "agent", prompt: "a high-tech spy secret agent costume: sleek matte-black tactical stealth suit with subtle charcoal armor padding, utility belt with glowing emerald buckle, and black combat boots" },
  { id: "F1_RACER", title: "F1 Yarışçısı", subtitle: "Kırmızı Tulum", category: "COSTUME_PALETTE", colors: ["#EF4444", "#FFFFFF", "#111827"], style: "f1", prompt: "a professional motorsport Formula racing driver jumpsuit in vivid scarlet red with white and black racing stripes, geometric patches, and racing shoes (no helmet)" },
  { id: "MASTER_CHEF", title: "Usta Şef", subtitle: "Mutfak Kostümü", category: "COSTUME_PALETTE", colors: ["#FFFFFF", "#1E293B", "#EF4444"], style: "chef", prompt: "a crisp gourmet master chef costume: double-breasted white chef jacket with red neckerchief, neat waist apron, classic black-and-white chef pants, and black kitchen clogs (no hat)" },
  { id: "FIREFIGHTER_HERO", title: "İtfaiyeci", subtitle: "Reflektörlü", category: "COSTUME_PALETTE", colors: ["#B91C1C", "#FACC15", "#1F2937"], style: "firefighter", prompt: "a heroic firefighter uniform costume: heavy crimson-and-navy turnout jacket with bright yellow reflective safety stripes, matching reflective trousers, and sturdy rescue boots (no helmet)" },
  { id: "DOCTOR_LAB", title: "Doktor & Bilim", subtitle: "Beyaz Önlük", category: "COSTUME_PALETTE", colors: ["#FFFFFF", "#0D9488", "#38BDF8"], style: "doctor", prompt: "a clean medical doctor costume: crisp white knee-length lab coat with a stethoscope around the neck worn over teal hospital scrubs and clinical sneakers" },
  { id: "EGYPT_PHARAOH", title: "Antik Mısır", subtitle: "Altın & Turkuaz", category: "COSTUME_PALETTE", colors: ["#F59E0B", "#06B6D4", "#F8FAFC"], style: "pharaoh", prompt: "a regal ancient Egyptian costume: pleated white linen tunic with an ornate wide gold-and-turquoise beaded collar, gold arm cuffs, decorated gold belt sash, full-length trousers, and golden sandals" },
  { id: "VIKING_WARRIOR", title: "Viking", subtitle: "Kuzey Kürkü", category: "COSTUME_PALETTE", colors: ["#78350F", "#475569", "#D6D3D1"], style: "viking", prompt: "a rugged Nordic Viking explorer costume: layered brown leather tunic with faux-fur shoulder mantle, iron belt buckle, wrapped dark wool trousers, and laced fur-trimmed boots (no helmet)" },
  { id: "FOREST_ELF", title: "Orman Elfi", subtitle: "Zümrüt & Altın", category: "COSTUME_PALETTE", colors: ["#047857", "#84CC16", "#92400E"], style: "elf", prompt: "an enchanting fantasy forest ranger costume: emerald-green leaf-stitched tunic with gold filigree, brown leather belt and bracers, dark moss leggings, and laced woodland boots" },
  { id: "HIPHOP_STAR", title: "Hip-Hop Yıldızı", subtitle: "Altın Zincir", category: "COSTUME_PALETTE", colors: ["#9333EA", "#F59E0B", "#111827"], style: "hiphop", prompt: "a bold stage hip-hop star costume: purple velvet track jacket with gold stripe accents, stylish gold chain necklace, baggy black parachute pants, and gold-accented sneakers" },
  { id: "DISCO_80S", title: "80'ler Neon", subtitle: "Retro Disko", category: "COSTUME_PALETTE", colors: ["#EC4899", "#22D3EE", "#FACC15"], style: "disco80", prompt: "an energetic 1980s retro neon dance costume: electric pink-and-cyan geometric patterned jacket, bright yellow belt, fitted dark metallic pants, and retro high-top sneakers" },
  { id: "ARCTIC_EXPLORER", title: "Kutup Kaşifi", subtitle: "Buzul Paleti", category: "COSTUME_PALETTE", colors: ["#0284C7", "#E0F2FE", "#F97316"], style: "arctic", prompt: "an expedition arctic explorer costume: insulated glacier-blue and safety-orange expedition parka with faux-fur collar (hood down), thermal snow trousers, and heavy snow boots" },
  { id: "GLADIATOR_ARENA", title: "Gladyatör", subtitle: "Bronz & Kızıl", category: "COSTUME_PALETTE", colors: ["#B45309", "#991B1B", "#292524"], style: "gladiator", prompt: "a heroic Roman arena gladiator costume: bronze-accented leather chest armor over a modest crimson tunic, leather arm guards, protective dark leggings, and laced Roman leather boots" },
  { id: "SCIENTIST_PRO", title: "Çılgın Mucit", subtitle: "Laboratuvar", category: "COSTUME_PALETTE", colors: ["#F8FAFC", "#84CC16", "#6366F1"], style: "scientist", prompt: "a fun futuristic scientist inventor costume: crisp white asymmetrical lab coat with glowing lime-green pocket badges over an indigo sweater, dark fitted pants, and sleek tech sneakers" },
  { id: "CIRCUS_RINGMASTER", title: "Sirk Şefi", subtitle: "Kırmızı Frak", category: "COSTUME_PALETTE", colors: ["#DC2626", "#FBBF24", "#18181B"], style: "ringmaster", prompt: "a vibrant circus ringmaster show costume: red tailcoat jacket with gold epaulets and braided trim, white waistcoat with black bow tie, tailored black trousers, and tall black boots (no hat)" }
];

// Color Palette Recommendations Filter (8 curated families matching Android)
const COLOR_PALETTE_FILTERS = [
  { id: "ALL", title: "Tümü", colors: ["#FF6B35", "#2DD4BF", "#FBBF24"] },
  { id: "WARM_FIRE", title: "Sıcak & Ateş", colors: ["#FF6B35", "#DC2626", "#FBBF24"] },
  { id: "NEON_CYBER", title: "Neon & Siber", colors: ["#06B6D4", "#D946EF", "#EC4899"] },
  { id: "COOL_OCEAN", title: "Soğuk & Deniz", colors: ["#1D4ED8", "#2DD4BF", "#0EA5E9"] },
  { id: "DARK_NOBLE", title: "Koyu & Asil", colors: ["#0F172A", "#334155", "#64748B"] },
  { id: "EARTH_NATURE", title: "Doğal & Toprak", colors: ["#B59B6D", "#4D6B4A", "#78350F"] },
  { id: "LIGHT_PASTEL", title: "Açık & Pastel", colors: ["#F8FAFC", "#C4B5FD", "#7DD3FC"] },
  { id: "ROYAL_GOLD", title: "Altın & Kraliyet", colors: ["#F59E0B", "#881337", "#5B21B6"] }
];

function hexMatchesColorFamily(hex, filterId) {
  if (filterId === "ALL") return true;
  const clean = hex.replace("#", "");
  const num = parseInt(clean, 16);
  const r = ((num >> 16) & 255) / 255;
  const g = ((num >> 8) & 255) / 255;
  const b = (num & 255) / 255;
  const maxC = Math.max(r, g, b);
  const minC = Math.min(r, g, b);
  const delta = maxC - minC;
  const lum = (maxC + minC) * 0.5;
  const sat = delta < 0.001 ? 0 : delta / Math.max(0.001, 1 - Math.abs(2 * lum - 1));
  let hue = 0;
  if (delta >= 0.001) {
    if (maxC === r) hue = 60 * (((g - b) / delta) % 6);
    else if (maxC === g) hue = 60 * ((b - r) / delta + 2);
    else hue = 60 * ((r - g) / delta + 4);
    if (hue < 0) hue += 360;
  }
  switch (filterId) {
    case "WARM_FIRE": return sat > 0.45 && lum >= 0.25 && lum <= 0.68 && (hue <= 52 || hue >= 342);
    case "NEON_CYBER": return sat > 0.62 && lum >= 0.42 && lum <= 0.72 && ((hue >= 175 && hue <= 205) || (hue >= 278 && hue <= 340));
    case "COOL_OCEAN": return sat > 0.35 && lum >= 0.22 && lum <= 0.70 && hue >= 162 && hue <= 240;
    case "DARK_NOBLE": return lum < 0.20 || (sat < 0.24 && lum < 0.42);
    case "EARTH_NATURE": return hue >= 24 && hue <= 155 && sat >= 0.16 && sat <= 0.68 && lum >= 0.18 && lum <= 0.68;
    case "LIGHT_PASTEL": return lum >= 0.78 || (lum >= 0.68 && sat <= 0.60);
    case "ROYAL_GOLD": return (sat > 0.50 && hue >= 36 && hue <= 54 && lum >= 0.42 && lum <= 0.62) || (sat > 0.42 && lum >= 0.20 && lum <= 0.52 && hue >= 252 && hue <= 345);
    default: return true;
  }
}

function matchesColorPaletteFilter(outfit, filterId) {
  if (!filterId || filterId === "ALL") return true;
  return outfit.colors.some(c => hexMatchesColorFamily(c, filterId));
}

// 8 Curated 1-Tap Style-Matching Combinations (Outfit + Accessories + Stage Theme + Vibe)
const STYLE_MATCH_COMBOS = [
  { id: "cyber_stage", title: "Siber Sahne", subtitle: "Neon Zırh + Gözlük + Kanat", outfitId: "CYBER_NEON", accessories: ["SUNGLASSES", "WINGS"], themeId: "NEON_GRID", styleId: "ROBOT_POP" },
  { id: "royal_gala", title: "Kraliyet Galası", subtitle: "Kadife + Taç + Pelerin", outfitId: "ROYAL_MONARCH", accessories: ["CROWN", "CAPE"], themeId: "SUNSET_STAGE", styleId: "WAVE_HELLO" },
  { id: "hero_action", title: "Süper Kahraman", subtitle: "Kızıl Kostüm + Pelerin", outfitId: "SUPERHERO", accessories: ["CAPE"], themeId: "STUDIO_DARK", styleId: "MARTIAL_KICK" },
  { id: "street_star", title: "Sokak Yıldızı", subtitle: "Hoodie + Gözlük + Neon", outfitId: "STREETWEAR", accessories: ["SUNGLASSES"], themeId: "NEON_GRID", styleId: "DANCE_GROOVE" },
  { id: "space_voyager", title: "Uzay Yolcusu", subtitle: "Astronot + Neon Kanat", outfitId: "SPACE_SUIT", accessories: ["WINGS"], themeId: "SPACE_VOID", styleId: "ZERO_GRAVITY" },
  { id: "disco_80s_fever", title: "80'ler Disko", subtitle: "Neon Ceket + Gözlük", outfitId: "DISCO_80S", accessories: ["SUNGLASSES"], themeId: "SUNSET_STAGE", styleId: "DANCE_GROOVE" },
  { id: "pirate_legend", title: "Korsan Efsanesi", subtitle: "Kaptan Ceketi + Pelerin", outfitId: "PIRATE_CAPTAIN", accessories: ["CAPE"], themeId: "SUNSET_STAGE", styleId: "IDLE_STAND" },
  { id: "gala_vip", title: "Gece VIP", subtitle: "Smokin + Taç + Gözlük", outfitId: "GALA_TUXEDO", accessories: ["CROWN", "SUNGLASSES"], themeId: "STUDIO_DARK", styleId: "WAVE_HELLO" }
];

// Articulated, joint-tracked 2D garment & costume renderer (zero-setup instant 1-tap wardrobe)
const WardrobeRenderer = {
  drawCapsule(ctx, a, b, radius, fill, stroke, strokeW = 1.6, padA = 0, padB = 0) {
    const dx = b.x - a.x, dy = b.y - a.y;
    const len = Math.max(4, Math.hypot(dx, dy));
    const ang = Math.atan2(dy, dx);
    ctx.save();
    ctx.translate(a.x, a.y);
    ctx.rotate(ang);
    const x0 = -padA, w = len + padA + padB;
    const r = Math.max(3, radius);
    ctx.beginPath();
    ctx.roundRect(x0, -r, w, r * 2, r);
    const grad = ctx.createLinearGradient(0, -r, 0, r);
    grad.addColorStop(0, fill);
    grad.addColorStop(0.75, fill);
    grad.addColorStop(1, "rgba(0,0,0,0.28)");
    ctx.fillStyle = fill;
    ctx.fill();
    ctx.fillStyle = grad;
    ctx.globalAlpha = 0.25;
    ctx.fill();
    ctx.globalAlpha = 1;
    if (stroke) {
      ctx.strokeStyle = stroke;
      ctx.lineWidth = strokeW;
      ctx.stroke();
    }
    ctx.restore();
  },

  drawStripeAlong(ctx, a, b, width, color, offsetSide = 0, glow = false) {
    const dx = b.x - a.x, dy = b.y - a.y;
    const len = Math.max(4, Math.hypot(dx, dy));
    const ang = Math.atan2(dy, dx);
    ctx.save();
    ctx.translate(a.x, a.y);
    ctx.rotate(ang);
    if (glow) {
      ctx.shadowColor = color;
      ctx.shadowBlur = 10;
    }
    ctx.strokeStyle = color;
    ctx.lineWidth = width;
    ctx.lineCap = "round";
    ctx.beginPath();
    ctx.moveTo(4, offsetSide);
    ctx.lineTo(len - 4, offsetSide);
    ctx.stroke();
    ctx.restore();
  },

  drawBandAcross(ctx, a, b, tPos, halfW, thickness, color, glow = false) {
    const x = a.x + (b.x - a.x) * tPos;
    const y = a.y + (b.y - a.y) * tPos;
    const ang = Math.atan2(b.y - a.y, b.x - a.x);
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(ang);
    if (glow) {
      ctx.shadowColor = color;
      ctx.shadowBlur = 8;
    }
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.roundRect(-thickness * 0.5, -halfW, thickness, halfW * 2, thickness * 0.4);
    ctx.fill();
    ctx.restore();
  },

  drawBoot(ctx, knee, foot, radius, color, accent) {
    const ang = Math.atan2(foot.y - knee.y, foot.x - knee.x);
    ctx.save();
    ctx.translate(foot.x, foot.y);
    ctx.rotate(ang);
    ctx.fillStyle = color;
    ctx.strokeStyle = "rgba(0,0,0,0.4)";
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.roundRect(-radius * 0.7, -radius * 0.85, radius * 2.1, radius * 1.7, radius * 0.55);
    ctx.fill();
    ctx.stroke();
    // Sole accent
    ctx.fillStyle = accent;
    ctx.fillRect(radius * 0.9, -radius * 0.72, radius * 0.45, radius * 1.44);
    ctx.restore();
  },

  drawOutfit(ctx, J, outfit) {
    if (!outfit || !J || !J.NECK || !J.PELVIS) return;

    const [c1, c2, c3] = outfit.colors;
    const st = outfit.style;
    const neck = J.NECK, pelvis = J.PELVIS;
    const lSh = J.LEFT_SHOULDER, rSh = J.RIGHT_SHOULDER;
    const lElb = J.LEFT_ELBOW, rElb = J.RIGHT_ELBOW;
    const lHnd = J.LEFT_HAND, rHnd = J.RIGHT_HAND;
    const lKnee = J.LEFT_KNEE, rKnee = J.RIGHT_KNEE;
    const lFoot = J.LEFT_FOOT, rFoot = J.RIGHT_FOOT;

    const shSpan = Math.max(24, Math.hypot(rSh.x - lSh.x, rSh.y - lSh.y));
    const torsoLen = Math.max(36, Math.hypot(pelvis.x - neck.x, pelvis.y - neck.y));
    const tDirX = (pelvis.x - neck.x) / torsoLen;
    const tDirY = (pelvis.y - neck.y) / torsoLen;
    const lHip = { x: pelvis.x + (lSh.x - rSh.x) * 0.28 + tDirX * torsoLen * 0.04, y: pelvis.y + (lSh.y - rSh.y) * 0.28 + tDirY * torsoLen * 0.04 };
    const rHip = { x: pelvis.x + (rSh.x - lSh.x) * 0.28 + tDirX * torsoLen * 0.04, y: pelvis.y + (rSh.y - lSh.y) * 0.28 + tDirY * torsoLen * 0.04 };

    const isNeon = st === "cyber" || st === "disco80" || st === "tech" || st === "mecha";
    const isArmor = st === "knight" || st === "samurai" || st === "gladiator" || st === "space" || st === "mecha";
    const isRobe = st === "wizard" || st === "trench" || st === "doctor" || st === "scientist" || st === "ringmaster" || st === "pirate";
    const isBlazer = st === "blazer" || st === "tuxedo" || st === "ringmaster" || st === "steampunk" || st === "pirate";
    const isShortSleeve = st === "polo" || st === "pharaoh" || st === "gladiator";

    // Decide top / sleeve / pants / boot palette mapping by garment type
    let topCol = c1;
    let sleeveCol = c1;
    let pantsCol = c2;
    let trimCol = c3;
    let bootCol = c3;

    if (st === "varsity") { topCol = c1; sleeveCol = c2; pantsCol = c3; trimCol = c2; bootCol = c2; }
    else if (st === "blazer" || st === "tuxedo") { topCol = c1; sleeveCol = c1; pantsCol = c1; trimCol = c2; bootCol = c3; }
    else if (st === "doctor" || st === "scientist") { topCol = c1; sleeveCol = c1; pantsCol = c2; trimCol = c3; bootCol = c1; }
    else if (st === "pharaoh") { topCol = c3; sleeveCol = c3; pantsCol = c3; trimCol = c1; bootCol = c1; }
    else if (st === "superhero") { topCol = c1; sleeveCol = c1; pantsCol = c2; trimCol = c3; bootCol = c1; }
    else if (st === "cyber" || st === "agent" || st === "ninja") { topCol = c1; sleeveCol = c1; pantsCol = c1; trimCol = c2; bootCol = c1; }
    else if (st === "knight") { topCol = c1; sleeveCol = "#475569"; pantsCol = c1; trimCol = c2; bootCol = c1; }
    else if (st === "f1") { topCol = c1; sleeveCol = c1; pantsCol = c1; trimCol = c2; bootCol = c3; }
    else if (st === "firefighter") { topCol = c1; sleeveCol = c1; pantsCol = c3; trimCol = c2; bootCol = c3; }
    else if (st === "cowboy") { topCol = c1; sleeveCol = c2; pantsCol = c3; trimCol = c2; bootCol = c1; }
    else if (st === "denim") { topCol = c2; sleeveCol = c2; pantsCol = c1; trimCol = c3; bootCol = "#78350F"; }
    else if (st === "disco") { topCol = c1; sleeveCol = c1; pantsCol = c2; trimCol = c3; bootCol = c1; }
    else if (st === "arctic") { topCol = c1; sleeveCol = c1; pantsCol = c2; trimCol = c3; bootCol = "#1E293B"; }
    else if (st === "royal") { topCol = c1; sleeveCol = c1; pantsCol = c3; trimCol = c2; bootCol = c1; }
    else if (st === "hiphop") { topCol = c1; sleeveCol = c1; pantsCol = c3; trimCol = c2; bootCol = c2; }
    else if (st === "polo") { topCol = c1; sleeveCol = c1; pantsCol = c3; trimCol = c2; bootCol = c1; }
    else if (st === "sailor") { topCol = c2; sleeveCol = c2; pantsCol = c1; trimCol = c1; bootCol = c2; }
    else if (st === "winter" || st === "puffer") { topCol = c1; sleeveCol = c1; pantsCol = c3; trimCol = c2; bootCol = c2; }

    const armR = Math.max(7, shSpan * (st === "puffer" || st === "space" || st === "arctic" ? 0.21 : 0.165));
    const foreR = Math.max(6, shSpan * (st === "puffer" || st === "space" ? 0.18 : 0.145));
    const thighR = Math.max(9, shSpan * (st === "skater" || st === "hiphop" || st === "sweat" ? 0.27 : 0.235));
    const shinR = Math.max(8, shSpan * (st === "skater" || st === "hiphop" ? 0.23 : 0.195));

    const outline = "rgba(10,14,24,0.45)";

    // 1. PANTS / LEGGINGS / GREAVES (Thighs & Shins)
    this.drawCapsule(ctx, lHip, lKnee, thighR, pantsCol, outline, 1.5, thighR * 0.55, thighR * 0.35);
    this.drawCapsule(ctx, rHip, rKnee, thighR, pantsCol, outline, 1.5, thighR * 0.55, thighR * 0.35);
    this.drawCapsule(ctx, lKnee, lFoot, shinR, pantsCol, outline, 1.5, shinR * 0.35, shinR * 0.2);
    this.drawCapsule(ctx, rKnee, rFoot, shinR, pantsCol, outline, 1.5, shinR * 0.35, shinR * 0.2);

    // Leg stripes / safety bands / armor knee pads
    if (st === "sport" || st === "f1" || st === "hiphop" || isNeon) {
      this.drawStripeAlong(ctx, lHip, lKnee, 3, trimCol, -thighR * 0.45, isNeon);
      this.drawStripeAlong(ctx, rHip, rKnee, 3, trimCol, thighR * 0.45, isNeon);
      this.drawStripeAlong(ctx, lKnee, lFoot, 2.5, trimCol, -shinR * 0.45, isNeon);
      this.drawStripeAlong(ctx, rKnee, rFoot, 2.5, trimCol, shinR * 0.45, isNeon);
    } else if (st === "firefighter" || st === "space") {
      this.drawBandAcross(ctx, lKnee, lFoot, 0.58, shinR * 0.92, 6, trimCol, false);
      this.drawBandAcross(ctx, rKnee, rFoot, 0.58, shinR * 0.92, 6, trimCol, false);
    } else if (st === "punk") {
      this.drawBandAcross(ctx, lHip, lKnee, 0.35, thighR * 0.85, 5, c1, false);
      this.drawBandAcross(ctx, lHip, lKnee, 0.72, thighR * 0.85, 5, c1, false);
      this.drawBandAcross(ctx, rHip, rKnee, 0.35, thighR * 0.85, 5, c1, false);
      this.drawBandAcross(ctx, rHip, rKnee, 0.72, thighR * 0.85, 5, c1, false);
    } else if (isArmor) {
      for (const kn of [lKnee, rKnee]) {
        ctx.fillStyle = trimCol;
        ctx.beginPath();
        ctx.arc(kn.x, kn.y, shinR * 0.55, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    // Boots / Sneakers
    const bootR = shinR * 0.88;
    this.drawBoot(ctx, lKnee, lFoot, bootR, bootCol, trimCol);
    this.drawBoot(ctx, rKnee, rFoot, bootR, bootCol, trimCol);

    // 2. SLEEVES (Upper Arms & Forearms — stop slightly before hands so hands show)
    const lMidHand = { x: lElb.x + (lHnd.x - lElb.x) * 0.78, y: lElb.y + (lHnd.y - lElb.y) * 0.78 };
    const rMidHand = { x: rElb.x + (rHnd.x - rElb.x) * 0.78, y: rElb.y + (rHnd.y - rElb.y) * 0.78 };
    const lShort = { x: lSh.x + (lElb.x - lSh.x) * 0.72, y: lSh.y + (lElb.y - lSh.y) * 0.72 };
    const rShort = { x: rSh.x + (rElb.x - rSh.x) * 0.72, y: rSh.y + (rElb.y - rSh.y) * 0.72 };

    if (isShortSleeve) {
      this.drawCapsule(ctx, lSh, lShort, armR, sleeveCol, outline, 1.5, armR * 0.5, armR * 0.2);
      this.drawCapsule(ctx, rSh, rShort, armR, sleeveCol, outline, 1.5, armR * 0.5, armR * 0.2);
      if (st === "pharaoh" || st === "gladiator") {
        // Arm bracers
        this.drawBandAcross(ctx, lElb, lHnd, 0.55, foreR * 0.9, 10, trimCol, false);
        this.drawBandAcross(ctx, rElb, rHnd, 0.55, foreR * 0.9, 10, trimCol, false);
      }
    } else {
      this.drawCapsule(ctx, lSh, lElb, armR, sleeveCol, outline, 1.5, armR * 0.55, armR * 0.3);
      this.drawCapsule(ctx, rSh, rElb, armR, sleeveCol, outline, 1.5, armR * 0.55, armR * 0.3);
      this.drawCapsule(ctx, lElb, lMidHand, foreR, sleeveCol, outline, 1.5, foreR * 0.3, foreR * 0.15);
      this.drawCapsule(ctx, rElb, rMidHand, foreR, sleeveCol, outline, 1.5, foreR * 0.3, foreR * 0.15);

      if (st === "sailor") {
        for (const f of [0.25, 0.55, 0.85]) {
          this.drawBandAcross(ctx, lSh, lElb, f, armR * 0.9, 4, c1, false);
          this.drawBandAcross(ctx, rSh, rElb, f, armR * 0.9, 4, c1, false);
        }
      } else if (st === "firefighter" || st === "space" || st === "varsity" || st === "superhero" || isNeon) {
        this.drawBandAcross(ctx, lElb, lMidHand, 0.72, foreR * 0.95, 6, trimCol, isNeon);
        this.drawBandAcross(ctx, rElb, rMidHand, 0.72, foreR * 0.95, 6, trimCol, isNeon);
      } else if (st === "sport" || st === "f1" || st === "retro" || st === "hiphop") {
        this.drawStripeAlong(ctx, lSh, lElb, 3, trimCol, 0, false);
        this.drawStripeAlong(ctx, rSh, rElb, 3, trimCol, 0, false);
      }
    }

    // 3. TORSO POLYGON (Jacket / Tunic / Armor / Coat — strictly below NECK so face stays 100% untouched)
    const torsoAng = Math.atan2(pelvis.y - neck.y, pelvis.x - neck.x) - Math.PI * 0.5;
    const perpX = Math.cos(torsoAng), perpY = Math.sin(torsoAng);
    const shHalf = shSpan * (st === "puffer" || st === "arctic" || isArmor ? 0.64 : 0.56);
    const hipHalf = shSpan * (isRobe ? 0.56 : 0.45);
    const hemExtra = isRobe ? torsoLen * 0.34 : torsoLen * 0.14;

    const topL = { x: lSh.x - perpX * shSpan * 0.14, y: lSh.y - perpY * shSpan * 0.14 - tDirY * 4 };
    const topR = { x: rSh.x + perpX * shSpan * 0.14, y: rSh.y + perpY * shSpan * 0.14 - tDirY * 4 };
    const botR = { x: pelvis.x + perpX * hipHalf + tDirX * hemExtra, y: pelvis.y + perpY * hipHalf + tDirY * hemExtra };
    const botL = { x: pelvis.x - perpX * hipHalf + tDirX * hemExtra, y: pelvis.y - perpY * hipHalf + tDirY * hemExtra };

    ctx.save();
    ctx.beginPath();
    ctx.moveTo(neck.x, neck.y + tDirY * 3);
    ctx.lineTo(topR.x, topR.y);
    ctx.lineTo(botR.x, botR.y);
    ctx.quadraticCurveTo(pelvis.x + tDirX * (hemExtra + 6), pelvis.y + tDirY * (hemExtra + 6), botL.x, botL.y);
    ctx.lineTo(topL.x, topL.y);
    ctx.closePath();

    const tGrad = ctx.createLinearGradient(topL.x, topL.y, topR.x, topR.y);
    tGrad.addColorStop(0, topCol);
    tGrad.addColorStop(0.5, topCol);
    tGrad.addColorStop(1, topCol);
    ctx.fillStyle = tGrad;
    ctx.fill();
    ctx.strokeStyle = outline;
    ctx.lineWidth = 1.8;
    ctx.stroke();

    // Subtle fabric shading across torso
    ctx.clip();
    const shadeGrad = ctx.createLinearGradient(topL.x, topL.y, topR.x, topR.y);
    shadeGrad.addColorStop(0, "rgba(0,0,0,0.22)");
    shadeGrad.addColorStop(0.35, "rgba(255,255,255,0.10)");
    shadeGrad.addColorStop(0.65, "rgba(255,255,255,0.04)");
    shadeGrad.addColorStop(1, "rgba(0,0,0,0.24)");
    ctx.fillStyle = shadeGrad;
    ctx.fillRect(Math.min(topL.x, botL.x) - 40, Math.min(topL.y, topR.y) - 40, shSpan * 2.5, torsoLen * 2.2);

    // 4. GARMENT-SPECIFIC DETAILS (Inside torso clip)
    const chestPt = { x: neck.x + tDirX * torsoLen * 0.34, y: neck.y + tDirY * torsoLen * 0.34 };
    const waistPt = { x: neck.x + tDirX * torsoLen * 0.86, y: neck.y + tDirY * torsoLen * 0.86 };

    if (st === "sailor") {
      for (let i = 1; i <= 6; i++) {
        this.drawBandAcross(ctx, neck, pelvis, i * 0.16, shHalf * 1.1, 4.5, c1, false);
      }
    } else if (st === "puffer" || st === "arctic") {
      for (const f of [0.26, 0.50, 0.74]) {
        this.drawBandAcross(ctx, neck, pelvis, f, shHalf * 1.1, 2.2, "rgba(0,0,0,0.24)", false);
      }
      // Cozy collar / scarf
      this.drawBandAcross(ctx, neck, pelvis, 0.08, shHalf * 0.65, 11, trimCol, false);
    } else if (st === "retro" || st === "disco80") {
      // Diagonal color blocks
      ctx.fillStyle = c2;
      ctx.beginPath();
      ctx.moveTo(topL.x, topL.y);
      ctx.lineTo(chestPt.x + perpX * shHalf, chestPt.y + perpY * shHalf);
      ctx.lineTo(waistPt.x - perpX * shHalf, waistPt.y - perpY * shHalf);
      ctx.closePath();
      ctx.fill();
      this.drawBandAcross(ctx, neck, pelvis, 0.52, shHalf * 1.1, 6, c3, st === "disco80");
    } else if (isBlazer || st === "doctor" || st === "scientist" || st === "cardigan" || st === "leather") {
      // Inner shirt V-panel + lapels
      ctx.fillStyle = st === "doctor" || st === "scientist" ? c2 : c2;
      if (st === "leather") ctx.fillStyle = "#F8FAFC";
      if (st === "cardigan") ctx.fillStyle = c3;
      if (st === "pirate") ctx.fillStyle = "#F8FAFC";
      if (st === "ringmaster") ctx.fillStyle = "#F8FAFC";
      ctx.beginPath();
      ctx.moveTo(neck.x - perpX * shHalf * 0.34, neck.y - perpY * shHalf * 0.34);
      ctx.lineTo(neck.x + perpX * shHalf * 0.34, neck.y + perpY * shHalf * 0.34);
      ctx.lineTo(waistPt.x + perpX * shHalf * 0.14, waistPt.y + perpY * shHalf * 0.14);
      ctx.lineTo(waistPt.x - perpX * shHalf * 0.14, waistPt.y - perpY * shHalf * 0.14);
      ctx.closePath();
      ctx.fill();

      // Bow tie or tie
      if (st === "tuxedo" || st === "ringmaster") {
        ctx.fillStyle = st === "tuxedo" ? c3 : "#111827";
        ctx.beginPath();
        ctx.arc(neck.x + tDirX * 12, neck.y + tDirY * 12, 6, 0, Math.PI * 2);
        ctx.fill();
      } else if (st === "doctor") {
        // Stethoscope arc
        ctx.strokeStyle = "#1E293B";
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.arc(neck.x + tDirX * 16, neck.y + tDirY * 16, shHalf * 0.32, 0.15, Math.PI - 0.15);
        ctx.stroke();
      }
    } else if (st === "superhero") {
      // Chest diamond emblem
      ctx.save();
      ctx.translate(chestPt.x, chestPt.y);
      ctx.rotate(torsoAng);
      ctx.fillStyle = c3;
      ctx.strokeStyle = c2;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(0, -13);
      ctx.lineTo(13, -3);
      ctx.lineTo(0, 14);
      ctx.lineTo(-13, -3);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
      ctx.restore();
    } else if (st === "pharaoh") {
      // Wide gold & turquoise Egyptian collar
      ctx.strokeStyle = c1;
      ctx.lineWidth = 10;
      ctx.beginPath();
      ctx.arc(neck.x + tDirX * 4, neck.y + tDirY * 4, shHalf * 0.56, 0.15, Math.PI - 0.15);
      ctx.stroke();
      ctx.strokeStyle = c2;
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.arc(neck.x + tDirX * 6, neck.y + tDirY * 6, shHalf * 0.52, 0.2, Math.PI - 0.2);
      ctx.stroke();
    } else if (st === "wizard") {
      // Golden stars on robe
      ctx.fillStyle = c2;
      for (const [fx, fy] of [[-0.25, 0.35], [0.22, 0.52], [-0.12, 0.76], [0.28, 0.85]]) {
        const sx = neck.x + tDirX * torsoLen * fy + perpX * shHalf * fx;
        const sy = neck.y + tDirY * torsoLen * fy + perpY * shHalf * fx;
        ctx.beginPath();
        ctx.arc(sx, sy, 3.2, 0, Math.PI * 2);
        ctx.fill();
      }
    } else if (st === "chef") {
      // Double-breasted buttons + red neckerchief
      this.drawBandAcross(ctx, neck, pelvis, 0.08, shHalf * 0.45, 7, c3, false);
      ctx.fillStyle = c2;
      for (const fy of [0.28, 0.44, 0.60]) {
        for (const side of [-0.22, 0.22]) {
          const bx = neck.x + tDirX * torsoLen * fy + perpX * shHalf * side;
          const by = neck.y + tDirY * torsoLen * fy + perpY * shHalf * side;
          ctx.beginPath();
          ctx.arc(bx, by, 2.8, 0, Math.PI * 2);
          ctx.fill();
        }
      }
    } else if (st === "firefighter") {
      this.drawBandAcross(ctx, neck, pelvis, 0.45, shHalf * 1.1, 7, c2, false);
      this.drawBandAcross(ctx, neck, pelvis, 0.78, shHalf * 1.1, 7, c2, false);
    } else if (st === "cyber" || st === "mecha" || st === "tech" || st === "agent") {
      // Glowing chest circuit / core
      this.drawStripeAlong(ctx, neck, pelvis, 3, c2, 0, true);
      this.drawBandAcross(ctx, neck, pelvis, 0.36, shHalf * 0.75, 3.5, c3, true);
    } else if (st === "hiphop") {
      // Gold chain necklace
      ctx.strokeStyle = c2;
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.arc(neck.x + tDirX * 14, neck.y + tDirY * 14, shHalf * 0.38, 0.25, Math.PI - 0.25);
      ctx.stroke();
    } else if (st === "knight" || st === "samurai" || st === "gladiator") {
      // Breastplate crest + lamellar lines
      this.drawBandAcross(ctx, neck, pelvis, 0.30, shHalf * 0.9, 3, c2, false);
      this.drawBandAcross(ctx, neck, pelvis, 0.56, shHalf * 0.85, 3, c2, false);
      this.drawStripeAlong(ctx, neck, pelvis, 4, c2, 0, false);
    } else if (st === "ninja" || st === "royal" || st === "elf") {
      // Diagonal ceremonial sash
      ctx.strokeStyle = st === "ninja" ? c3 : c2;
      ctx.lineWidth = 7;
      ctx.beginPath();
      ctx.moveTo(topL.x, topL.y);
      ctx.lineTo(botR.x, botR.y);
      ctx.stroke();
    } else if (st === "hoodie" || st === "sweat") {
      // Center pocket / drawstrings
      this.drawBandAcross(ctx, neck, pelvis, 0.72, shHalf * 0.55, 14, "rgba(0,0,0,0.18)", false);
      this.drawStripeAlong(ctx, neck, chestPt, 2.2, c3, -6, false);
      this.drawStripeAlong(ctx, neck, chestPt, 2.2, c3, 6, false);
    } else if (st === "f1" || st === "space") {
      this.drawStripeAlong(ctx, neck, pelvis, 6, c2, 0, false);
      this.drawBandAcross(ctx, neck, pelvis, 0.32, shHalf * 0.8, 5, c3, false);
    } else if (st === "viking") {
      // Faux-fur shoulder mantle
      this.drawBandAcross(ctx, neck, pelvis, 0.12, shHalf * 1.12, 16, c3, false);
    } else if (st === "disco") {
      // Shimmer dots
      ctx.fillStyle = "rgba(255,255,255,0.65)";
      for (let i = 0; i < 10; i++) {
        const fx = ((Math.sin(i * 19.3) * 0.5)) * shHalf;
        const fy = ((i + 1) / 11) * torsoLen;
        ctx.beginPath();
        ctx.arc(neck.x + tDirX * fy + perpX * fx, neck.y + tDirY * fy + perpY * fx, 2.2, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    // Waist Belt (for most styles)
    if (st !== "sweat" && st !== "hoodie" && st !== "polo") {
      const beltColor = (st === "trench" || st === "safari") ? c2 : (isArmor || st === "royal" || st === "ringmaster" || st === "superhero" ? c3 : "#111827");
      this.drawBandAcross(ctx, neck, pelvis, 0.88, hipHalf * 1.05, 8, beltColor, isNeon);
      // Belt buckle
      ctx.fillStyle = st === "agent" ? c3 : "#FBBF24";
      ctx.beginPath();
      ctx.roundRect(waistPt.x - 6, waistPt.y - 4, 12, 8, 2);
      ctx.fill();
    }

    ctx.restore();

    // Shoulder Pauldrons / Epaulets (drawn on top of torso & arms)
    if (isArmor || st === "ringmaster" || st === "royal" || st === "pirate") {
      const pCol = (st === "ringmaster" || st === "royal" || st === "pirate") ? "#FBBF24" : c1;
      for (const sh of [lSh, rSh]) {
        ctx.save();
        ctx.fillStyle = pCol;
        ctx.strokeStyle = outline;
        ctx.lineWidth = 1.6;
        ctx.beginPath();
        ctx.arc(sh.x, sh.y, armR * 1.05, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
        ctx.restore();
      }
    }
  }
};

// Optional Browser-Only Gemini AI Image Render Helper (uses user-entered key in localStorage ONLY; zero hardcoded keys)
const WebAiHelper = {
  STORAGE_KEY: "kuklalab_user_gemini_key",

  getApiKey() {
    try {
      return (localStorage.getItem(this.STORAGE_KEY) || "").trim();
    } catch {
      return "";
    }
  },

  setApiKey(val) {
    try {
      const clean = (val || "").trim();
      if (clean) localStorage.setItem(this.STORAGE_KEY, clean);
      else localStorage.removeItem(this.STORAGE_KEY);
    } catch {
      // ignore storage quota errors
    }
  },

  async renderImageWithGemini(sourceCanvas, promptText) {
    const apiKey = this.getApiKey();
    if (!apiKey) {
      throw new Error("AI fotogerçekçi render için Ayarlar sekmesine kendi Gemini API anahtarınızı girebilirsiniz.");
    }
    const dataUrl = sourceCanvas.toDataURL("image/png");
    const base64 = dataUrl.split(",")[1];
    const url = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=${encodeURIComponent(apiKey)}`;

    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [
          {
            parts: [
              { inline_data: { mime_type: "image/png", data: base64 } },
              { text: promptText }
            ]
          }
        ],
        generationConfig: {
          responseModalities: ["IMAGE"]
        }
      })
    });

    if (!res.ok) {
      const errText = await res.text().catch(() => "");
      throw new Error(`Gemini API hatası (${res.status}): ${errText.slice(0, 120)}`);
    }

    const json = await res.json();
    const parts = json?.candidates?.[0]?.content?.parts || [];
    const imgPart = parts.find(p => p.inlineData?.data || p.inline_data?.data);
    if (!imgPart) {
      throw new Error("Gemini görsel çıktısı döndürmedi.");
    }
    const b64 = imgPart.inlineData?.data || imgPart.inline_data?.data;
    const mime = imgPart.inlineData?.mimeType || imgPart.inline_data?.mime_type || "image/png";

    return await new Promise((resolve, reject) => {
      const img = new Image();
      img.onload = () => resolve(PhotoRigProcessor.scaleImageToCanvas(img, 860));
      img.onerror = () => reject(new Error("AI görseli yüklenemedi."));
      img.src = `data:${mime};base64,${b64}`;
    });
  },

  buildAPosePrompt() {
    return (
      "Transform the person in this photo into a clean, full-body front-facing 2D ragdoll puppet sprite in a relaxed standing A-pose. " +
      "CRITICAL IDENTITY RULES: Keep the exact same person, exact face, facial features, expression, hair color, hairstyle, skin tone, and body proportions unchanged. " +
      "POSE & FRAMING: Full body visible from head to shoes, facing straight forward, arms relaxed slightly away from the torso (~25 degrees) with clear empty space between arms and body and between legs so limbs can be rigged cleanly. " +
      "BACKGROUND: Pure flat solid light neutral studio gray (#F2F4F8) background with zero props, zero furniture, zero shadows, and sharp subject edges."
    );
  },

  buildOutfitPrompt(outfit) {
    return (
      `Edit this full-body portrait so the exact same person is wearing ${outfit.prompt}. ` +
      "SAFETY & MODESTY: Ensure the outfit is completely modest, stylish, and fully clothed. " +
      "CRITICAL IDENTITY RULES: Preserve the exact face, facial features, skin tone, hairstyle, hair color, and body proportions. " +
      "POSE & BACKGROUND: Keep the exact front-facing standing A-pose with full body from head to shoes clearly visible, arms slightly apart from the torso, legs slightly apart, on a pure flat solid light studio gray (#F2F4F8) background with zero clutter or cast shadows."
    );
  }
};
